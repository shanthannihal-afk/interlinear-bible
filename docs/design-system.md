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
| `TopicCards(topics)` | Scene cards, two side by side where the words fit | Bible tab, Life in Bible times |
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

- **Scenes** (`ui/theme/Scenes.kt`) are flat shapes on a 320 × 80 grid, drawn in code: they
  add a few kilobytes, not photographs. Five are topics, four are the seasons of the land.
  The middle 240 units hold what matters, because narrow cards show only those.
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

## Accessibility checklist for new screens

- Text on any surface ≥ 4.5:1; icons, bars and borders ≥ 3:1 (check with the table above).
- Tap targets ≥ 48 dp; verse numbers and the 🔗 mark have click labels for TalkBack.
- Every Eyebrow is a heading, so TalkBack users can jump between sections.
- Do not use colour alone: pair it with text, an icon or a shape.
- Try the screen at 200% text and in both high-contrast themes.
