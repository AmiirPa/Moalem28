# Enrichment brief (counselor lessons c_*)
Project: /workspace/work/moalem2. Lessons: codes/L/<id>.json. Validator: `python3 codes/val2.py <id>` must print OK (use its fix_tables helper if tables fail). NEVER run build_content.py, never edit content.json or Kotlin files.
Read codes/BEGINNER_ADDON.md and codes/HANDOFF.md first, and look at a finished example (codes/L/g_math_7.json or p_farsi_9.json).
For each lesson, in order, one at a time (save + val2 OK before next):
1. Back up original to reports/orig/enrich_<id>.json (skip if exists). Write the edit as a re-runnable script under /workspace/work/tips_scratch/enrich_<firstid>/ that starts from the backup.
2. Add «## از صفر: این درس به زبان ساده» near top (7–8 plain lines + 2 worked examples, e.g. a mini counseling case).
3. Add 3–4 new body sections deepening the topic (key theorists, definitions, comparisons tables, school-counseling applications, DSM-5-TR criteria where relevant, typical exam traps).
4. Add «## اگر فقط ۱۰ دقیقه وقت داری» (8-row, 2-column table) immediately before «### نکات تستی کامل»; add ~12 new tip rows to that table (skip duplicates); merge any old tips section into it and delete the old one.
5. Blank lines around every table; mindmap 3–7 root branches, no duplicate labels.
6. Memory codes must be meaningful sentences, not letter acronyms/nonsense; rewrite bad ones.
Facts: only well-established textbook facts (Shafi'abadi «نظریه‌های مشاوره و روان‌درمانی», Corey, Sarason/abnormal psych, DSM-5-TR, Anastasi/psychometrics, Iranian school counseling regulations). Any uncertain number/date/attribution → «(با منبع چک شود)». Don't invent page numbers or quotes. Correct clear existing errors and list them.
Report in English: table (lesson, chars old→new, new tip rows, val2), corrections, unchecked marks. If a lesson fails val2 more than twice, skip and report.
