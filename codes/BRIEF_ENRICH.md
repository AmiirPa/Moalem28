# Enrichment brief (all remaining lessons)
Project: /workspace/work/moalem2. Lessons: codes/L/<id>.json. Validator: `python3 codes/val2.py <id>` must print OK (use its fix_tables helper if tables fail). NEVER run build_content.py, never edit content.json or Kotlin files.
Read codes/BEGINNER_ADDON.md and codes/HANDOFF.md first, and look at a finished example (codes/L/g_math_7.json or p_farsi_9.json).
For each lesson, in order, one at a time (save + val2 OK before next):
1. Back up original to reports/orig/enrich_<id>.json (skip if exists). Write the edit as a re-runnable script under /workspace/work/tips_scratch/enrich_<firstid>/ that starts from the backup.
2. Add «## از صفر: این درس به زبان ساده» near top (7–8 plain lines + 2 worked examples, e.g. a classroom or exam-style case).
3. Add 3–4 new body sections deepening the topic (key definitions, comparison tables, classroom applications, typical Article-28 exam traps).
4. Add «## اگر فقط ۱۰ دقیقه وقت داری» (8-row, 2-column table) immediately before «### نکات تستی کامل»; add ~12 new tip rows to that table (skip duplicates); merge any old tips section into it and delete the old one.
5. Blank lines around every table; mindmap 3–7 root branches, no duplicate labels.
6. Memory codes must be meaningful sentences, not letter acronyms/nonsense; rewrite bad ones.
Facts: only well-established facts from the official sources for each subject: Iranian primary textbooks and teacher guides (p_*), سند تحول بنیادین آموزش و پرورش / برنامه درسی ملی and official documents (s_asnad), Seif's روان‌شناسی پرورشی نوین and اندازه‌گیری، سنجش و ارزشیابی آموزشی (s_edpsy, s_measure), Berk / Seif developmental psychology (s_dev), standard Iranian methods-of-teaching texts (s_teach), Fardanesh / educational technology texts (s_tech), and the official Article-28 tarbiati sources (t_*). Any uncertain number/date/attribution → «(با منبع چک شود)». Don't invent page numbers or quotes. Correct clear existing errors and list them.
Report in English: table (lesson, chars old→new, new tip rows, val2), corrections, unchecked marks. If a lesson fails val2 more than twice, skip and report.

Style (user request): no walls of text. Short paragraphs (max ~3 sentences), headers, bullets, tables. Mark the few truly key items with ==…== (highlight) and key terms with **…**; use __…__ sparingly for underline. Every fact you add must keep the lesson's existing facts intact.
The tips/codes rewrite pass already ran on these lessons: keep the existing memory codes unless clearly wrong.
