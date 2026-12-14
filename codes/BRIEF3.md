# Tips pass brief (Moalem28): remove کدینگ, add complete نکات تستی

The user (Persian, exam candidate for Iran's Article-28 teacher recruitment) says the mnemonics confuse her. Decision: delete all کدینگ and add a COMPLETE test-points section to every lesson.

Files: /workspace/work/moalem2/codes/L/<id>.json = {"body": markdown, "codes": [...], "mindmap": {...}}. Do NOT touch notes.json, do not build.

For each lesson id given:
1. Back up first: copy to /workspace/work/moalem2/reports/orig/tips_<id>.json (skip if exists).
2. Read body and the old codes (their "explain" fields often hold «نکته تستی» facts worth keeping).
3. Set "codes": [] . Keep "mindmap" as is.
4. In body, remove any sentence/line that refers to a کدینگ or mnemonic (e.g. «کد: ...», «یادت باشد: سرواژه...»). Keep every fact.
5. Insert a new section immediately BEFORE the line «### جمع‌بندی در یک نگاه»:

### نکات تستی کامل
| نکته | پاسخ درست / دام تستی |
| ... | ... |

   - COMPLETE: one row per testable point of the lesson: definitions, who said what (name↔theory), classifications and their members, ordered stages, numbers/ages/percentages, article numbers, dates, exceptions, «کدام نیست» traps, similar-concept confusions, and any past-exam points already in the body or in the old codes' explain. Typically 12–30 rows; more for dense lessons. A long list = one row with the items separated by «،».
   - Cells short (≤ ~120 chars), plain, direct. No literal `|` inside a cell (write «قدر مطلق» etc.). No mnemonics.
   - Facts must come from the body/old codes or be something you are highly confident of; anything uncertain you add gets «(با منبع چک شود)». Never invent numbers, dates or article numbers. Keep existing «(با منبع چک شود)» marks where the fact is carried over.
   - Keep a blank line before and after the table, and between any two consecutive tables.
6. Keep existing `>` boxes and the «### جمع‌بندی در یک نگاه» table.
7. Save with json.dump(ensure_ascii=False, indent=1) after each lesson. Validate: json loads; codes == []; body contains «### نکات تستی کامل» before «### جمع‌بندی در یک نگاه»; tips table has ≥ 8 data rows; every table row line starts and ends with `|` and rows in one table have equal cell counts.

Final reply: short English list lessonId → done (rows count) / not done. Don't ask the user anything.

8. Scratch scripts: put them ONLY in your own folder /workspace/work/tips_scratch/<first lesson id>/ (other workers run in parallel).

9. Do not report until you have actually written all lesson files and validated them. A drafted-but-unapplied script is NOT done.
