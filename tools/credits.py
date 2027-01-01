"""Writes docs/photos.md: every photo of the app with its maker, its licence and the page it comes from,
and assets/three/credits.json: the makers that no other file of the app names (materials, signs, fonts, software).

Read are assets/finds/finds.json, assets/places/places.json, assets/plants/plants.json (their photos stand in the app with the same credits beside
them) and tools/three/photos.json (the photos of materials and stones on the 3D objects)."""
import json, os
PLAIN = {'goathair': 'goat hair', 'darkstone': 'dark stone'}

R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
A = R + '/android-app/app/src/main/assets/'
CC0 = 'https://creativecommons.org/publicdomain/zero/1.0/'


def read(p):
    return json.load(open(p, encoding='utf-8'))


def cell(s):
    return str(s).replace('|', '\\|').replace('\n', ' ')


def row(name, x, url=''):
    lic, url = x['licence'], x.get('licenceUrl') or url
    page = x['page'].replace('(', '%28').replace(')', '%29')
    return f"| {cell(name)} | [{'page' if 'commons' not in page else 'Commons'}]({page}) | {cell(x['by'])} | {f'[{lic}]({url})' if url else lic} |"


head = '| {} | Photo | By | Licence |\n|---|---|---|---|'
finds = {k: v['name'] for k, v in read(A + 'finds/finds-en.json').items()}
places = {k: v.get('name', k) for k, v in read(R + '/data-pipeline/content/atlas/en.json')['places'].items()}
M = read(R + '/tools/three/photos.json')
out = ['# Photos in the app', '',
       'Written by `tools/credits.py`. All are real photos that their makers have given into the public domain or under a free '
       'licence. They were made smaller, and some were cropped; the photos of stones and materials were also evened out so that they repeat.', '',
       '## Real finds', '', head.format('Find')]
out += [row(finds[x['key']], x) for x in read(A + 'finds/finds.json')['finds']]
out += ['', '## Bible places today', '', head.format('Place')]
out += [row(places.get(x['key'], x['key']) + f" ({x['year']})" * bool(x.get('year')), x) for x in read(A + 'places/places.json')['places']]
out += ['', '## Plants', '', head.format('Shown')]
out += [row(x['say']['en'] + f" ({x['year']})" * bool(x['year']), x) for x in read(A + 'plants/plants.json')['photos']]
out += ['', '## Materials and stones on the 3D objects', '', head.format('Used for')]
urls = {'CC BY 2.0': 'https://creativecommons.org/licenses/by/2.0', 'CC BY-SA 3.0': 'https://creativecommons.org/licenses/by-sa/3.0',
        'CC BY-SA 4.0': 'https://creativecommons.org/licenses/by-sa/4.0', 'CC0': CC0}
makers = []
for k, v in M.items():
    s = v['source']; own = s.startswith('File:')
    x = v if own else dict(by='ambientCG' if s[0].isupper() else 'Poly Haven', licence='CC0',
                           page=('https://ambientcg.com/a/' if s[0].isupper() else 'https://polyhaven.com/a/') + s)
    out.append(row(k, x, urls.get(x['licence'], '')))
    makers.append([PLAIN.get(k, k.replace('_', ' ')).capitalize(), x['by'], x['licence'], x['page']])
# The tribes of Israel: the plates on the door of a synagogue, and the outlines on the banners.
tribes = read(A + 'three/tribes.json')['photo']
out += ['', '## The signs of the tribes', '', head.format('Used for'), row('The plates of the twelve tribes on the door of the Great Synagogue of Rehovot, Israel', tribes)]
SIGNS = [('lion', 'Judah', '76a5e7ce-53fa-46ae-af9e-fabd8b863dcf', 'Margot Michaud'), ('wolf', 'Benjamin', '9f3d85eb-2731-4dcf-bf31-3253df2a7bd3', 'François-Louis Pelissier'),
         ('ox', 'Ephraim', '8a2d5863-cd6c-4158-a164-d62e789c2210', ''), ('wild ox', 'Manasseh', '938008ab-0501-4c4d-88c5-fee17189ead3', 'Tracy A. Heath'),
         ('hind', 'Naphtali', '61e74aaf-60f0-40a9-b9d4-44bef0b5b9f9', ''), ('snake', 'Dan', 'a1cd1814-e0b4-409c-af18-8cb2f841569c', 'Beth Reinke'),
         ('olive', 'Asher', 'be5ff6f2-c790-4e12-ad01-06a3a357835a', 'Mark Miller')]
out += [f"| The {n} on the banner of {t} (an outline, not a photo) | [PhyloPic](https://www.phylopic.org/images/{i}) | {by or 'not named'} | [CC0]({CC0}) |" for n, t, i, by in SIGNS]
makers += [[f'{n.capitalize()} ({t})', by or 'PhyloPic', 'CC0', f'https://www.phylopic.org/images/{i}'] for n, t, i, by in SIGNS]
makers.append(['Great Synagogue of Rehovot', tribes['by'], tribes['licence'], tribes['page']])
# Name, maker, licence, page. The fonts stand on the 3D objects.
SOFTWARE = [
    ['AndroidX, Jetpack Compose, Material Icons', 'The Android Open Source Project', 'Apache License 2.0', 'https://developer.android.com/jetpack/androidx'],
    ['Kotlin, kotlinx.coroutines', 'JetBrains', 'Apache License 2.0', 'https://kotlinlang.org'],
    ['Brotli', 'The Brotli Authors', 'MIT License', 'https://github.com/google/brotli'],
    ['IndicTrans2', 'AI4Bharat, IIT Madras', 'MIT License', 'https://github.com/AI4Bharat/IndicTrans2'],
    ['Sarvam-Translate', 'Sarvam AI', 'GNU GPL v3', 'https://huggingface.co/sarvamai/sarvam-translate'],
    ['Blender', 'Blender Foundation', 'GNU GPL', 'https://www.blender.org'],
    ['Inter', 'The Inter Project Authors', 'SIL Open Font License 1.1', 'https://github.com/rsms/inter'],
    ['Noto Sans Hebrew', 'The Noto Project Authors', 'SIL Open Font License 1.1', 'https://github.com/notofonts/hebrew'],
]
json.dump({'pictures': makers, 'software': SOFTWARE}, open(A + 'three/credits.json', 'w', encoding='utf-8', newline='\n'), ensure_ascii=False, separators=(',', ':'))
out += ['', 'The other signs on the banners, and all 3D models, were drawn for this app.']
open(R + '/docs/photos.md', 'w', encoding='utf-8', newline='\n').write('\n'.join(out) + '\n')
print(len(out), 'lines')
