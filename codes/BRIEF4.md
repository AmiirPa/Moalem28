# Enrich pass brief (Moalem28): make every lesson deeply comprehensive

The user (Persian, preparing for Iran's Article-28 teacher-recruitment exam, ماده ۲۸) asked: «محتوای دروس رو به شدت جامع و کامل کن». Each lesson must become a complete study text: someone who reads only this lesson should be able to answer any exam question on its topic.

Files: /workspace/work/moalem2/codes/L/<id>.json = {"body": markdown, "codes": [], "mindmap": {...}}. Do NOT touch notes.json, do not build. Lesson id prefixes: c_ (تخصصی مشاوره/روانشناسی), d_ (دفاع مقدس), g_ (عمومی: معارف، ادبیات، اطلاعات، هوش، قانون، ریاضی، انگلیسی), p_ (برنامه درسی ابتدایی: فارسی، ریاضی، علوم، قرآن، اجتماعی), s_ (اسناد تحولی، روانشناسی رشد/تربیتی، سنجش، روش تدریس، فناوری), t_ (تعلیم و تربیت، نقش معلم، اهداف، دین و زندگی، مراقبت).

For each lesson id given:
1. Back up first: copy to /workspace/work/moalem2/reports/orig/enrich_<id>.json (skip if it exists).
2. Read the whole body. Work out the lesson's source (book/chapter/document/law named in the body) and list what the topic covers that the body is missing or treats thinly.
3. Research with web_search + web_fetch (no browser). Prefer primary/authoritative sources: the official textbook or source book (chap.sch.ir PDFs, roshd.ir), law/regulation texts (rc.majlis.ir, qavanin.ir, dotic.ir), sce.ir for the transformation documents, Khamenei.ir / leader.ir for احکام, Sanjesh (sanjesh.org) exam booklets and reputable answer keys, encyclopedic sources for history/psychology. Fetch the page before you rely on a fact.
4. Expand the body. Keep its existing order, headings, `>` boxes, tables and the «### نکات تستی کامل» and «### جمع‌بندی در یک نگاه» sections. Add, under the right headings or as new `###` sections:
   - full definitions and the exact wording of key terms; every member of every classification; every stage in order; all numbers, ages, dates, article numbers and percentages the source gives;
   - who said what (theorist ↔ theory ↔ book), comparisons of easily-confused concepts (a table is good), exceptions and conditions;
   - one or two short examples where a concept is abstract;
   - for law/document lessons: every article/clause relevant to the exam, summarized faithfully with its number;
   - for p_ textbook lessons: the book's lessons/units, goals, skills, teaching methods and evaluation as the teacher's guide states them.
   Target: the body should grow meaningfully (typically 1.5–2.5×), but no filler, no repetition, no motivational text. Plain clear Persian.
5. Add every new testable point as extra rows in the existing «### نکات تستی کامل» table (same 2-column format).
6. Accuracy rules (strict): never invent a fact, number, date, name or article number. Anything you add that you could not confirm in a fetched source gets «(با منبع چک شود)». Do not remove existing «(با منبع چک شود)» marks unless a fetched source confirms the fact (then you may remove the mark). If a source contradicts the body, fix the body and keep the correction noted in your final report. Codes: see «Restore codes» below.
7. Format: markdown; blank line before and after every table and between consecutive tables; every table row line starts and ends with `|`; equal cell counts within a table; no literal `|` inside a cell. Cells ≤ ~120 chars where possible. Keep "mindmap" as is (you may add missing branches only if it stays valid JSON of the same shape).
8. Save with json.dump(ensure_ascii=False, indent=1) after each lesson. Validate: json loads; codes restored per «Restore codes»; «### نکات تستی کامل» comes before «### جمع‌بندی در یک نگاه»; table rules above hold; new body length > old body length.
9. Scratch scripts ONLY in /workspace/work/tips_scratch/enrich_<first lesson id>/ (other workers run in parallel). Back up and edit only your own lessons.
10. Do not report until every lesson file is actually written and validated.

Final reply: short English list lessonId → done (old chars → new chars, new tips rows) / not done, plus any corrections of existing facts (old → new, source URL). Don't ask the user anything.

## Also fix these (user approved 2026-12-10: «حل کن» / «تایید میدم»)
- If the lesson still has an OLD «نکات تستی» section (any heading/box with نکات تستی other than «### نکات تستی کامل»), move its points into the «نکات تستی کامل» table (no duplicate rows) and delete the old section. Known: g_law_15, g_info_15, g_maaref_13, t_religion_15, s_measure_3, s_measure_8, s_teach_12, g_fa_2, s_asnad_8, s_dev_15, t_religion_6.
- Single-column tables (d_defa_1_3, t_religion_19, s_dev_7, t_care_4, or any you find): turn them into a 2+ column table or a bullet list.
- Shorten over-long table cells (g_eng_9, g_info_14, g_info_15, s_asnad_15, s_asnad_5, s_teach_15, t_care_7): split into more rows or move detail to prose.
- g_iq_2: «EJOT» must become a meaningful code (see Restore codes); mindmap label may keep a meaningful version.
- Exam-key conflicts (p_quran_2, p_quran_11, p_science_9, p_science_11, t_care_14, p_social_8 Q245): search hard for the official Sanjesh key (sanjesh.org booklet/key) and reputable keys. Use the official key when found. If no official key: go with the answer best supported by reputable keys and the textbook, state it plainly in the lesson, and report which source you followed. p_quran_11: iranarze key says option 2 (تصاویر); p_social_8 Q245: iranarze says option 3.
- Any remaining «(با منبع چک شود)» in your lessons: try to confirm or correct each with a fetched source; keep the mark only if still unconfirmed.

## Restore codes (user, 2026-12-10 19:05: «کدینگ ها رو نباید حذف می‌کردی، برگردون همشو، منتهی معنادار و کاملاً با معنی و مفهوم»)
The user now wants ALL mnemonics (کدینگ) back, but every one must be meaningful.
- Source: /workspace/work/moalem2/reports/orig/tips_<id>.json → its "codes" list (same schema: title, code, explain, kind, keys [[cue, meaning],...], emoji). Put them back into "codes" of L/<id>.json.
- Review every code: keep one that is already a meaningful phrase/sentence/rhyme tied to the concept. Rewrite any code that is a meaningless letter-acronym or nonsense word (e.g. «اِجوت (EJOT)») into a meaningful Persian sentence/image whose words themselves point to the facts (e.g. a sentence whose words start with or contain the items, a story/image linking the concept to the answer). Each code must be easy to understand without decoding; explain says plainly how each part maps to a fact.
- Every fact in code/explain/keys must match the (enriched) body. Fix codes whose facts were corrected. If the enriched body adds an important list/order/number with no code, you may add a new meaningful code for it.
- Keep the «نکات تستی کامل» table too. Do not put code text into the body.
- Validate: codes is a non-empty list where the original had codes; each item has title, code, explain, kind, keys (list of 2-item lists), emoji.

## Update 2026-12-13 (v2.3.5 → 2.4)
- reports/orig/tips_<id>.json no longer exists. The original codes are ALREADY in L/<id>.json "codes". Review them in place per «Restore codes» (rewrite meaningless acronyms, fix facts). Backup the whole L file to reports/orig/enrich_<id>.json before editing.
- Every key cue (keys[i][0]) must appear literally (character-for-character) inside that code's "code" text. Fix either the cue or the code text.
- Mindmap: no duplicate labels anywhere in the tree; root has 3–7 branches.
- No single-column tables anywhere (convert to 2 columns or a bullet list).
- Validate each lesson with: python3 /workspace/work/moalem2/codes/val2.py <id> (must print OK).
