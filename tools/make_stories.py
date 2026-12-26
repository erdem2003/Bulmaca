"""Turns tools/stories.txt into app/src/main/assets/stories.json."""
import json
import pathlib

ROOT = pathlib.Path(__file__).resolve().parent.parent
stories, city = {}, None
for line in (ROOT / "tools/stories.txt").read_text(encoding="utf-8").splitlines():
    if not line or line.startswith("#"):
        continue
    if "|" in line:
        language, text = line.split("|", 1)
        stories[city][language] = text.replace("'", "\u2019")
    else:
        city = line
        stories[city] = {}
out = ROOT / "app/src/main/assets/stories.json"
out.write_text(json.dumps(stories, ensure_ascii=False, indent=1) + "\n", encoding="utf-8", newline="\n")
print(len(stories), "stories", {len(s) for s in stories.values()}, "languages")
