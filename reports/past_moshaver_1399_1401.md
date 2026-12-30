# Counselor (مشاور واحد آموزشی) past booklets added to past.json — 2026-12-18

Added (tools/add_past_exams.py, source transcription tools/past_extra/src_moshaver_1400_1401.py):
- ie_moshaver-1400-1401-840A — دفترچه 840A (فراگیر نهم ۱۴۰۰-۱۴۰۱، کد شغلی ۳۴۰۰): 61 Qs (106–133, 136–141, 144–170). No key (answer -1, «کلید رسمی یافت نشد»), keyType "none".
- ie_moshaver-1400-1401-537E — دفترچه 537E (same exam, other session): 34 Qs (115–148). No official key; 22 Qs carry the UNOFFICIAL user-submitted probable key from iranestekhdam (keyType "unofficial", explain says so); 12 Qs (128–137, 144, 146) answer -1.
Subjects: اصول و فنون/مشاوره مدرسه/مشاوره شغلی → c_principles; مشاوره خانواده → c_theory; روان‌شناسی تربیتی/یادگیری → s_edpsy (no c_* subject fits these two).
Backup of previous past.json: reports/orig/past_before_moshaver_1400.json.

Missing / not added:
- 1399 counselor booklet: NOT found free. iranestekhdam's «سوالات تخصصی مشاور واحد آموزشی سال 99» PDF is actually photos of booklet 840A (+1 unrelated page); e-estekhdam's «فراگیر هشتم ۱۳۹۹» file needs a site login.
- 840A: Q134, Q143 (page not photographed), Q135 (stem cut), Q142 (options 3–4 cut).
- 537E: only booklet pages 3–5 were photographed (Q115–148). The iranestekhdam typed file also has further 537E questions (روان‌شناسی تربیتی/یادگیری) without numbers or images — not added.
- Low-confidence readings: 840A Q144 (line starts slightly cut), Q166 option 4 (first word under a smudge); 537E Q115–126 (low-res page, text cross-checked with typed copy).

Sources (local copies in sources/past_moshaver/):
- 840A: https://iranestekhdam.ir/storage/medias/2024-11-14/1731575301_1651999930_سوالات-مشاور-واحد-آموزشی-840A-سال-1401.pdf
- 537E: https://iranestekhdam.ir/storage/medias/2022-05-08/1652002450_سوالات-تخصصی-مشاور-واحد-آموزشی-دفترچه-537E-سال-1401.pdf
- "سال 99" (really 840A): https://iranestekhdam.ir/storage/medias/2022-08-03/1659510728_سوالات-تخصصی-مشاور-واحد-آموزشی-سال-99.pdf
- Unofficial key: https://iranestekhdam.ir/storage/medias/2022-05-31/1653980746_سوالات-و-پاسخنامه-احتمالی-مشاور-واحد-آموزشی-سال-1401.pdf
- Listing pages: iranestekhdam «دانلود رایگان سوالات استخدامی مشاور واحد آموزشی» and «سوالات استخدامی سازمان سنجش» (840A & 537E both under فراگیر نهم 1400-1401).
Validation: past.json parses, 28 exams / 3032 Qs, field types match PastExam/PastQ, the 26 old entries are byte-identical in content; gradle :app:compileReleaseKotlin :app:mergeReleaseAssets → BUILD SUCCESSFUL. APK not built; version, notes.json, codes/L untouched.

## Follow-up search 2026-12-18 (۲) — نتیجه: یافت نشد (past.json unchanged)
- 1399 booklet: e-estekhdam file-generator/cglh7i («اصل سوالات تخصصی مشاور واحد آموزشی فراگیر هشتم ۱۳۹۹») — curl confirms page says «برای دانلود فایل ابتدا وارد شوید» (2nd failed attempt; needs a site account). iranarze blog (estekhdam171, estekhdam162) lists no counselor 1399 file; 24soal/iran-soal/estekhdam.in only sell packs; telegram/virgool searches gave nothing downloadable.
- Keys: iranestekhdam «پاسخنامه ارسالی کاربران» zips for فراگیر هشتم 1399, آموزش و پرورش 1399, فراگیر نهم 1400-1401 checked — only عمومی/تخصصی‌مشترک subjects, no counselor key. sanjesh.org publishes no key for these booklets. iranarze free «اصل-سوالات-استخدامی-مشاور-واحد-آموزشی-1401.pdf» = same 34 Qs of 537E, typed, NO key (key only in paid pack).
- No changes made to past.json or add_past_exams sources.
