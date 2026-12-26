"""Builds level JSON files from tools/words.psv. Desktop tool, not part of the app.

    python tools/make_levels.py            # writes app/src/main/assets/levels/level_001..010.json
    python tools/make_levels.py --report   # only prints the difficulty of the existing files
    python tools/make_levels.py --levels 11-20   # only these; words of all other files stay taken
    python tools/make_levels.py --levels 1001-5010   # first cities of the A2..C2 tours

Levels 1-100 are the A1 tour, made only from the words graded A1 in tools/a1_words.txt. The other tours start at 1001 (A2), 2001 (B1), 3001 (B2), 4001 (C1)
and 5001 (C2), see Tour.kt. They may repeat words of the A1 tour, but not of each other.

Published levels must not change once players have them, so new worlds are made with --levels.

Each row of PLAN fixes the grid size, the number of words and how many come from each CEFR level.
The generator tries many random layouts per level and keeps the one with the most crossings and
the fewest empty cells. The same seed always gives the same files.
"""
import argparse, json, math, random, re, sys, unicodedata
from multiprocessing import Pool
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
LEVELS = ROOT / 'app/src/main/assets/levels'
LANGS = 'en tr es pt fr de it'.split()
WEIGHT = {'A1': 1.0, 'A2': 2.0, 'B1': 3.2, 'B2': 4.4, 'C1': 5.6, 'C2': 6.8}
TRIES = 2400  # layouts per level
SEED = 20261215

# level: rows, columns, {CEFR: words}, longest answer, difficulty label 1-5
PLAN = {}

# A1 tour, levels 1-100: only words of tools/a1_words.txt. Words per board for the ten levels of a
# city; the fifth and eighth are breathers. Boards and words grow slowly from city to city.
A1_COUNTS = [
    ([5, 5, 6, 6, 6, 7, 7, 7, 8, 8], range(1, 2), 5, 1),
    ([6, 7, 7, 8, 7, 8, 8, 8, 9, 9], range(2, 4), 6, 1),
    ([7, 8, 8, 9, 8, 9, 9, 8, 10, 10], range(4, 7), 7, 2),
    ([8, 8, 9, 9, 8, 9, 10, 9, 10, 11], range(7, 11), 8, 2),
]
A1_SIZE = {5: (5, 6), 6: (6, 7), 7: (7, 7), 8: (8, 7), 9: (8, 8), 10: (9, 8), 11: (10, 8)}
for counts, cities, longest, label in A1_COUNTS:
    for city in cities:
        for number, count in enumerate(counts, 1):
            PLAN[(city - 1) * 10 + number] = (*A1_SIZE[count], {'A1': count}, longest, label)

# An A1 word may come back, but only after this many other cities.
A1_REST = 5
# Below this many unused words the ones that have rested are allowed again.
A1_FRESH = 170

# First city of each later tour. Easier words help the words of the tour's own level cross.
TOUR_SHAPE = [(8, 7, 8), (8, 8, 8), (8, 8, 9), (9, 8, 9), (8, 8, 8), (9, 8, 9), (9, 8, 10), (8, 8, 9), (10, 8, 10), (10, 8, 11)]
TOUR_MIX = {  # helper words per board; the rest is the tour's own level
    'A2': (1000, {'A1': 3}, 7, 1),
    'B1': (2000, {'A2': 3}, 8, 2),
    'B2': (3000, {'B1': 3}, 8, 3),
    'C1': (4000, {'B1': 1, 'B2': 4}, 8, 4),
    'C2': (5000, {'B2': 2, 'C1': 2}, 8, 5),
}
for own, (base, helpers, longest, label) in TOUR_MIX.items():
    for number, (rows, cols, count) in enumerate(TOUR_SHAPE, 1):
        PLAN[base + number] = (rows, cols, {**helpers, own: count - sum(helpers.values())}, longest, label)


def a1_pool(level, bank, cities_of):
    """Words for a level of the A1 tour. The first city takes short words that have a picture."""
    city = (level - 1) // 10
    words = {w for w, v in bank.items() if v[0] == 'A1' and not gives_away(w, v[1])}
    if city == 0:
        words = {w for w in words if bank[w][2] and len(w) <= 5}
    fresh = {w for w in words if not cities_of.get(w)}
    if len(fresh) < A1_FRESH and city:
        fresh |= {w for w in words if all(abs(city - c) > A1_REST for c in cities_of.get(w, ()))}
    return [(w, 'A1') for w in sorted(fresh)]


def in_later_tour(level):
    return level > 1000


def gives_away(answer, clues):
    """True when a clue in some language contains the answer itself (German "Magnet" for MAGNET)."""
    def words(text):
        plain = unicodedata.normalize('NFD', text.upper())
        return re.split('[^A-Z]+', ''.join(c for c in plain if not unicodedata.combining(c)))
    return any(answer in words(text) for text in clues.values())


def load_bank():
    bank = {}
    for line in (ROOT / 'tools/words.psv').read_text(encoding='utf-8').splitlines():
        if line and not line.startswith('#'):
            answer, cefr, *rest = line.split('|')
            bank[answer] = (cefr, dict(zip(LANGS, rest[:7])), rest[7] if len(rest) > 7 else '')
    return bank


STEP = {'RIGHT': (0, 1), 'DOWN': (1, 0)}


class Board:
    def __init__(self, rows, cols):
        self.rows, self.cols = rows, cols
        self.letter, self.used, self.clue, self.words = {}, {}, {}, []

    def inside(self, r, c):
        return 0 <= r < self.rows and 0 <= c < self.cols

    def check(self, word, d, r, c):
        """Returns (crossings, 0) or None when the word does not fit or would touch another word."""
        dr, dc = STEP[d]
        n = len(word)
        if not self.inside(r, c) or not self.inside(r + dr * (n - 1), c + dc * (n - 1)):
            return None
        # A word must not run on into another one.
        if (r - dr, c - dc) in self.letter or (r + dr * n, c + dc * n) in self.letter:
            return None
        cross = stray = 0
        for i, ch in enumerate(word):
            p = (r + dr * i, c + dc * i)
            if p in self.clue:
                return None
            if p in self.letter:
                if self.letter[p] != ch or d in self.used[p]:
                    return None
                cross += 1
            else:
                # A letter may touch another word only where the two cross; otherwise the
                # touching letters would read as a run that is not a word.
                if (p[0] + dc, p[1] + dr) in self.letter or (p[0] - dc, p[1] - dr) in self.letter:
                    return None
        return cross, stray

    def clue_cells(self, word, d, r, c):
        dr, dc = STEP[d]
        own = {(r + dr * i, c + dc * i) for i in range(len(word))}
        for p in ((r, c - 1), (r - 1, c)):
            sharing = self.clue.get(p, ())  # start cells of the clues already there
            if (self.inside(*p) and p not in self.letter and p not in own
                    and len(sharing) < 2 and (r, c) not in sharing):
                yield p

    def place(self, word, d, r, c, p):
        dr, dc = STEP[d]
        for i, ch in enumerate(word):
            q = (r + dr * i, c + dc * i)
            self.letter[q] = ch
            self.used.setdefault(q, set()).add(d)
        self.clue.setdefault(p, []).append((r, c))
        self.words.append((word, d, r, c, p))


def build(args):
    """One random layout. Returns (score, words) or None."""
    seed, rows, cols, quota, longest, pool = args
    rng = random.Random(seed)
    quota = dict(quota)
    total = sum(quota.values())
    board = Board(rows, cols)
    pool = [(w, l) for w, l in pool if len(w) <= longest and quota.get(l)]
    rng.shuffle(pool)
    while len(board.words) < total:
        best, best_score = None, -1e9
        letters = set(board.letter.values())
        tried = 0
        for word, level in pool:
            if not quota[level] or (board.words and not letters & set(word)):
                continue
            if any(word == w[0] for w in board.words):
                continue
            spots = []
            if not board.words:
                d = rng.choice(('RIGHT', 'DOWN'))
                spots = [(d, rng.randrange(2), rng.randrange(2))]
            else:
                for (r, c), ch in board.letter.items():
                    if len(board.used[(r, c)]) == 2:
                        continue
                    d = 'DOWN' if 'RIGHT' in board.used[(r, c)] else 'RIGHT'
                    dr, dc = STEP[d]
                    spots += [(d, r - dr * i, c - dc * i) for i, x in enumerate(word) if x == ch]
            for d, r, c in spots:
                fit = board.check(word, d, r, c)
                if not fit:
                    continue
                for p in board.clue_cells(word, d, r, c):
                    cross, stray = fit
                    score = cross * 3 - stray * 1.3 + (p in board.clue) * 1.4 + len(word) * .25 + rng.random() * 2.5
                    if score > best_score:
                        best, best_score = (word, d, r, c, p, level), score
            tried += 1
            if tried >= 45 and best:
                break
        if not best:
            return None
        board.place(*best[:5])
        quota[best[5]] -= 1
    crossings = sum(len(u) == 2 for u in board.used.values())
    size = rows * cols
    empty = size - len(board.letter) - len(board.clue)
    if any(all((r, c) not in board.letter and (r, c) not in board.clue for c in range(cols)) for r in (0, rows - 1)):
        return None
    if any(all((r, c) not in board.letter and (r, c) not in board.clue for r in range(rows)) for c in (0, cols - 1)):
        return None
    alone = sum(1 for w, d, r, c, _ in board.words
                if sum(len(board.used[(r + STEP[d][0] * i, c + STEP[d][1] * i)]) == 2 for i in range(len(w))) < 2)
    return crossings * 2 - empty * 1.6 - alone * 1.2, board.words


PICTURES_PER_LEVEL = 3


def to_json(level, rows, cols, label, words, bank):
    words = sorted(words, key=lambda w: (w[4], w[2]))
    # A few words are asked with a picture instead of text, easiest words first.
    pictured = sorted((w[0] for w in words if bank[w[0]][2]), key=lambda a: (WEIGHT[bank[a][0]], a))[:PICTURES_PER_LEVEL]
    return {
        'schemaVersion': 2, 'id': level, 'difficulty': label, 'rows': rows, 'columns': cols,
        'words': [{
            'id': f'w{i:02}', 'clues': bank[w][1], **({'picture': bank[w][2]} if w in pictured else {}),
            'answer': w, 'direction': d,
            'cluePosition': {'row': p[0], 'column': p[1]}, 'startPosition': {'row': r, 'column': c},
        } for i, (w, d, r, c, p) in enumerate(words, 1)],
    }


def dump(data):
    head = {k: v for k, v in data.items() if k != 'words'}
    lines = ',\n'.join('    ' + json.dumps(w, ensure_ascii=False) for w in data['words'])
    return json.dumps(head, ensure_ascii=False, indent=2)[:-2] + ',\n  "words": [\n' + lines + '\n  ]\n}\n'


def stats(data, bank):
    """Difficulty score: harder and longer words, more of them, and less help from crossings."""
    cells, clue = {}, set()
    for w in data['words']:
        r, c = w['startPosition'].values()
        dr, dc = STEP[w['direction']]
        for i, ch in enumerate(w['answer']):
            cells.setdefault((r + dr * i, c + dc * i), []).append(ch)
        clue.add(tuple(w['cluePosition'].values()))
    n = len(data['words'])
    cross = sum(len(v) == 2 for v in cells.values()) / len(cells)
    size = data['rows'] * data['columns']
    word = sum(WEIGHT[bank[w['answer']][0]] * (1 + .08 * (len(w['answer']) - 3)) for w in data['words']) / n
    score = word * math.sqrt(n) * (1.35 - cross)
    mix = {l: sum(bank[w['answer']][0] == l for w in data['words']) for l in WEIGHT}
    return score, n, cross, (size - len(cells) - len(clue)) / size, mix


def draw(data):
    grid = [['.'] * data['columns'] for _ in range(data['rows'])]
    for w in data['words']:
        r, c = w['startPosition'].values()
        dr, dc = STEP[w['direction']]
        for i, ch in enumerate(w['answer']):
            grid[r + dr * i][c + dc * i] = ch
        r, c = w['cluePosition'].values()
        grid[r][c] = '#'
    return '\n'.join('    ' + ' '.join(row) for row in grid)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--report', action='store_true')
    parser.add_argument('--levels', help='range like 11-20; default: every level in PLAN')
    args = parser.parse_args()
    report_only = args.report
    wanted = set(PLAN)
    if args.levels:
        a, b = map(int, args.levels.split('-'))
        wanted = {n for n in PLAN if a <= n <= b}
    bank = load_bank()
    if not report_only:
        LEVELS.mkdir(parents=True, exist_ok=True)
        used = set()  # answers taken in the later tours
        cities_of = {}  # A1 tour: answer -> cities that ask it
        for path in LEVELS.glob('level_*.json'):
            data = json.loads(path.read_text(encoding='utf-8'))
            if data['id'] not in wanted:
                for w in data['words']:
                    if in_later_tour(data['id']):
                        used.add(w['answer'])
                    else:
                        cities_of.setdefault(w['answer'], []).append((data['id'] - 1) // 10)
        # World by world, so adding a world never changes the ones before it.
        # Inside a world the hardest level goes first and gets first pick of the longer words.
        order = sorted(wanted, key=lambda n: ((n - 1) // 10, -n))
        with Pool() as workers:
            for level in order:
                rows, cols, quota, longest, label = PLAN[level]
                if in_later_tour(level):
                    pool = [(w, v[0]) for w, v in bank.items() if w not in used and not gives_away(w, v[1])]
                else:
                    pool = a1_pool(level, bank, cities_of)
                quota = dict(quota)
                while True:
                    jobs = ((SEED + level * 100_000 + i, rows, cols, quota, longest, pool) for i in range(TRIES))
                    found = [x for x in workers.imap(build, jobs, chunksize=40) if x]
                    if found:
                        break
                    # Too many words for this board: drop one of the most common level and retry.
                    biggest = max(quota, key=quota.get)
                    quota[biggest] -= 1
                    print(f'level {level}: no layout, trying {quota}', flush=True)
                    if sum(quota.values()) < 4:
                        sys.exit(f'No layout for level {level}')
                words = max(found, key=lambda x: x[0])[1]
                for w in words:
                    if in_later_tour(level):
                        used.add(w[0])
                    else:
                        cities_of.setdefault(w[0], []).append((level - 1) // 10)
                text = dump(to_json(level, rows, cols, label, words, bank))
                (LEVELS / f'level_{level:03}.json').write_text(text, encoding='utf-8', newline='\n')
    for path in sorted(LEVELS.glob('level_*.json')):
        data = json.loads(path.read_text(encoding='utf-8'))
        score, n, cross, empty, mix = stats(data, bank)
        print(f"level {data['id']:3}  score {score:5.2f}  words {n:2}  crossing {cross:4.0%}  empty {empty:4.0%}  {mix}")
        print(draw(data))


if __name__ == '__main__':
    main()
