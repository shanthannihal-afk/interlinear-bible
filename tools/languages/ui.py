"""Checks the app's texts in the languages that have a file of their own (android-app/app/src/main/assets/ui/<language>.json).

    python -X utf8 tools/languages/ui.py            # every language
    python -X utf8 tools/languages/ui.py bn a.json  # writes bn.json from parts, in the order of res/values

Every text of res/values must be there, with the same places for numbers and names (%1$s), nothing left over and
nothing left in English by mistake.
"""
import glob
import json
import re
import sys
import xml.etree.ElementTree as E
from pathlib import Path

APP = Path(__file__).resolve().parents[2] / 'android-app/app/src/main'
OUT = APP / 'assets/ui'
PLACE = re.compile(r'%(?:\d+\$)?[,.\d]*[a-zA-Z%]')
# May be the same as in English.
SAME = {'book_chapter', 'bibles_size_mb', 'objects_size_mb'}


def plain(text):
    """A text as the app shows it: without Android's escapes."""
    return re.sub(r"\\(['\"@?])", r'\1', text).replace('\\n', '\n')


def english():
    out = {}
    for f in sorted(glob.glob(str(APP / 'res/values/strings*.xml'))):
        for e in E.parse(f).getroot():
            if e.get('translatable') == 'false':
                continue
            if e.tag == 'string':
                out[e.get('name')] = plain(''.join(e.itertext()))
            elif e.tag == 'plurals':
                out[e.get('name')] = {i.get('quantity'): plain(''.join(i.itertext())) for i in e}
    return out


def problems(lang, texts, en):
    for name in en.keys() - texts.keys():
        yield f'{lang} {name}: missing'
    for name in texts.keys() - en.keys():
        yield f'{lang} {name}: the app has no such text'
    for name in en.keys() & texts.keys():
        a, b = en[name], texts[name]
        if isinstance(a, dict) != isinstance(b, dict) or (isinstance(b, dict) and 'other' not in b):
            yield f'{lang} {name}: the forms by number are wrong'
            continue
        for of, text in (b.items() if isinstance(b, dict) else [('', b)]):
            source = a.get(of, a['other']) if isinstance(a, dict) else a
            if sorted(PLACE.findall(source)) != sorted(PLACE.findall(text)):
                yield f'{lang} {name}: {PLACE.findall(source)} became {PLACE.findall(text)}'
            if text == source and name not in SAME:
                yield f'{lang} {name}: still English'
            if text != text.strip() or '  ' in text or '\\' in text:
                yield f'{lang} {name}: stray spaces or signs'


def main():
    en = english()
    if len(sys.argv) > 2:
        lang, texts = sys.argv[1], {}
        for part in sys.argv[2:]:
            texts.update(json.loads(Path(part).read_text('utf-8')))
        OUT.mkdir(exist_ok=True)
        ordered = {k: texts[k] for k in en if k in texts} | {k: v for k, v in texts.items() if k not in en}
        (OUT / f'{lang}.json').write_text(json.dumps(ordered, ensure_ascii=False, indent=0) + '\n', 'utf-8', newline='\n')
    found = [p for f in sorted(OUT.glob('*.json')) for p in problems(f.stem, json.loads(f.read_text('utf-8')), en)]
    print('\n'.join(found) or f'{len(en)} texts in {len(list(OUT.glob("*.json")))} languages: all there')
    sys.exit(bool(found))


main()
