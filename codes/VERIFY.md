# Verification pass brief (Moalem28)

You verify facts marked «(با منبع چک شود)» in lesson files /workspace/work/moalem2/codes/L/<id>.json (JSON with keys body, codes, mindmap...). Language: Persian content.

For each lesson id you are given:
1. Copy the file first to /workspace/work/moalem2/reports/orig/verify_<id>.json (if not already there).
2. Find every «(با منبع چک شود)» mark and the claim it qualifies (date, number, article, name, list, answer key).
3. Check the claim, in this order:
   a. The user's own sources: /workspace/work/moalem2/src/*.txt (main.txt is the main study text; p*.txt pages) and /workspace/work/moalem2/defa_src/*.txt. Use grep with key Persian words/numbers (try both Persian and Latin digits).
   b. If not settled there, web_search + web_fetch reliable sources (official sites: medu.ir, sanjesh.org, majlis.ir/rc.majlis.ir, qavanin.ir, Wikipedia fa with citations, textbook sites chap.sch.ir).
4. Outcome per claim:
   - Confirmed: remove the mark (and any extra space).
   - Wrong: correct the claim in body (and in codes/mindmap if the same fact appears there), remove the mark.
   - Can't settle with a source: keep the mark unchanged.
   Never invent a fact. Change only what a source supports.
5. Keep JSON valid (json.load must succeed; write with ensure_ascii=False, indent=1). Keep body markdown rules: a blank line between consecutive tables; no literal `|` inside a table cell; keep the heading «### جمع‌بندی در یک نگاه».
6. Do not touch notes.json or build anything.

Report back (short, Persian or English): per lesson, each claim → confirmed / corrected (old → new, source URL or file) / still unverified. Stop after 2 failed loops on one claim and mark it unverified.
