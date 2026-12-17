# BRIEF_FIX3 — fix content-audit defects (2026-12-16)

Input: reports/content_audit.md + reports/content_audit.json (every defect has lesson id, line, quote).
Rules (same as BRIEF_VERIFY2.md / VERIFY.md):
- Lessons are codes/L/<id>.json. Back up each file before the first edit to reports/orig/fix3_<id>.json.
- Verified facts only. Sources: sources/docs/*.txt (سند تحول، برنامه درسی ملی، قانون اساسی), official sites (rc.majlis.ir, qavanin.ir, farsi.khamenei.ir, sanjesh, medu), reputable references, past.json past exams (keys are unofficial/probable).
- Never invent. If a fact truly cannot be found: write «یافت نشد» once, briefly — do not leave «تأیید نشده» notes.
- Run `python3 codes/val2.py <ids>` after editing; all must be OK. Grep must show 0 «با منبع چک شود».
- Do NOT run merge.py, build_content.py, merge_books.py or any build. Don't touch notes.json/content.json or the app code (another agent is editing the UI).
- Keep the existing lesson structure, codes and mindmap format; if a body fact changes, update codes/mindmap/table rows that repeat it.

Defect types to fix in your lessons:
1. Hedges: «تأیید نشده»، «جزئیات تأیید نشده»، «برداشت درسنامه»، «متن کامل در دسترس نبود»، «یافت نشد»، «طبق کلید» without year/question → resolve from sources (add year + question number from past.json for keys), or rewrite as plain sourced fact.
2. Truncated «…» cells/lines and empty table cells → complete them from sources.
3. Duplicated lines inside a lesson → remove the duplicate.
4. Missing standard sections (common traps «دام‌های رایج», «از صفر», «اگر فقط ۱۰ دقیقه وقت داری») → add them, short and accurate, in the same style as lessons that have them (look at a good lesson first).
5. Mindmap leaves that are not in the body → add the fact to the body or fix the leaf.
6. Thin lessons (bottom 15% list) → enrich with real content from the source book/topic.
Skip the 9 cross-lesson contradiction lines (fix3-c handles them).
