# Brief 2: complete lesson + meaningful mnemonics + meaningful mind map (Moalem28)

Persian study app for Iran's Article-28 teacher recruitment exam (users: psychology-bachelor candidates). The user demands: "lesson content complete complete complete; meaningful mnemonics (کدینگ); meaningful mind maps; everything full." They also hate long run-on paragraphs: they want content in tables, boxes, coloured sections.

Source (READ ONLY): /workspace/work/moalem2/Moalem28/app/src/main/assets/notes.json
(list of subjects {subjectId,title,summary,lessons:[{id,title,body,codes,mindmap,questions}]}). Load with python.
Also read /workspace/work/moalem2/codes/BRIEF.md — its rules for GOOD کدینگ and mind maps apply fully (schemas too).

## Output — one file per lesson
/workspace/work/moalem2/codes/L/<lessonId>.json = {"body": "...markdown...", "codes": [...], "mindmap": {...}}
- If that file ALREADY exists, it has good new codes+mindmap: load it, keep its codes and mindmap (you may fix a clear factual error), and add/replace only "body". Otherwise write all three.
- Write each lesson's file as soon as that lesson is finished (json.dump ensure_ascii=False, indent=1), so partial progress is kept. Work lesson by lesson; do not draft everything first.

## The new "body" (markdown the app renders)
Supported syntax ONLY: `### heading`, `| a | b |` tables (first row = header; no |---| needed), `- bullet`, `1. numbered`, `> line` (rendered as a highlighted «نکته تستی» box; several consecutive > lines = one box with bullets), `**bold**`. No HTML, no images, no nested lists, no code blocks.
1. KEEP every correct fact of the current body (don't lose content); fix clear errors.
2. COMPLETE it: add what the lesson topic should cover for this exam but is missing — definitions, classifications, steps, names↔theories, numbers, article numbers, examples — based on the official source for this subject (named in the subject's summary/the lesson) and standard textbook knowledge. Only add facts you are highly confident about; you may verify with web_search/web_fetch. Anything you can't verify gets «(با منبع چک شود)». Never invent article numbers, dates, page numbers or statistics.
3. STRUCTURE: no paragraph longer than ~2 lines (~220 chars). Prefer: tables for any comparison / pairs / lists-with-attributes; bullets for lists; numbered for ordered steps/stages; **bold** key terms; 2–5 `>` نکته تستی boxes per lesson with the most testable traps.
4. Order: short intro (1–2 lines) → sections (### …) → final section «### جمع‌بندی در یک نگاه» = one table summarising the whole lesson.
5. Typical length: 1.3× to 2× the old body where content was missing; don't pad.
6. Persian, clear, exam-oriented. Keep the lesson id/title unchanged (don't output them).

## Codes and mind map
If writing them (file didn't exist): follow BRIEF.md exactly, based on the NEW body (3–6 codes; every cue verbatim in code; real techniques: سرواژه / جمله‌سازی / عدد-تصویر / داستان / مقایسه; explain decodes + «نکته تستی»; mind map 3–7 branches with emoji, short labels ≤5 words, ≤3 levels under root, no duplicates, no trailing punctuation). Use Persian quotes “ ” inside python strings, never ASCII ".

## Validate each file before moving on
python: json loads; body non-empty and contains '### جمع‌بندی در یک نگاه' and at least one table; every code has title, code, explain, kind, keys, emoji; every cue in keys appears in code; mindmap depth ≤ 4 levels total, no empty labels.

Final reply: short English list: lessonId → done / not done. Don't ask the user anything. If you run out of time, stop cleanly — files already written count.


## Extra rule (2026-12-09)
Always leave a blank line between two consecutive tables; otherwise the app parser merges them into one. Inside table cells never use a literal | (write «قدر مطلق» etc.).
