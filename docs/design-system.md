# Codex: the app's design system

The app is meant to feel like a well-kept manuscript on a phone: warm parchment, dark
iron-gall ink, red **rubrics** for headings and verse numbers (as scribes did), lapis blue
for what can be tapped, and gold for progress. Hebrew and Greek each have a quiet accent
colour, so a reader always knows which Testament they are in.

The code is in
[`ui/theme/Theme.kt`](../android-app/app/src/main/java/org/openinterlinear/bible/ui/theme/Theme.kt)
(tokens) and
[`ui/theme/Components.kt`](../android-app/app/src/main/java/org/openinterlinear/bible/ui/theme/Components.kt)
(components). Screens use only these; they never hard-code a colour.

## Principles

1. **The text comes first.** No shadows, gradients or decoration on reading screens;
   hairline rules separate verses. Pictures belong to the background topics (timeline,
   calendar, daily life, family, maps), and say what a card leads to.
2. **One meaning per colour.** Red labels and numbers, blue can be tapped, gold shows
   progress, olive is Hebrew, Aegean blue is Greek. Colour is never the only signal: links
   also have "›", progress has a number, accents sit beside a name.
3. **Readable by everyone.** All text meets WCAG AA (4.5:1) in both themes; bars and
   borders meet 3:1. High-contrast themes, bold text and text up to 200% still work.
4. **Works in five scripts.** Latin, Telugu, Devanagari, Tamil, Hebrew and Greek all
   use the phone's own fonts; labels have slight letter spacing only in Latin-style caps.

## Colour

Material 3 roles are filled with Codex colours, so standard components match.

| Token | Parchment (light) | Night Ink (dark) | Used for | Contrast on page |
|---|---|---|---|---|
| background / surface | `#F7F1E6` parchment | `#16130F` | Page | – |
| onSurface | `#221C15` ink | `#EDE4D3` | Text | 15.0 / 14.7 |
| onSurfaceVariant | `#5E5446` | `#C2B7A3` | Secondary text | 6.6 / 9.3 |
| primary | `#2D4A8A` lapis | `#A9BEF2` | Links, buttons, selected tab, glosses | 7.6 / 10.0 |
| secondary | `#7D5A10` gold ink | `#E2C27A` | Notes, selected chips | 5.6 / 10.8 |
| tertiary = `Codex.colors.rubric` | `#A3301F` rubric | `#F0A08F` | Section labels, verse and chapter numbers, references | 6.2 / 8.9 |
| `Codex.colors.gold` | `#A97A22` | `#E2C27A` | Progress bars, "reading now" borders (not text) | 3.4 / 10.8 |
| `Codex.colors.hebrew` | `#5E6B2A` olive | `#B8C77A` | Old Testament accents, Hebrew words in sheets | 5.2 / 10.1 |
| `Codex.colors.greek` | `#1F6A8C` Aegean | `#8CC8E3` | New Testament accents, Greek words in sheets | 5.3 / 10.1 |
| `Codex.colors.rule` | ink at 15% | ink at 15% | Hairlines between verses | – |
| surfaceContainerLowest…Highest | `#FFFDF8` → `#E6DAC3` | `#100D0A` → `#37312A` | Cards, sheets, the bottom bar, tracks | – |

Contrast is the WCAG ratio against the page colour. Cards (`surfaceContainerLowest`) are
lighter than the page, so every ratio is higher on a card.

**Other themes.** *High contrast* (light and dark) swaps in black/white with strong
colours, and the Codex accents follow it. *Wallpaper colours* (Settings, Android 12+)
use the phone's palette; the rubric and gold then follow the wallpaper's tertiary and
secondary colours. Five highlight colours for verses are unchanged from 1.0.

## Type

| Role | Face | Where |
|---|---|---|
| display, headline, titleLarge | Serif (Noto Serif on most phones) | Screen titles, book names, chapter numerals, verse references |
| titleMedium/Small, body | The reading font chosen in Settings (serif or sans) | Verse text, meanings, descriptions |
| label | Sans, letter spacing 0.4 sp, semibold for large | Buttons, tabs, section labels, chips |

Body text has a 26 sp line height. Text size, bold text and line spacing from Settings
apply to every role. Hebrew and Greek words keep their own sizes in the interlinear.

## Space and shape

- **Spacing** `Codex.space`: xxs 2 · xs 4 · s 8 · m 12 · l 16 · xl 24 · xxl 32 dp.
  Screens use 16 dp side margins (l) and 24 dp between sections (xl).
- **Corners** (`MaterialTheme.shapes`): 4, 6, 10, 14 and 24 dp from extra-small to
  extra-large.
- **The leaf** `Codex.leaf`: 22 dp corners top-left and bottom-right, 6 dp on the others,
  like a page corner. Used for feature cards (Continue, the plan, Hebrew date, book facts,
  the empty-state icon). It is the app's signature shape; use it sparingly.
- **The pill** `Codex.pill`: buttons, chips, the search field, segmented toggles.
- **Elevation**: none. Cards have a 1 dp `outlineVariant` border and sit on a lighter
  surface.

## Components

| Component | What it is | Use it for |
|---|---|---|
| `CodexTopBar(title, onBack, eyebrow, onTitleClick, actions)` | Serif title on the page colour, optional small red line above it; a tappable title shows "▾" | Every screen |
| `Eyebrow(text)` | Short red rule + tracked red label; marked as a heading for TalkBack | Section labels |
| `SectionHeader(text, action, onAction)` | Eyebrow with a "See all ›" link on the right | Sections that lead somewhere |
| `LinkText(text, onClick)` | Lapis text with "›" | Going to another screen |
| `LeafCard(onClick, accent)` | Leaf-shaped card with an accent bar on the left | Feature cards |
| `InkCard(onClick, selected)` | Plain bordered card | Lists of choices |
| `SceneCard(scene, picture, moon, below)` | A scene with words on its ground | Background topics, the calendar |
| `TopicCards(topics)` | Scene cards, two side by side where the words fit | Today ("Explore the world of the Bible"), Life in Bible times |
| `EmblemCard(look)`, `TintCard(color)`, `EmblemTile(look)` | A card washed with a colour, an emblem on a leaf | Eras, articles, feasts, family lines, plans |
| `Pill(text, icon, emphasized)` | Pill button; emphasized = filled lapis | Actions; one emphasized per card |
| `SegmentedToggle(options, selected)` | Two or three options in a pill track | Old/New Testament, search filters |
| `Rule()` | Hairline | Between verses and list rows |
| `GoldProgress(progress)` | 6 dp gold bar on a pill track | Plan progress |
| `EmptyState(icon, title, body)` | Leaf icon tile, serif title, help text | Empty lists |
| `CodexNavBar(items)` | Bottom bar on the page colour; a red mark sits above the selected tab | The five tabs |
| `languageAccent(hebrew)`, `bookAccent(book)` | The Hebrew or Greek accent | Book tiles, chapter header, word sheet |

### Patterns

- **Reader verse**: red serif verse number · 🔗 count of cross-references · speaker
  button; full verse text; interlinear words; hairline below.
- **Chapter header**: Testament-coloured section label, serif book name, "About this
  book ›", large red chapter numeral.
- **Sheets**: `surfaceContainerLow` background, content starts with an Eyebrow or a red
  serif reference.
- **Search results**: red reference, verse text with matches on a gold-ink background.
- **Maps** (`ui/map`): the sea is drawn over the kingdoms, so coasts are exact while ancient
  borders stay soft and rounded, because they are approximate. A people keeps its colour in
  every era. Lands are named in serif, places in sans, today's countries in spaced capitals;
  a name that would cover another, a button or a card is left out until there is room.
  `MapPicture` keeps the drawn map while it slides, so only the names are drawn each frame.
  A map can be dragged anywhere, so when nothing named is in view it points the way back.

## Pictures

Every background topic has one colour and one scene, on its card and at the top of its own
screen, so a reader knows it before reading a word (`Topic` in `ui/Looks.kt`).

- **Scenes** (`assets/cards/`, `ui/theme/Scenes.kt`) are rendered from the same 3D models that
  the app shows under Objects: nine topics and the four seasons of the land, 1120 × 400, small
  WebP files. The middle three quarters hold what matters, because narrow cards show only those.
  The names in the family picture are written by the app, in the reader's language.
- **Words never lie on the drawing.** A scene ends in its ground, and the text is ivory on
  that ground (6.8:1 or better in both themes). `SceneCard` does this; `below` adds an
  ordinary card surface underneath.
- **Emblems** (`ui/theme/Emblems.kt`) are one-colour signs on a 24 × 24 grid for each era,
  article, feast, family line and plan. `EmblemCard` puts one beside the title on a card
  washed with 9% of its colour (30% at night).
- **They follow what was found or written**, not modern habits: the lyre has the uneven arms
  of the Megiddo ivory, the lamp is an open saucer with a pinched rim, houses have flat roofs
  and an upper room, the altar has four horns, the breastpiece twelve stones in four rows,
  the Temple its two pillars. They are drawn for this app; nothing is traced or copied.
- **Pictures only repeat the words beside them**, so TalkBack passes over them.
- **Dark theme** lays 30% of dusk over them. **High contrast** leaves scenes and washes out and
  shows emblems in black and white.
- The moon on Today is the moon of that night: its shape follows the day of the Hebrew month.

## Maps

- **Choose first, then look.** `MapsScreen` lists the eras with their journeys; the map that
  opens has the whole screen (about 85% of it free, where a header and a card once left half).
- **What floats over the map** is round or a leaf, on `surfaceContainerLow` with a small shadow:
  Back, the era or journey in a pill (a tap changes the era), the layers button (Then / Both /
  Now, the whole world, the legend), + and −. Names on the map keep clear of all of them.
- **Cards at the foot are one line** until they are opened by a tap or a drag. A journey's card
  remembers which way the reader left it, and the traveller waits at each stop for as long as
  its text takes to read, or only a moment while it is closed.
- `MapCamera.cover` knows what is covered at the top, foot and side, so a place or journey is
  always framed in the open part.
- **It moves as map apps do** (`MapGestures.kt`, `MapCamera`): zoomed out it is a globe that can
  be spun; drag, fling, pinch, double tap, two-finger tap, turn and lean all work, and a compass
  brings north back up. Far out it shows borders, then regions, cities, villages, and close up
  hills, streams and landmarks; names come in as there is room for them.
- **Land in relief.** `MapLand` holds heights in four grids, finer towards Jerusalem, and
  `MapTiles` paints them as light and shadow on the parchment. A journey's card tells the climb and
  the days on the road, rounded, because the line is only about where people went.
- **Photos of today** stand in the card of a place and on its page, always with the year, the
  maker and the licence.

## Objects in 3D

- **An own small engine** (`three/`: `Studio`, `Mesh`, `Packed`, OpenGL ES 3): one room of light, shadows,
  photo materials, gems that bend light. No library, no ads in it, 50 MB of models for 48 objects, each
  downloaded once.
- **The object is the screen**, the controls float over it as on the maps: Look inside, Watch it
  being made, Beside a person, Stand beside it. Everything a finger does has a button too, for
  TalkBack and for those who cannot drag.
- **It finds its own speed** (`three/Pace.kt`): while something moves, the picture is measured and
  drawn with fewer points if the phone is slow; as soon as it rests it is drawn in full. The depth
  of the picture is laid down first, so that hidden stone and gold cost nothing.
  `tools/three/speed.py` measures a phone.
- **The model stands between the title and the card**, whatever the size of the text or the screen.
- **Always marked as a model**: "A model of how it may have looked, not a picture of the real one",
  and under "What we do not know" what was guessed. Real things are photos, under "Real finds",
  and never mixed with models.
- **Measured, not only looked at**: `tools/check.py` holds the packed models against the Bible's cubits.
- **From the reader**: a verse that tells of an object, a find or an event shows them under "See it"
  when its number is tapped.

## Large screens, keyboards and TV

- **One place decides the width** (`ui/theme/Wide.kt`): `PageScaffold` and `page()` keep lines of
  text readable, and from 600 dp the five tabs stand in a rail at the side.
- **Foldables**: nothing is lost when the phone is opened or closed; the page only gets wider.
- **Keys** (`ui/theme/Keys.kt`): every control can be reached with arrows and Enter, and what has
  the focus wears a ring. Maps, the tree and the 3D pages also take arrows, + and −.
- **TV**: the app is in the TV launcher with its own banner. A remote has no fingers, so nothing is
  only a gesture.

## Accessibility checklist for new screens

- Text on any surface ≥ 4.5:1; icons, bars and borders ≥ 3:1 (check with the table above).
- Tap targets ≥ 48 dp; verse numbers and the 🔗 mark have click labels for TalkBack.
- Every Eyebrow is a heading, so TalkBack users can jump between sections.
- Do not use colour alone: pair it with text, an icon or a shape.
- Try the screen at 200% text and in both high-contrast themes.
