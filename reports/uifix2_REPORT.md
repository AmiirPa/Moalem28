# uifix2 — small-screen fixes on top of v2.4.1 (no version bump, no APK)

Build: `:app:compileReleaseKotlin` EXIT 0. Full `tools/screens.sh`: all 8 test classes PASS (ScreensLight/Dark, ScreensHanofer/HanoferDark/SmallMdpi, Smoke, SmokeSmall, new DpadSmallTest).
Screens: baseline (unchanged code) reports/screens/20261216-050905; after reports/screens/20261216-052954 (full) + 20261216-053409 (normal shots) + 20261216-053201 (dpad).

Normal mode (411dp phone, light+dark): all 18 shots pixel-identical to the v2.4.1 reference run 20261215-011041.
Note: 02_subject_maaref_light varies run to run because the «تست درس (۹۶۱)» button waits on a background count; my
baseline 050905 caught it before the count finished. The after runs match 011041 exactly.

Fixes
1. Lazy subject grids: new `LazyListScope.adaptiveGridItems` (Components.kt) puts each grid row in its own lazy item. Same column rule, spacing and equal-height rows as AdaptiveGrid. Column count comes from the list width ScreenList measures (ScreenList's Box → BoxWithConstraints, which draws the same). Used for the notes-home subject tiles (NotesScreens) and the quiz-home subject tiles (QuizScreens). Lesson lists were already lazy.
2. Graphic mind map in small mode (MindMap.kt fit): zoom fits the root plus the right-hand first-level bubbles (radial maps use all of them), clamped 0.6–0.85, and the map is right-aligned (RTL). The region is centred vertically when it fits; otherwise the root and the top first branch are kept on screen. Normal mode is unchanged.
3. Compact code cards (CodeCards.kt, small mode only): tighter margins and paddings, 28dp emoji badge, smaller type, front face 48dp min instead of 120, smaller cue chips and key table, compact mode bar.
4. D-pad:
   - New DpadSmallTest (Hanofer). It sends real KEYCODE_DPAD_DOWN ×4 then UP ×4 on notes/g_maaref, and ×3 each way on notes (lazy grid rows). Down must move the focus lower or scroll; up must return to the start element. PASS.
   - Bug found and fixed (MainActivity): the focus re-request ran on every key press while the inner Compose view already held focus. Each press moved the focus to the outer ComposeView and dropped the focused element. It now runs only when nothing inside has focus.
   - Bug found and fixed: a single-line text field swallowed up/down, so keypad users got stuck in search boxes. New `Modifier.dpadExitField()` (Compact.kt, small mode only) moves the focus out instead. Applied to the notes and books search fields, the 2 Settings fields, the planner exam-date field and the 3 PlannerWizard fields.

Backups: reports/orig/uifix2/ (originals of every changed .kt plus screens.sh).
