# Official free sources — index (collected 2026-12-14)

All teacher guides come from the official publisher site **chap.sch.ir** (اداره کل نظارت بر نشر و توزیع مواد آموزشی، سازمان پژوهش و برنامه‌ریزی آموزشی), which states it is the only official distributor of textbook files. Documents come from oerp.ir (سازمان پژوهش) and shora-gc.ir (شورای نگهبان). No commercial/pirated material was downloaded.

Book page = `http://chap.sch.ir/books/<id>`. Each folder holds the PDF parts exactly as listed on that page (`00.pdf` = مقدمه, then بخش ۱…; some pages also list the "فایل کامل کتاب", so a few `.txt` files contain the book text **twice** — e.g. math/g6: lines 1–~13900 are one full copy). The `.txt` beside each folder = `pdftotext` of all parts concatenated.

"Edition" = year printed in the book's front matter (چاپ); "posted" = school-year folder on chap.sch.ir.

Text-quality key: **good** = clean Unicode Persian (only the common pdftotext artefact «ال» for «لا», e.g. «اسالمی» = اسلامی, and lost ZWNJ); **pres-forms** = Arabic presentation-form glyphs, fixed by NFKC in the `.norm.txt` copy (readable); **garbled** = legacy custom font encoding, text unusable without OCR (no Persian OCR model installed here).

## Teacher guides (راهنمای معلم / کتاب معلم) — elementary

| subject | grade | title (as on chap.sch.ir) | book code | edition / posted | URL | local path | text quality |
|---|---|---|---|---|---|---|---|
| ریاضی | 1 | کتاب معلم (راهنمای تدریس) ریاضی (اول دبستان) | 52 | چاپ ۱۳۹۱ (front matter 1390–91) / 96-97 | http://chap.sch.ir/books/5103 | math/g1_5103/ (+ .txt, .norm.txt) | pres-forms → use `.norm.txt` |
| ریاضی | 2 | ریاضی [کتاب معلم ریاضی دوم دبستان] | 55 | چاپ اول ۱۳۹۱ / 96-97 | http://chap.sch.ir/books/5541 | math/g2_5541/ (+ .txt, .clean.txt) | good |
| ریاضی | 3 | — not on chap.sch.ir | | | | | NOT FOUND (only unofficial mirrors, not downloaded) |
| ریاضی | 4 | — not on chap.sch.ir | | | | | NOT FOUND |
| ریاضی | 5 | کتاب معلم ریاضی پنجم دبستان | 70 | چاپ اول ۱۳۹۴ / 94-95 | http://chap.sch.ir/books/3821 | math/g5_3821/ (+ .txt, .clean.txt) | good |
| ریاضی | 6 | کتاب معلم (راهنمای تدریس) ریاضی ششم دبستان | 74/10 | چاپ اول ۱۳۹۵ / 95-96 | http://chap.sch.ir/books/4694 | math/g6_4694/ (+ .txt, .clean.txt; sections digest math/g6_sections.txt) | good (text duplicated: parts + full book) |
| علوم تجربی | 1 | راهنمای معلم علوم تجربی (اول ابتدایی) | 1751 | ۱۴۰۴ / 1404-1405 | http://chap.sch.ir/books/14140 | science/g1_14140/ | good |
| علوم تجربی | 2 | راهنمای معلم علوم تجربی (دوم ابتدایی) | 2751 | ۱۴۰۴ / 1404-1405 | http://chap.sch.ir/books/14117 | science/g2_14117/ | good |
| علوم تجربی | 3 | راهنمای معلم علوم تجربی سوم دبستان | 3751 | ۱۴۰۳ / 1403-1404 | http://chap.sch.ir/books/13101 | science/g3_13101/ | good |
| علوم تجربی | 4 | راهنمای معلم علوم تجربی (چهارم) | 4751 | ۱۴۰۴ / 1404-1405 | http://chap.sch.ir/books/14129 | science/g4_14129/ | good |
| علوم تجربی | 5 | راهنمای معلم علوم تجربی [پنجم] | 71 | ۱۳۹۷ / 97-98 | http://chap.sch.ir/books/6664 | science/g5_6664/ | good |
| علوم تجربی | 6 | کتاب معلم علوم تجربی ششم دبستان | 74/7 | چاپ ۱۳۹۱ / 91-92 (newest on site) | http://chap.sch.ir/books/799 | science/g6_799/ | good |
| فارسی | 1 | کتاب معلم فارسی اول دبستان | 51 | چاپ ۱۳۹۱ / 91-92 (newest mainstream g1 on site) | http://chap.sch.ir/books/748 | farsi/g1_748/ (+ .txt, .norm.txt) | pres-forms → use `.norm.txt` |
| فارسی | 2 | راهنمای معلم فارسی دوم دبستان | 54 | ۱۳۹۶ / 96-97 | http://chap.sch.ir/books/5106 | farsi/g2_5106/ | good |
| فارسی | 3 | راهنمای معلم فارسی سوم دبستان | 58 | ۱۳۹۶ / 96-97 | http://chap.sch.ir/books/5110 | farsi/g3_5110/ | good |
| فارسی | 4 | راهنمای معلم فارسی و نگارش چهارم دبستان | 4721 | ۱۴۰۳ / 1403-1404 | http://chap.sch.ir/books/13096 | farsi/g4_13096/ | good |
| فارسی | 5 | راهنمای معلم فارسی و نگارش پنجم دبستان | 5721 | ۱۴۰۳ / 1403-1404 | http://chap.sch.ir/books/13098 | farsi/g5_13098/ | good |
| فارسی | 6 | راهنمای معلم فارسی و نگارش ششم دبستان | 6721 | ۱۴۰۳ / 1403-1404 | http://chap.sch.ir/books/13100 | farsi/g6_13100/ | good |
| فارسی (استثنایی) | 2–6 | فارسی (راهنمای معلم) — دانش‌آموزان با نیازهای ویژه ذهنی | 571 (file C52721) | 1402-1403 | http://chap.sch.ir/books/12086 | farsi/x_special_needs_12086/ | good — NOTE: special-needs guide, not mainstream; kept only for reference |
| قرآن | 1–6 | نهج القرآن، راهنمای معلم قرآن اول تا ششم ابتدایی | 1701 | ۱۴۰۱ / 1401-1402 | http://chap.sch.ir/books/10195 | quran/g0_10195/ | good |
| قرآن | 1 | راهنمای معلم آموزش قرآن اول دبستان | 53/1 | ۱۳۹۶ / 96-97 | http://chap.sch.ir/books/5104 | quran/g1_5104/ | good |
| قرآن | 2 | راهنمای معلم آموزش قرآن [دوم] | 57/1 | ۱۳۹۶ / 96-97 | http://chap.sch.ir/books/5502 | quran/g2_5502/ | good |
| قرآن | 3 | کتاب معلم (راهنمای تدریس) آموزش قرآن پایه سوم دبستان | 61 | ۱۳۸۹ / 96-97 | http://chap.sch.ir/books/5116 | quran/g3_5116/ (+ .norm.txt) | pres-forms → use `.norm.txt` |
| قرآن | 4 | کتاب معلم آموزش قرآن چهارم دبستان | 66 | ? / 91-92 | http://chap.sch.ir/books/798 | quran/g4_798/ | **garbled** (legacy font encoding; needs OCR) |
| قرآن | 5 | کتاب معلم آموزش قرآن پنجم دبستان | 72 | ? / 92-93 | http://chap.sch.ir/books/1952 | quran/g5_1952/ | **garbled** (needs OCR) |
| قرآن | 6 | کتاب معلم آموزش قرآن ششم دبستان | 74/3 | ۱۳۹۱ / 96-97 | http://chap.sch.ir/books/5124 | quran/g6_5124/ | good |

Older duplicates also listed on chap.sch.ir (not downloaded): math g1 789, g2 893, g6 896 (91-92); science g4 8941 (1399-1400), g5 1951 (87-88); farsi g2 844, g6 4749/1017; quran g1 790, g2 796, g6 872.

## Official documents (for مشاور واحد آموزشی / آموزگار)

| document | issuer | URL | local path | text quality |
|---|---|---|---|---|
| سند تحول بنیادین آموزش و پرورش (۱۳۹۰) | سازمان پژوهش (old.oerp.ir) | http://old.oerp.ir/sites/default/files/sanad-tahavol.pdf | docs/sanad_tahavol_oldoerp.pdf/.txt | good (36 pp; some decorative glyph lines) |
| برنامه درسی ملی جمهوری اسلامی ایران (مصوب ۱۳۹۱) | سازمان پژوهش (oerp.ir) | https://www.oerp.ir/Portals/0/راهنمای برنامه درسی/  .pdf?ver=sCXcrP_j7i3WFuan3zYAvQ%3D%3D | docs/barname_darsi_melli_oerp.pdf/.txt | good (69 pp) |
| برنامه درسی ملی (copy) | old.oerp.ir | http://old.oerp.ir/sites/default/files/banner/BarnameDarsiMelli139112.pdf | docs/barname_darsi_melli_oldoerp.pdf/.txt | good (same text) |
| قانون اساسی + نظرات تفسیری شورای نگهبان | شورای نگهبان (shora-gc.ir) | https://shora-gc.ir/files/fa/news/1398/9/21/4354_236.pdf | docs/ghanoon_asasi_shora_gc.pdf/.txt | good (313 pp) |

Not downloadable from this sandbox (connection failed; reachable only via web search/browser): sce.ir (سند تحول and the 1404 «ترمیم‌یافته» revision: https://sce.ir/media/archive_media_file/1_19979175136.pdf), rc.majlis.ir (constitution HTML), ketab.medu.ir, roshd.ir (403). The Article 28 1404 booklet's full source list was not re-checked here (earlier project notes: /workspace/work/books2/).
