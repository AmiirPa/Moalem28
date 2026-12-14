# Brief: rewrite mnemonics (کدینگ) and clean mind maps — Moalem28 study app

Source data (READ ONLY): /workspace/work/moalem2/Moalem28/app/src/main/assets/notes.json
It is a JSON list of subjects: {subjectId, title, summary, lessons:[{id, title, body (markdown), codes:[...], mindmap:{t,e,c:[...]}, questions:[...]}]}.
Persian study app for Iran's Article-28 teacher recruitment exam. Users are Persian-speaking candidates.

The user complained: the current «کدینگ»s are not meaningful. Many just restate a fact («سؤال فکر را برمی‌انگیزد، تمرین مهارت را تثبیت می‌کند») or are trivial; "explain" often adds nothing. Mind maps should be clean.

## Your output
For EACH subject assigned to you write /workspace/work/moalem2/codes/<subjectId>.json :
{"<lessonId>": {"codes": [ ...Mnemonic... ], "mindmap": { ...MindNode... }}, ...}  — one entry for EVERY lesson of the subject (same lesson ids).
Mnemonic schema: {"title": "...", "code": "«...»", "explain": "...", "kind": "سرواژه|جمله‌سازی|داستان|تصویرسازی|عدد-تصویر|قافیه/شعر|مقایسه/تقابل", "keys": [["cue","term"], ...], "emoji": "one emoji"}
MindNode schema: {"t": "label", "e": "emoji (optional)", "c": [children]}  (no other keys)

## What a GOOD کدینگ is
- It encodes something that is genuinely HARD to remember and likely to be asked: an ordered list (stages, steps, levels), a set of items (types, components, principles), number↔thing pairs (article numbers, years, counts, percentages), person↔theory/concept, or a confusing pair (A vs B).
- It uses a real memory technique so that the cue TRIGGERS the term:
  * سرواژه: first letters/syllables of the items form a meaningful, easy Persian word or phrase (e.g. items → «کتاب»). Check every letter actually maps.
  * جمله‌سازی/داستان: a vivid short sentence or mini-story whose words SOUND LIKE or START LIKE the terms, in the right order.
  * عدد-تصویر: tie numbers to concrete images (۲ = قو، ۳ = سه‌پایه، ۵ = دست، ۷ = هفت‌سین، ۱۲ = دوازده امام/ماه، ...) or to dates/known numbers.
  * تصویرسازی: a striking visual scene that links the concept to its key feature.
  * مقایسه/تقابل: short contrastive formula for easily-confused pairs.
- "keys" = each cue (exact fragment appearing in the code text) → the term it stands for. Every cue MUST appear verbatim in "code".
- "explain" decodes it fully and adds the exam point (e.g. «نکته تستی: ...»), 1–3 short sentences. Never empty, never just "مرداد ۱۴۰۴".
- Short: code ≤ ~25 words. Natural, grammatical Persian, a bit funny/vivid is good. No offensive or religiously disrespectful content (be respectful with Quran, Imams, religious topics — for those prefer سرواژه/عدد-تصویر/مقایسه over jokes).
- FACTUALLY EXACT: every fact must come from the lesson body itself (don't add facts that are not in the body). If the body says X, encode X.
- 3–6 codes per lesson, covering the most testable lists/numbers in that lesson; no two codes for the same fact. Drop the old weak ones; keep an old one only if it already meets this bar (you may polish it).

## Mind map rules
- Root t = short lesson topic (≤ 4 words) with an emoji.
- 3–7 main branches, each with an emoji "e", in a logical order following the lesson body.
- Children labels SHORT (≤ 5 words, ideally 2–3), key words not sentences; max depth 3 below root; 2–5 children per branch; no duplicate labels; no trailing punctuation; numbers/names exact as in the body.

## Process
- Use python to load notes.json and read each lesson body fully before writing its codes. Write the files with python json.dump(ensure_ascii=False, indent=1).
- Validate: every lesson id present; each code has title/code/explain/kind/keys/emoji; every cue in keys appears in code text; mindmap depth ≤ 4 levels total, no empty labels.
- Reply with a short English summary: per subject → lessons, codes count, and 2 example codes you're proud of. Don't ask the user anything.
