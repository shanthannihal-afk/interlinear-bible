# UX study and information architecture (version 1.1)

December 2026. This study walked through version 1.0 of the app on a Pixel-sized
emulator in English and Spanish, timed the common tasks, and listed where people get
stuck. Version 1.1 fixes what it found and gives the app a design of its own (see
[design-system.md](design-system.md)).

## Who uses the app

| Person | Wants to | Typical session |
|---|---|---|
| **Daily reader** | Read today's chapters, keep a plan going | Opens the app, reads 1–3 chapters, marks the day read |
| **Student of the languages** | See what a Hebrew or Greek word really means, where else it appears | Opens one verse, taps several words, follows "find all" into search |
| **Preacher or teacher** | Find a passage fast, follow cross-references, copy or share a verse | Jumps to a reference, opens related verses, copies text into notes |
| **Reader in Telugu, Hindi, Tamil or Spanish** | Do all of the above in their own language | Same as above, with the app and the meanings in their language |

## Tasks walked through

| # | Task | 1.0 | 1.1 |
|---|---|---|---|
| 1 | Carry on where I stopped | Home → "Continue" card (1 tap) | Today → Continue (1 tap) – unchanged |
| 2 | Open Romans 8 | Scroll a single list of 66 books (about 4 screens) → Romans expands its chapters in place → 8 | Bible → New Testament → Romans (top of "Paul's letters") → 8 in a sheet (3 taps, no long scroll) |
| 3 | Go to the next chapter | Back to the book list, find the book, pick the chapter, or use a small arrow in the top bar | Swipe sideways, or the "Genesis 3 ›" button at the end of the chapter, or the arrows |
| 4 | Jump to another chapter of the same book | Back out to the book list | Tap the title "Genesis 2 ▾" → chapter sheet |
| 5 | See what a word means and where else it appears | Tap word → scroll to the bottom of the sheet for "Find all" | Tap word → "Find all 2385 occurrences" sits right under the meaning |
| 6 | See related verses | Tap the small verse number → choose the cross-reference tab | A link mark with a count (🔗 30) beside each verse opens them directly |
| 7 | Copy or share a verse | Not possible | Tap the verse number or hold the verse → Copy / Share (with reference and translation) |
| 8 | Find my bookmarks and notes | Small icon in the Books top bar | "Saved" tab in the bottom bar, and the latest one on Today |
| 9 | Follow today's plan | Plan card on the home screen → plan screen → reading | Today shows the reading, a progress bar, Read and Mark-read buttons |
| 10 | Search only the New Testament | Results were capped at 500 and then filtered, so a common word found no New Testament verses at all | The filter is part of the search (296 New Testament verses for "love") |
| 11 | Learn about a book before reading | Inside the reader only | Also from the chapter sheet and the chapter header ("About this book ›") |

## Findings in 1.0

Severity: **high** = people fail or give up, **medium** = slow or confusing,
**low** = polish.

| Finding | Severity | Fix in 1.1 |
|---|---|---|
| Saved, Plans and About were unlabelled icons in the Books top bar; people did not find them | High | Saved is a tab; Plans and the Hebrew date live on Today; About sits at the end of Settings |
| Verse actions (bookmark, highlight, note, cross-references) only opened from a small verse number | High | Holding a verse also opens them; the tips card explains both |
| Nothing showed which verses have cross-references | Medium | 🔗 mark with a count beside each verse |
| Choosing a chapter meant scrolling a long single list and expanding a book in place | Medium | Two-column grid of book tiles under 10 section headings (Law, History, Wisdom, Prophets, Gospels, Paul's letters…), split by Testament, with a chapter sheet |
| The reader had no quick jump, no swipe and nothing at the end of a chapter | Medium | Tappable title with a chapter sheet, swipe, previous/next buttons and the plan's "mark read" at the end |
| "Find all occurrences" was at the very bottom of the word sheet | Medium | Moved up to just under the meaning, as the main button |
| Verses could not be copied or shared | Medium | Copy and Share, with the reference and translation name |
| Search had no hints, no history, and did not mark the matched words | Medium | Help text, example searches (love, H430, G26, λόγος, שָׁלוֹם), recent searches, matches marked |
| The Testament filter in search hid results past the first 500 | High | Filter moved into the database query |
| Genre and theme chips in book introductions looked tappable but did nothing | Low | Shown as plain labels |
| Source links on the About screen could not be tapped | Low | Tappable and underlined |
| The Calendar was a whole tab, though most people open it rarely | Low | Reached from the Hebrew date card on Today |
| With wallpaper colours on by default the app looked different on every phone and had no look of its own | Low | Codex design system by default; wallpaper colours still in Settings |
| No launcher shortcuts | Low | Long-press the icon: Continue reading, Today's plan, Search, Saved |

## Information architecture

### Before (1.0)

```mermaid
flowchart LR
  subgraph Tabs
    B[Bible] --- S[Search] --- C[Calendar] --- ST[Settings]
  end
  B -->|icon| P[Plans]
  B -->|icon| SV[Saved]
  B -->|icon| A[About]
  B --> R[Reader]
  P --> R
  SV --> R
  C --> R
  S --> R
```

![The 1.0 home screen: three unlabelled icons, a plan card, a continue card and one long list of books](img/before-home.png)

### After (1.1)

Five tabs, each answering one question: *what now?* (Today), *where?* (Bible),
*what about…?* (Search), *what did I keep?* (Saved), *how should it look?* (Settings).
Everything else is one level below and always leads into the reader.

```mermaid
flowchart LR
  subgraph Tabs
    T[Today] --- B[Bible] --- S[Search] --- SV[Saved] --- ST[Settings]
  end
  T -->|Continue| R[Reader]
  T -->|Today's reading| P[Plans] --> R
  T -->|Hebrew date| C[Calendar] --> R
  T -->|Latest saved| SV
  B --> CS[Chapter sheet] --> R
  CS --> I[Book introduction] --> R
  S --> R
  SV --> R
  ST --> A[About and credits]
  R -->|title| CS
  R -->|word| W[Word sheet] -->|find all| S
  R -->|verse| VA[Verse actions] -->|cross-reference| R
  R -->|About this book| I
```

Launcher shortcuts and the daily reminder open the same places (Continue, Plans,
Search, Saved). Search and Settings opened from inside the reader keep a back arrow and
hide the bottom bar, so the reader is one tap away.

### Links added

- Today → reader, plans, calendar, saved list
- Book tile → chapter sheet → chapter or introduction
- Reader title → chapter sheet; chapter header → introduction
- Introduction → "Start reading" (chapter 1)
- Verse → cross-references → reader; word → all occurrences → search → reader
- End of chapter → next and previous chapter, and "mark read" for the plan
- Settings → About; About → licences and every data source
- Empty Saved list → explains how to save

## The 1.1 screens

| Today | Bible | Chapter sheet | Reader |
|---|---|---|---|
| ![Today](../fastlane/metadata/android/en-US/images/phoneScreenshots/1.png) | ![Bible](../fastlane/metadata/android/en-US/images/phoneScreenshots/2.png) | ![Chapter sheet](../fastlane/metadata/android/en-US/images/phoneScreenshots/3.png) | ![Reader](../fastlane/metadata/android/en-US/images/phoneScreenshots/4.png) |

| Word | Verse actions | Search | Night Ink |
|---|---|---|---|
| ![Word sheet](../fastlane/metadata/android/en-US/images/phoneScreenshots/5.png) | ![Verse actions](../fastlane/metadata/android/en-US/images/phoneScreenshots/6.png) | ![Search](../fastlane/metadata/android/en-US/images/phoneScreenshots/7.png) | ![Dark reader](../fastlane/metadata/android/en-US/images/phoneScreenshots/8.png) |

## Since 1.10

- The topic cards (timeline, maps, daily life, family, objects in 3D, real finds, evidence) moved from
  the Bible tab to **Today**, under the calendar with its full week, which stays at the top. The
  Bible tab is only the books now, so a book is found without scrolling past anything.
- Verse → "See it" → object in 3D, real find or evidence; each of these leads back to its verses and
  to the others, and places lead to the map and back.

## Still to do

- Ask native speakers to read the new Telugu, Hindi, Tamil and Spanish labels; they
  have not been checked by a native speaker yet.
- Watch real people use the Bible tab: if they want a single A–Z list, add it as a
  third option beside the Testaments.
- A tablet layout (reader and word sheet side by side).
