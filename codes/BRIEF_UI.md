# UI colour pass (v2.3.2) — implement, build, verify
Project: /workspace/work/moalem2/Moalem28. Backups of all Kotlin files already in /workspace/work/moalem2/reports/orig/ui_colors/ (keep them). Do NOT change version. Build: `bash tools/build_apk.sh` (toolchain /tmp/tc; run tools/setup_toolchain.sh if missing). Keep `LocalContentColor = onBackground` in Theme.kt.
User complaint: broken colours and mismatched colours across the app (purple pill «مشترک در ۲ رشته», navy/blue tables, bluish-purple header «درس‌ها و منابع», pink/red subject cards, light-blue icon boxes, content under status bar). Goal: one harmonious palette derived from the theme accent, readable in light AND dark.
Audit findings (where problems are):
- Motion.kt ShareBadge hard-coded purple/orange gradient.
- FactSheet.kt palette(accent) rotates fixed hues (0xFF3949AB, 0xFF8E24AA, 0xFFD81B60…) for tables/facts/headers; amber/red callouts.
- Colorful.kt SubjectHues/subjectColor() 16 vivid hues; IconBadge default vividFor() from Art.kt Vivid list.
- AppRoot.TabColors; InfoScreens MoreColors, SectionColors, orange/indigo/purple exam sections; HomeScreen list ~line 245 and orange 0xFFE65100 title; StudyScreens orange/purple chips; MindMap list ~110; PlannerScreen Vivid[...] and 0xFFC62828; PsychScreens fit colours and amber card; QuizScreens orange mid ring; TimerScreen break green; SettingsScreen 0xFFC62828; CodeCards amber story box.
- Theme.kt tinted(): secondary/tertiary hueShift(+48)/(-150) → clash.
- NotesScreens.kt MdTableView (~615) header full accent.
- MainActivity enableEdgeToEdge(); HeroHeader pads status bar only inside a LazyColumn item → content under clock after scroll.
Plan:
1. Colorful.kt: harmonyOf(primary,i,dark) = 8 colours at hue 0,±8,±16,±28 (two desaturated); contrast fixer to ≥4.5:1 vs background; containerOf/onContainerOf; subjectColor() uses harmony.
2. Theme.kt: secondary = desaturated accent, tertiary = +14° lower sat, contrast-fixed; dynamic palette tertiary=secondary; stronger outline/outlineVariant; publish harmony list so Vivid (getter) follows palette.
3. Pill, IconBadge (default primary), FsHeader, ShareBadge → container/onContainer. FactSheet & MdTableView tables: surfaceContainer body, primaryContainer header + onPrimaryContainer text, outlineVariant borders. Info callouts primary, important cs.error.
4. Replace every hard-coded hue with primary/secondary/harmony/neutral/cs.error; success/danger only for right/wrong answers.
5. Status bar: solid status-bar-height scrim in background colour over content (AppRoot and ScreenList); SideEffect WindowCompat.getInsetsController(...).isAppearanceLightStatusBars = !dark (and nav bar).
6. Books screen: Book data class (Models.kt) add optional fields default "": translator, editor, imprint, city, first_year, latest_edition, isbn, pages, original_title, original_year; BookFacts shows each as labelled Persian line only when non-empty (مترجم، ویراستار، ناشر/ویراست، شهر، سال نخست، آخرین چاپ، شابک، تعداد صفحات، عنوان اصلی، سال اصلی). Don't edit content.json.
7. Build must succeed; past_img ~210 entries. Script WCAG checks for every palette in light/dark and report min ratios.
Work in small steps, build after each major step. Report: files changed, build result, contrast table. If blocked twice on the same error, report back.
