"""Builds level JSON files from tools/words.psv. Desktop tool, not part of the app.

    python tools/make_levels.py            # writes app/src/main/assets/levels/level_001..010.json
    python tools/make_levels.py --report   # only prints the difficulty of the existing files
    python tools/make_levels.py --levels 11-20   # only these; words of all other files stay taken

Published levels must not change once players have them, so new worlds are made with --levels.

Each row of PLAN fixes the grid size, the number of words and how many come from each CEFR level.
The generator tries many random layouts per level and keeps the one with the most crossings and
the fewest empty cells. The same seed always gives the same files.
"""
import argparse, json, math, random, sys
from multiprocessing import Pool
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
LEVELS = ROOT / 'app/src/main/assets/levels'
LANGS = 'en tr es pt fr de it'.split()
WEIGHT = {'A1': 1.0, 'A2': 2.0, 'B1': 3.2, 'B2': 4.4, 'C1': 5.6}
TRIES = 3000  # layouts per level
SEED = 20261215

# level: rows, columns, {CEFR: words}, longest answer, difficulty label 1-5
PLAN = {
    1:  (5, 6, {'A1': 6}, 4, 1),
    2:  (6, 6, {'A1': 4, 'A2': 3}, 5, 1),
    3:  (6, 7, {'A1': 2, 'A2': 5, 'B1': 1}, 5, 1),
    4:  (7, 7, {'A1': 1, 'A2': 5, 'B1': 3}, 6, 2),
    5:  (6, 7, {'A1': 3, 'A2': 4, 'B1': 1}, 5, 1),    # breather
    6:  (8, 7, {'A1': 1, 'A2': 5, 'B1': 5}, 6, 2),
    7:  (8, 8, {'A2': 5, 'B1': 7}, 7, 2),
    8:  (7, 8, {'A1': 1, 'A2': 5, 'B1': 4}, 6, 2),    # breather before the finale
    9:  (9, 8, {'A2': 5, 'B1': 8}, 7, 3),
    10: (10, 8, {'A2': 4, 'B1': 10}, 8, 3),           # end of the world
    # World 2, autumn forest: B1 base, B2 words come in.
    11: (8, 7, {'A2': 3, 'B1': 6}, 7, 2),              # new world starts gently
    12: (8, 8, {'A2': 3, 'B1': 7}, 7, 2),
    13: (9, 8, {'A2': 2, 'B1': 7, 'B2': 1}, 8, 3),
    14: (9, 8, {'A2': 2, 'B1': 7, 'B2': 2}, 8, 3),
    15: (7, 8, {'A2': 3, 'B1': 5, 'B2': 1}, 7, 2),     # breather
    16: (9, 8, {'A2': 2, 'B1': 7, 'B2': 3}, 8, 3),
    17: (10, 8, {'A2': 1, 'B1': 7, 'B2': 4}, 8, 3),
    18: (9, 8, {'A2': 2, 'B1': 6, 'B2': 2}, 8, 3),     # breather before the finale
    19: (10, 8, {'A2': 1, 'B1': 7, 'B2': 5}, 8, 4),
    20: (11, 8, {'A2': 1, 'B1': 7, 'B2': 6}, 8, 4),    # end of the world
    # World 3, tropical island. One A1 word per level helps the long words cross.
    21: (8, 8, {'A1': 1, 'A2': 3, 'B1': 5}, 7, 2),     # new world starts gently
    22: (9, 8, {'A1': 1, 'A2': 2, 'B1': 5, 'B2': 2}, 8, 3),
    23: (9, 8, {'A1': 1, 'A2': 2, 'B1': 5, 'B2': 3}, 8, 3),
    24: (10, 8, {'A1': 1, 'A2': 2, 'B1': 5, 'B2': 3}, 8, 3),
    25: (8, 8, {'A1': 1, 'A2': 3, 'B1': 4, 'B2': 2}, 7, 2),    # breather
    26: (10, 8, {'A1': 1, 'A2': 2, 'B1': 5, 'B2': 4}, 8, 3),
    27: (10, 8, {'A2': 2, 'B1': 5, 'B2': 5}, 8, 4),
    28: (9, 8, {'A1': 1, 'A2': 2, 'B1': 5, 'B2': 3}, 8, 3),    # breather before the finale
    29: (11, 8, {'A2': 2, 'B1': 5, 'B2': 6}, 8, 4),
    30: (11, 8, {'A2': 2, 'B1': 5, 'B2': 7}, 8, 4),            # end of the world
    # World 4, candy land: bigger boards, more B2.
    31: (9, 8, {'A1': 1, 'A2': 3, 'B1': 5, 'B2': 2}, 8, 3),
    32: (10, 8, {'A1': 1, 'A2': 2, 'B1': 5, 'B2': 3}, 8, 3),
    33: (10, 8, {'A2': 2, 'B1': 5, 'B2': 4}, 8, 3),
    34: (11, 8, {'A2': 2, 'B1': 5, 'B2': 5}, 8, 4),
    35: (9, 8, {'A1': 1, 'A2': 3, 'B1': 5, 'B2': 2}, 8, 3),    # breather
    36: (11, 8, {'A2': 2, 'B1': 5, 'B2': 6}, 8, 4),
    37: (11, 8, {'A2': 1, 'B1': 5, 'B2': 7}, 8, 4),
    38: (10, 8, {'A1': 1, 'A2': 2, 'B1': 5, 'B2': 4}, 8, 3),   # breather before the finale
    39: (12, 8, {'A2': 1, 'B1': 6, 'B2': 7}, 8, 4),
    40: (12, 8, {'A2': 1, 'B1': 6, 'B2': 8}, 8, 5),            # end of the world
    # World 5, desert: the largest boards so far.
    41: (10, 8, {'A1': 1, 'A2': 2, 'B1': 5, 'B2': 3}, 8, 3),
    42: (10, 8, {'A2': 2, 'B1': 5, 'B2': 4}, 8, 4),
    43: (11, 8, {'A2': 2, 'B1': 5, 'B2': 5}, 8, 4),
    44: (11, 8, {'A2': 1, 'B1': 5, 'B2': 6}, 8, 4),
    45: (10, 8, {'A1': 1, 'A2': 2, 'B1': 5, 'B2': 3}, 8, 3),   # breather
    46: (12, 8, {'A2': 1, 'B1': 6, 'B2': 7}, 8, 4),
    47: (12, 8, {'A2': 1, 'B1': 6, 'B2': 8}, 8, 5),
    48: (11, 8, {'A2': 2, 'B1': 5, 'B2': 5}, 8, 4),            # breather before the finale
    49: (12, 8, {'A2': 1, 'B1': 6, 'B2': 8}, 8, 5),
    50: (12, 8, {'A2': 1, 'B1': 6, 'B2': 9}, 8, 5),            # end of the world
    # World 6, volcano.
    51: (10, 8, {'A1': 1, 'A2': 2, 'B1': 5, 'B2': 3}, 8, 3),   # new world starts gently
    52: (10, 8, {'A2': 1, 'B1': 5, 'B2': 4}, 8, 4),
    53: (11, 8, {'A2': 1, 'B1': 5, 'B2': 4}, 8, 4),
    54: (11, 8, {'A2': 1, 'B1': 5, 'B2': 4}, 8, 4),
    55: (10, 8, {'A1': 1, 'A2': 2, 'B1': 5, 'B2': 3}, 8, 3),   # breather
    56: (12, 8, {'A2': 1, 'B1': 5, 'B2': 4}, 8, 4),
    57: (12, 8, {'A2': 1, 'B1': 5, 'B2': 4}, 8, 4),
    58: (11, 8, {'A1': 1, 'A2': 2, 'B1': 5, 'B2': 3}, 8, 3),   # breather
    59: (12, 8, {'A2': 1, 'B1': 5, 'B2': 5}, 8, 4),
    60: (12, 8, {'A2': 1, 'B1': 5, 'B2': 5}, 8, 4),   # end of the world
    # World 7, ice land.
    61: (10, 8, {'A1': 1, 'A2': 2, 'B1': 4, 'B2': 4}, 8, 3),   # new world starts gently
    62: (10, 8, {'A2': 1, 'B1': 4, 'B2': 5, 'C1': 1}, 8, 4),
    63: (11, 8, {'A2': 1, 'B1': 4, 'B2': 5, 'C1': 1}, 8, 4),
    64: (11, 8, {'A2': 1, 'B1': 4, 'B2': 5, 'C1': 1}, 8, 4),
    65: (10, 8, {'A1': 1, 'A2': 2, 'B1': 4, 'B2': 4}, 8, 3),   # breather
    66: (12, 8, {'A2': 1, 'B1': 4, 'B2': 5, 'C1': 1}, 8, 4),
    67: (12, 8, {'A2': 1, 'B1': 4, 'B2': 5, 'C1': 1}, 8, 4),
    68: (11, 8, {'A1': 1, 'A2': 2, 'B1': 4, 'B2': 4}, 8, 3),   # breather
    69: (12, 8, {'A2': 1, 'B1': 4, 'B2': 6, 'C1': 1}, 8, 4),
    70: (12, 8, {'A2': 1, 'B1': 4, 'B2': 6, 'C1': 1}, 8, 4),   # end of the world
    # World 8, crystal cave.
    71: (10, 8, {'A2': 2, 'B1': 4, 'B2': 4, 'C1': 1}, 8, 3),   # new world starts gently
    72: (10, 8, {'A2': 1, 'B1': 3, 'B2': 5, 'C1': 2}, 8, 4),
    73: (11, 8, {'A2': 1, 'B1': 3, 'B2': 5, 'C1': 2}, 8, 4),
    74: (11, 8, {'A2': 1, 'B1': 3, 'B2': 5, 'C1': 2}, 8, 4),
    75: (10, 8, {'A2': 2, 'B1': 4, 'B2': 4, 'C1': 1}, 8, 3),   # breather
    76: (12, 8, {'A2': 1, 'B1': 3, 'B2': 5, 'C1': 2}, 8, 4),
    77: (12, 8, {'A2': 1, 'B1': 3, 'B2': 5, 'C1': 2}, 8, 4),
    78: (11, 8, {'A2': 2, 'B1': 4, 'B2': 4, 'C1': 1}, 8, 3),   # breather
    79: (12, 8, {'A2': 1, 'B1': 3, 'B2': 6, 'C1': 2}, 8, 5),
    80: (12, 8, {'A2': 1, 'B1': 3, 'B2': 6, 'C1': 3}, 8, 5),   # end of the world
    # World 9, under the sea.
    81: (10, 8, {'A2': 2, 'B1': 3, 'B2': 5, 'C1': 1}, 8, 3),   # new world starts gently
    82: (10, 8, {'A2': 1, 'B1': 3, 'B2': 5, 'C1': 2}, 8, 4),
    83: (11, 8, {'A2': 1, 'B1': 3, 'B2': 5, 'C1': 2}, 8, 4),
    84: (11, 8, {'A2': 1, 'B1': 3, 'B2': 5, 'C1': 2}, 8, 4),
    85: (10, 8, {'A2': 2, 'B1': 3, 'B2': 5, 'C1': 1}, 8, 3),   # breather
    86: (12, 8, {'A2': 1, 'B1': 3, 'B2': 5, 'C1': 2}, 8, 4),
    87: (12, 8, {'A2': 1, 'B1': 3, 'B2': 5, 'C1': 2}, 8, 4),
    88: (11, 8, {'A2': 2, 'B1': 3, 'B2': 5, 'C1': 1}, 8, 3),   # breather
    89: (12, 8, {'A2': 1, 'B1': 3, 'B2': 6, 'C1': 2}, 8, 5),
    90: (12, 8, {'A2': 1, 'B1': 3, 'B2': 6, 'C1': 3}, 8, 5),   # end of the world
    # World 10, sky kingdom.
    91: (10, 8, {'A1': 1, 'A2': 2, 'B1': 2, 'B2': 5, 'C1': 1}, 8, 3),   # new world starts gently
    92: (10, 8, {'A1': 1, 'A2': 1, 'B1': 2, 'B2': 5, 'C1': 3}, 8, 4),
    93: (11, 8, {'A1': 1, 'A2': 1, 'B1': 2, 'B2': 5, 'C1': 3}, 8, 4),
    94: (11, 8, {'A1': 1, 'A2': 1, 'B1': 2, 'B2': 5, 'C1': 3}, 8, 4),
    95: (10, 8, {'A1': 1, 'A2': 2, 'B1': 2, 'B2': 5, 'C1': 1}, 8, 3),   # breather
    96: (12, 8, {'A1': 1, 'A2': 1, 'B1': 2, 'B2': 5, 'C1': 3}, 8, 4),
    97: (12, 8, {'A1': 1, 'A2': 1, 'B1': 2, 'B2': 5, 'C1': 3}, 8, 4),
    98: (11, 8, {'A1': 1, 'A2': 2, 'B1': 2, 'B2': 5, 'C1': 1}, 8, 3),   # breather
    99: (12, 8, {'A1': 1, 'A2': 1, 'B1': 2, 'B2': 6, 'C1': 3}, 8, 5),
    100: (12, 8, {'A1': 1, 'A2': 1, 'B1': 2, 'B2': 6, 'C1': 4}, 8, 5),   # end of the world
}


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
        used = set()
        for path in LEVELS.glob('level_*.json'):
            data = json.loads(path.read_text(encoding='utf-8'))
            if data['id'] not in wanted:
                used |= {w['answer'] for w in data['words']}
        # World by world, so adding a world never changes the ones before it.
        # Inside a world the hardest level goes first and gets first pick of the longer words.
        order = sorted(wanted, key=lambda n: ((n - 1) // 10, -n))
        with Pool() as workers:
            for level in order:
                rows, cols, quota, longest, label = PLAN[level]
                pool = [(w, v[0]) for w, v in bank.items() if w not in used]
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
                used |= {w[0] for w in words}
                text = dump(to_json(level, rows, cols, label, words, bank))
                (LEVELS / f'level_{level:03}.json').write_text(text, encoding='utf-8', newline='\n')
    for path in sorted(LEVELS.glob('level_*.json')):
        data = json.loads(path.read_text(encoding='utf-8'))
        score, n, cross, empty, mix = stats(data, bank)
        print(f"level {data['id']:3}  score {score:5.2f}  words {n:2}  crossing {cross:4.0%}  empty {empty:4.0%}  {mix}")
        print(draw(data))


if __name__ == '__main__':
    main()
