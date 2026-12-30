# Hanofer 5300 visual pass — dedicated Hanofer UI layer (on top of v2.4.2, no version bump, no APK)

Build: `:app:compileReleaseKotlin` EXIT 0. Full `tools/screens.sh` (run 20261216-073350): all 12 test classes PASS
(ScreensLight/Dark, ScreensHanofer/HanoferDark/SmallMdpi, Smoke, SmokeSmall, DpadSmallTest, and the 4 new
HanoferLdpiLight/LdpiDark/MdpiLight/MdpiDark).
`python3 tools/contrast_check.py`: Hanofer section, 0 pairs below minimum (worst text pair 4.59:1, tip colour on white).

Normal mode (A56-class 411dp phone): 14 of 18 shots byte-identical to the v2.4.1 reference 20261215-011041. The other
4 (01_home, 06_planner, light+dark) differ only by today's date (days-left count, weekday plan), and are byte-identical
to today's v2.4.2 runs 20261216-053409 and 20261216-052954, which used unchanged code. The normal UI path did not change:
MainActivity only branches to the new layer when small-screen mode is on.

## Device check (auto mode, nothing forced)
240×320 px at 120 dpi → sw 320dp, and at 160 dpi → sw 240dp. Both meet the auto rule (sw < 360dp and short side ≤ 480 px).
The new tests assert `Compact.on == true` with the setting left on «خودکار».

## What was built
New package `app/src/main/java/ir/moalem28/app/ui/hanofer/`:
- `HTheme.kt`: the layer's theme. Palette: pure white or pure black page, ink text, one accent, 10 saturated subject
  hues (each with a light twin for dark mode), solid green/red, and solid yellow for highlights and focus. Type: body
  16sp Medium with 28sp line height, nothing under 13sp, right-aligned. Small radii. Never less than 1 px per dp, so
  ldpi phones get the same 240-dp canvas as mdpi phones. Also gives the regular screens it reuses a solid Material scheme.
- `HKit.kt`: building blocks. Focusable frame (focus = solid yellow fill + dark 2.5dp frame), solid top bar,
  screen/list, section title, hue square (icon ≥ 20dp), framed progress bar, list row, buttons, chips/segments,
  search field (40dp, D-pad up/down leave it).
- `HRoot.kt`: root with the same routes as the regular app, no page transitions, 42dp bottom bar (icon + number +
  label), splash, job picker, Home, More. Number keys 1–4 switch tabs; on screens without the bar they go to the
  screen (quiz options).
- `HNotes.kt`: subject list with search; lesson list; lesson reader (درسنامه / کدینگ / نقشه ذهنی, no pager, «فصل
  قبل/بعد»); block renderer; reflowed tables; code cards with self-test; mind-map list (default) with the graphic map
  one chip away.
- `HQuiz.kt`: quiz home, quiz run (keys ۱–۴ answer; solid green/red result), flashcards, past-exam list, past exam.
- `HSettings.kt`: theme, text size (−/+ buttons, no slider), highlight/bold, digits, small-screen mode, and a link to
  the full settings (`settings/full`).

The planner, books, advice, timer, domains, jobs, quiz setup and full settings are still the regular screens, drawn
with the layer's solid scheme.

Changed existing files (originals in reports/orig/hanofer_visual/):
- `MainActivity.kt`: uses HanoferTheme + HanoferRoot when small-screen mode is on.
- `ui/components/MindMap.kt`: `MindMapView(..., initialView, showChips)`. Optional parameters; defaults keep the old behaviour.
- `test/.../ScreenHarness.kt`: boot also waits until this activity's view model has the notes. `fullLoaded` is
  process-wide and stayed true from an earlier class, so the 2nd small-mode class shot empty notes screens.
- `tools/screens.sh`: new `hanofer` mode.
- `tools/contrast_check.py`: «Hanofer» section, exits 1 if any pair fails.

New test: `test/.../HanoferRealTest.kt` covers 14 screens × {ldpi, mdpi} × {light, dark} at 240×320 px, in auto mode.

## Defects found (before) → fix
1. ldpi: all sizes scaled ×0.75, so 15sp body was about 11 px, and labels and the bottom bar about 8–9 px: unreadable at 143 dpi → the layer never drops below 1 px/dp. Body is now 16 px Medium, and nothing is under 13 px.
2. Justified Persian text in a 220-px column opened wide word gaps → right-aligned body text in the layer.
3. Pastel tints near white (7% section bands, 14% table/card fills, soft-yellow behind every bold word, 14–20% alpha badges and tiles) banded on the TN panel → only solid colours. White/black page with crisp 1.5–2dp frames; bold = subject-colour text; ==x== = solid yellow.
4. One teal-family accent everywhere («بی‌روح»), pale mint in dark mode → 10 distinct saturated subject hues on top bars, section bands, table headers, squares and chips. White on every band ≥ 5.1:1; dark-mode twins ≥ 9:1 on black.
5. Gradients (tiles, code chips, flashcard, section bar) → none in the layer.
6. Section headers: faint band with teal text → solid subject-colour band with white bold text.
7. Tables reflowed into grey-tinted cards with «پاسخ:» repeated on every row → solid subject-colour header row, rows framed in the subject colour, solid rules between rows, bold first cell, labels only when there are more than 2 columns.
8. Title bar cut to 1 line («طرح کلی اندیشه اس…») → solid bar with 2-line title and subtitle.
9. Three-column home tiles with tiny labels; two-column-ish subject tiles → one full-width column of framed rows with hue squares and 20dp icons.
10. Mind map: 0.6× graphic labels unreadable → the list opens by default: root band, coloured first-level rows, indented rows with a colour rule. Tree and radial are one chip away («نقشه درختی», «شعاعی»).
11. Code cards: tinted chips and cue backgrounds at 25–45% alpha → solid header band, cues on solid hues with white text, solid cue → term chips; optional self-test.
12. Quiz: options with 14% alpha number circles; animated tinted feedback → numbered solid squares, solid green/red option and verdict band, keys ۱–۴ answer.
13. Flashcard: gradient card with tiny counter → solid front / framed back, «قبلی / برگردان / بعدی».
14. Settings: Material sliders and segmented controls with thin text → big chips and −/+ buttons.
15. Focus ring was a 3dp accent outline, hard to see on tinted cards → focused element turns solid yellow with a dark frame (feature-phone style).
16. Search field placeholder wrapped onto 2 lines (76 px tall) → 40dp one-line field.
17. Test-harness bug: the second small-mode class booted before its notes loaded (fixed, see above).

## Contact sheets (before = v2.4.2 small mode, after = Hanofer layer; 2× nearest-neighbour)
Columns: before ldpi light | after ldpi light | before mdpi dark | after mdpi dark.
- reports/hanofer_visual/before_after_1_home_subjects_subject_lessons.png
- reports/hanofer_visual/before_after_2_lesson_lesson_scrolled_codes.png
- reports/hanofer_visual/before_after_3_mindmap_list_mindmap_graphic_quiz_home.png
- reports/hanofer_visual/before_after_4_quiz_question_flashcard_past_exam.png
- reports/hanofer_visual/before_after_5_settings_more.png

Where the first before-run had empty notes screens (the harness bug), the «before» cells come from the same-code run
20261216-052954 (240×320 ldpi, mode forced on). Mind-map «before» cells are from that run too: in the before-run, the
mind-map route reused the codes screen. Raw PNGs: before 20261216-071040, after 20261216-073350 (full run), all
under reports/screens/.

## Not done / open
- Reused regular screens (books, planner, advice, quiz setup, full settings) still draw some of their own alpha tints
  (e.g. book chips). They are readable but not in the layer's style; converting them is the next step if wanted.
- The graphic mind map (MindCanvas) keeps its own bubbles and zoom; it is now an alternative view, not the default.
- Nothing was tested on the real device. Robolectric renders with desktop antialiasing, and the real panel's
  dithering and viewing angle can only be judged on the phone.
