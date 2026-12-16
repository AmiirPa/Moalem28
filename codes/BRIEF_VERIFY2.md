# Verify pass 2 (Moalem28) — resolve EVERY «(با منبع چک شود)» mark

Follow /workspace/work/moalem2/codes/VERIFY.md with these changes:

- The old src/ and defa_src/ folders no longer exist. Local sources: /workspace/work/moalem2/sources/docs/*.txt (سند تحول بنیادین, برنامه درسی ملی, قانون اساسی شورای نگهبان). Otherwise web_search + web_fetch: official/reliable sources (medu.ir, sanjesh.org, rc.majlis.ir, qavanin.ir, dotic.ir, chap.sch.ir textbooks, noormags/civilica/magiran papers, Persian Wikipedia with citations, standard English references for psychology/measurement: APA, Britannica, original authors). Fetch the page before relying on it.
- The user wants ALL marks resolved. Goal: zero «(با منبع چک شود)» left in your lessons.
  - Confirmed → remove mark.
  - Wrong → correct body (+ codes/mindmap/tips anywhere the same fact appears in that file) and remove mark.
  - Sources genuinely disagree (different textbooks/authors give different lists, orders, numbers) → keep the version of the most authoritative/most exam-used source (Iranian Persian textbooks used for استخدامی exams, e.g. سیف for روانشناسی پرورشی/سنجش, برک/ماسن for رشد), and replace the mark with a short attribution, e.g. «(طبق سیف؛ برخی منابع … می‌گویند)». Remove the mark.
  - Agent-written illustrative examples (no fact to verify) → relabel as «(نمونهٔ آموزشی)» and remove the mark.
  - Truly no source anywhere after 2 search loops → if the claim is minor and unsupported, delete or soften it to what sources DO support; if it's central, rewrite it to the sourced version. Don't leave the mark. Never invent facts.
- Before editing a lesson, back it up to /workspace/work/moalem2/reports/orig/verify2_<id>.json (if not there).
- After editing, run: python3 /workspace/work/moalem2/codes/val2.py <ids...> — all must be OK. Do NOT run merge.py, build_content.py, merge_books.py or any build. Don't touch notes.json/content.json or the app.
- Also check grep: no «با منبع چک شود» remains in your files.

Report (short): per lesson, each mark → confirmed / corrected (old→new, source URL) / attributed / relabeled / removed. Plus final val2 line and remaining mark count (should be 0).
