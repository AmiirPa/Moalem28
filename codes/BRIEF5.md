# Books pass (Moalem28): exact, complete bibliographic data for every source

User (Persian), 2026-12-10: «تو فهرست منابع اسم رسمی انتشارات رو دقیق بنویس، اسم دقیق نویسنده، اسم دقیق ناشر، کامل کامل کامل، کل کل کل منابع رو بنویس».

The app's «منابع و کتاب‌ها» list comes from the "books" array in /workspace/work/moalem2/Moalem28/app/src/main/assets/content.json (fields: id, title, author, publisher, scope, note, verified). DO NOT edit content.json or build_content.py yourself (other workers run in parallel). Write your result ONLY to /workspace/work/tips_scratch/books/<your handle>.json.

For each book id you are given:
1. Read its current entry in content.json.
2. Research (web_search + web_fetch; no browser): the Sanjesh booklet source lists (دفترچه راهنمای آزمون استخدامی آموزش و پرورش / ماده ۲۸, 1402, 1403, 1404, and 1405 if published), the publisher's own site, National Library of Iran catalog (opac.nlai.ir), ketab.ir (خانه کتاب), chap.sch.ir / roshd for textbooks and teacher guides, rc.majlis.ir / sce.ir for laws and documents, reputable bookstores (iranketab, gisoom, fidibo, 30book) for edition data.
3. Fill EXACT values in Persian:
   - title: the full official title exactly as printed (with subtitle).
   - author: every author's full name exactly as on the book (with title like دکتر only if the book prints it); for translations: original author(s) + «ترجمه» + every translator; editors/compilers as «تدوین»/«گردآوری». For official documents: the approving body exactly.
   - publisher: the publisher's official registered name exactly (e.g. «سازمان مطالعه و تدوین کتب علوم انسانی دانشگاه‌ها (سمت)», «نشر دوران», «انتشارات صدرا»), city; for documents the official publishing body / official text source.
   - edition/year, ISBN, page count when found → put in "note" (keep useful existing note content, e.g. which booklet year lists it).
   - scope: keep unless the booklet states a different scope.
   - verified: true only if title+author+publisher were confirmed in a fetched authoritative page.
4. Never invent. Anything not confirmed → keep the current value and add «(با منبع چک شود)» to that field.

User follow-up (19:10): «اسم نویسنده، اسم مترجم، اسم ناشر، اسم انتشارات، سال چاپ و ... همگی کامل کامل کامل». So also fill these NEW separate fields for every book (empty string only if truly not applicable, e.g. no translator):
   - translator (all translators, exact), editor (ویراستار/تدوین/گردآوری if any), publisher (official publisher name), imprint (نام انتشارات/نشر as printed if different from the legal publisher, e.g. «نشر صهبا» under «مؤسسه فرهنگی هنری ایمان جهادی»), city, first_year (سال چاپ اول, Persian solar year), latest_edition (نوبت/سال آخرین چاپ و ویرایش found), isbn, pages, original_title (for translations), original_year.
   Uncertain values get «(با منبع چک شود)».

Output JSON: {"books": [ {id,title,author,publisher,scope,note,verified,"sources":[urls],"changed":[field names]} ... ], "missing": [ ... ]}.
"missing": ONLY if your task says so: sources that appear in any official booklet (1402–1405) for these jobs — آموزگار ابتدایی، آموزگار استثنایی، مشاور واحد آموزشی، مربی امور تربیتی، دبیر علوم دفاعی (and general/common sections) — but have no entry in content.json books; give full exact data for each, plus "for": which job/subject and booklet year.
Final reply: short English summary (how many changed, how many verified, missing count). Don't ask the user anything. If you loop on one step more than twice, move on and report it.
