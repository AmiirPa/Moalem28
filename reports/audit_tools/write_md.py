import json, collections
ROOT = '/workspace/work/moalem2'
o = json.load(open(f'{ROOT}/reports/content_audit.json'))
L = o['lessons']
DESC = {
 'hedge_unverified': 'برچسب «(تأیید نشده)» / «جزئیات تأیید نشده» در متن',
 'hedge_unverified_text': '«تأیید نشده» بدون پرانتز (اغلب «کلید؛ تأیید نشده»)',
 'hedge_key_unsourced': '«طبق کلید» بدون شماره سؤال و سال',
 'hedge_inference': '«(برداشت درسنامه…)»',
 'hedge_not_found': '«یافت نشد»',
 'hedge_conflicting_sources': '«برخی منابع / منابع متفاوت‌اند» (اختلاف حل‌نشده)',
 'source_not_available': 'اعتراف به «متن کامل در دسترس نبود» → درس بر پایه خلاصه',
 'secondary_web_source': 'استناد به سایت‌های خلاصه (iranarze/blogfa…) در متن درس',
 'secondary_source_label': 'برچسب «به نقل از خلاصه‌های آزمون»',
 'placeholder': 'متن جای‌نگهدار',
 'ellipsis_suspicious': '«…» در پایان خانه جدول/سطر (متن بریده)؛ ۱۱۴ مورد در جدول ۱۷۷ اصل g_law_13',
 'ellipsis': '«…/...» میان جمله (اغلب «و…»؛ کم‌اهمیت)',
 'truncated_cell': 'خانه جدول که با «و/که/را» تمام می‌شود (جمله ناتمام)',
 'truncated_sentence': 'سطر متن که با حرف ربط/ویرگول تمام می‌شود',
 'table_empty_cell': 'خانه خالی در جدول (معمولاً ستون آخر خالی)',
 'table_dash_cell': 'خانه‌ای که فقط «—» دارد (اطلاعات خالی)',
 'table_cell_too_long': 'خانه بلندتر از ۱۶۰ نویسه (قاعده HANDOFF: ~۱۲۰)',
 'table_header_only': 'جدول تک‌سطری',
 'duplicate_paragraph': 'سطر/پاراگراف تکراری در همان درس (اغلب تکرار ردیف متن در «نکات تستی»)',
 'missing_traps_section': 'نبود بخش «دام‌های آزمون»',
 'missing_from_zero_section': 'نبود بخش «از صفر» (۲۸۵ درس دارند)',
 'missing_10min_section': 'نبود بخش «اگر فقط ۱۰ دقیقه وقت داری»',
 'mindmap_leaf_not_in_body': 'برگ نقشه ذهنی که واژه‌هایش در متن نیست',
 'english_untranslated': 'جمله انگلیسی ترجمه‌نشده',
 'thin_lesson_bottom15': 'درس در ۱۵٪ پایین شاخص ترکیبی حجم/ساختار نسبت به میانه همان درس',
 'thin_sections': 'تعداد بخش کمتر از نصف میانه', 'thin_tip_rows': 'ردیف نکات تستی کمتر از نصف میانه',
 'contradiction': 'تعارض با درس دیگر درباره یک واقعیت',
 'coverage_range_partial': 'عنوان بازه‌ای را وعده داده که متن کامل ندارد',
}
def subj_title(s):
    for lid, r in L.items():
        if r['subject'] == s: return s
    return s
md = []
A = md.append
tt = o['totals_by_type']
nles_def = sum(1 for r in L.values() if r['defects'])
A('# ممیزی محتوای درس‌های معلم ۲۸ (فقط خواندنی)')
A('')
A('تاریخ: ۲۵ آذر ۱۴۰۵ (2026-12-16). دامنه: `codes/L/*.json` — ۴۱۱ درس، ۳۱ درس‌نامه. هیچ فایلی ویرایش نشد. خروجی ماشینی: `reports/content_audit.json`؛ اسکریپت‌ها: `reports/audit_tools/` (audit.py، coverage.py، syllabus.py، facts.py، build_report.py، write_md.py).')
A('')
A('## خلاصه')
hi = collections.Counter()
for r in L.values():
    for d in r['defects']: hi[d['severity']] += 1
A(f'- کل نقص‌های ثبت‌شده: **{sum(tt.values())}** در **{nles_def}** درس (high: {hi["high"]}، med: {hi["med"]}، low: {hi["low"]}).')
hedge_types = ['hedge_unverified', 'hedge_unverified_text', 'hedge_key_unsourced', 'hedge_inference', 'hedge_not_found', 'source_not_available', 'placeholder']
hedge_les = sorted({lid for lid, r in L.items() for d in r['defects'] if d['type'] in hedge_types})
A(f'- **تردیدهای باقی‌مانده** (تأیید نشده / طبق کلید بی‌نشانی / برداشت درسنامه / یافت نشد / متن در دسترس نبود): {sum(tt.get(t,0) for t in hedge_types)} مورد در {len(hedge_les)} درس. هیچ «TODO»، «XXX»، موجیبیک (`�`, `Ã`)، گلیف ارائه‌ای عربی یا آرتیفکت pdftotext («اسالم»، «کالس») در متن‌ها پیدا نشد؛ «با منبع چک شود» صفر است (پاک‌سازی ۱۶ آذر موفق بوده).')
A(f'- **جدول‌ها**: {tt.get("table_empty_cell",0)} ردیف با خانه خالی، {tt.get("table_dash_cell",0)} ردیف با خانه «—»، {tt.get("table_cell_too_long",0)} خانه بلندتر از ۱۶۰ نویسه؛ ناهمخوانی تعداد خانه‌ها و جدول تک‌ستونی **صفر** (ساختار جدول‌ها سالم است).')
A(f'- **متن بریده**: {tt.get("ellipsis_suspicious",0)} «…» در پایان خانه/سطر (۱۱۴ تا در جدول ۱۷۷ اصل `g_law_13` که متن اصول را وسط جمله قطع کرده) + {tt.get("truncated_cell",0)} خانه ناتمام.')
A(f'- **ساختار**: {tt.get("missing_traps_section",0)} درس بخش «دام‌ها» ندارند؛ {tt.get("missing_from_zero_section",0)} درس «از صفر» و «۱۰ دقیقه» ندارند (ناهمسانی قالب). همه ۴۱۱ درس «نکات تستی کامل» و «جمع‌بندی در یک نگاه» دارند؛ همه کدینگ (≥۳ کد، بدون فیلد خالی، همه cueها عیناً در متن کد) و نقشه ذهنی (۳–۷ شاخه، بدون برچسب تکراری) دارند. {tt.get("mindmap_leaf_not_in_body",0)} برگ نقشه ذهنی در متن نیامده.')
A(f'- **تکرار**: {tt.get("duplicate_paragraph",0)} سطر تکراری درون‌درسی (بیشتر ردیف‌هایی که عیناً در «نکات تستی» دوباره آمده‌اند).')
A(f'- **تعارض بین درس‌ها**: {len(o["contradictions"])} واقعیت متعارض تأییدشده (جدول بخش ۵) — مهم‌ترین: تاریخ همه‌پرسی جمهوری اسلامی (`d_defa_1_3`)، طول مرز خشکی (`g_info_7` در برابر `p_social_7`)، شرط بازنشستگی اجباری (`g_law_9` در برابر `g_law_14`).')
cov = o['coverage']
miss = [(s, x) for s, v in cov.items() for x in v if x['status'] == 'missing']
part = [(s, x) for s, v in cov.items() for x in v if x['status'] == 'partial']
A(f'- **پوشش سرفصل**: از {sum(len(v) for v in cov.values())} سرفصل چک‌لیست (۳۱ درس‌نامه)، {len(miss)} سرفصل در هیچ درسی نیامده و {len(part)} فقط در حد اشاره. درس‌ها از نظر گستره کامل‌اند؛ کمبود اصلی **عمق** است، نه سرفصل جاافتاده (بخش ۱).')
A('- **کم‌حجم‌ها**: کوتاه‌ترین درس ۸٫۸ هزار نویسه است؛ هیچ درس «خالی» نیست. ۶۰ درس در ۱۵٪ پایین شاخص ترکیبی هستند (بخش ۲).')
A('')
A('> هشدار روش: شمارش‌ها با اسکریپت است. انواع پرنویز (ellipsis، table_dash_cell، table_cell_too_long، duplicate_paragraph) را بازبینی کردم و قاعده‌ها را تنگ کردم (مثلاً «…» داخل گیومه، «و…» و نمونه‌های دستوری فارسی/انگلیسی کنار گذاشته شد)، اما هنوز درصدی مثبت کاذب دارند. انواع hedge/contradiction/coverage_range/source_not_available دقیق‌اند.')
A('')
# 1 coverage
A('## ۱. پوشش منابع و سرفصل‌ها')
A('')
A('روش: برای هر درس‌نامه، چک‌لیست سرفصل از (الف) منابع و محدوده رسمی ثبت‌شده در `content.json` (دفترچه ۱۴۰۴)، (ب) فهرست فصل‌های کتاب منبع (کری ۱۶ فصل، هالجین ۱۵ فصل، سیف، شعبانی، هالاهان، کرمی، معرفت، قرائتی…)، (ج) اسناد محلی `sources/docs` ساخته شد و در متن همه درس‌های آن درس‌نامه جست‌وجو شد. «missing» = هیچ اشاره‌ای؛ «partial» = ۱–۲ اشاره بدون تیتر. فهرست فصل‌های کتاب‌ها از دانش عمومی است و با چاپ موجود کاربر باید تطبیق شود. چک‌لیست کامل: `reports/audit_tools/syllabus.py`.')
A('')
A('### ۱-۱. سرفصل‌های جاافتاده یا ناقص (تأییدشده با grep)')
A('')
A('| درس‌نامه | سرفصل | وضعیت | مرجع | توضیح |')
A('|---|---|---|---|---|')
NOTES = {
 'سببی (causative have/get)': 'ساختار have/get something done در هیچ درس g_eng نیست؛ در دستور زبان عمومی کارشناسی پرتکرار است.',
 'مثلثات مقدماتی (sin/cos)': 'اختیاری؛ در «ریاضی و آمار مقدماتی» سطح کارشناسی گاهی می‌آید. اولویت پایین.',
 'مدیریت کلاس (سیف)': 'در محدوده سیف (بخش ۲–۵) برای آموزگار؛ در s_edpsy نیامده (فقط در s_teach). با فهرست چاپ هفتم تطبیق شود.',
 'ناشنوا-نابینایی/چندمعلولیتی': 'فصل مستقل هالاهان و کافمن؛ در s_edpsy_9/17 نیامده.',
 'رشد جسمی و حرکتی': 'برک فصل‌های رشد جسمانی (هر دوره)؛ در ۱۵ درس s_dev عبارت «رشد جسمی/حرکتی» نیست.',
 'برنامه درسی ملی: جدول زمان دوره‌ها': 'جدول ساعات هفتگی حوزه‌ها در برنامه درسی ملی (sources/docs) پوشش داده نشده.',
 'رمزگشایی از دنیای نوجوانی': 'در bookIds مشاور (c_principles) هست ولی فقط در t_role_10 (شغل مربی) درس دارد؛ داوطلب مشاور در درس‌نامه خودش آن را نمی‌بیند.',
 'پیشگیری اولیه از اعتیاد (کتاب معلم ۵۳/۸)': 'در bookIds مشاور هست؛ چهار درس t_care_9..12 دارد ولی در c_principles فقط دو اشاره.',
 'کودک‌آزاری و نشانه‌ها': 'نشانه‌ها و انواع کودک‌آزاری/غفلت (پایه تکلیف گزارش) در t_care نیامده؛ قانون حمایت فقط از نظر حقوقی.',
 'نقشه‌خوانی و جهت‌یابی': 'در هیچ درس d_defa_1/2 نیست. اگر در کتاب آمادگی دفاعی چاپ فعلی هست (با فهرست کتاب ۹۱۵/۱۱۰۲۱۵ تطبیق شود) سرفصل جاافتاده است.',
 'ادبیات و هنر دفاع مقدس': 'ادبیات پایداری/هنر دفاع مقدس از «آشنایی با علوم و معارف دفاع مقدس» در d_defa_3 نیامده.',
}
for s, x in miss + part:
    A(f"| {s} | {x['topic']} | {x['status']} ({x['mentions']}) | {x['ref']} | {NOTES.get(x['topic'], '')} |")
A('')
A('### ۱-۲. درس‌هایی که فصل/بازه را ناقص پوشش می‌دهند')
A('')
A('- `p_science_9` و `p_science_11`: عنوان «۱۴ درس» است و جدول درس‌به‌درس دارد، اما ستون ملاک ارزشیابی برخی درس‌ها «—» است (مثلاً p_science_11 درس ۴). ')
A('- `g_law_6` (اصول ۱۱۳–۱۵۵) اصل ۱۴۴ را ندارد؛ `g_law_7` (۱۵۶–۱۷۷) اصول ۱۶۲ و ۱۷۴ را در متن فصل ندارد (فقط در g_law_12/13 آمده).')
A('- `g_law_13` «جدول کامل ۱۷۷ اصل»: متن ۱۱۴ اصل وسط جمله با «…» قطع شده است؛ برای سؤال‌های «متن اصل» ناقص است.')
A('- درس‌هایی که خودشان می‌گویند متن کامل منبع را نداشته‌اند (پوشش بر پایه خلاصه):')
for lid in sorted({lid for lid, r in L.items() for d in r['defects'] if d['type'] == 'source_not_available'}):
    ev = [d for d in L[lid]['defects'] if d['type'] == 'source_not_available'][0]
    A(f"  - `{lid}` ({L[lid]['title'][:70]}) — L{ev.get('line','')}: «{ev['evidence'][:150]}»")
A('')
A('### ۱-۳. وزن آزمون در برابر تعداد درس')
A('')
A('| درس‌نامه | سؤال ۱۴۰۴ | تعداد درس | میانه حجم (نویسه) | سؤال به ازای هر درس |')
A('|---|---|---|---|---|')
cnt = collections.Counter(r['subject'] for r in L.values())
rows = []
for s, n in cnt.items():
    q = o['subject_questions_1404'].get(s) or 0
    rows.append((q / n if n else 0, s, q, n, o['subject_medians'][s]['chars']))
for ratio, s, q, n, ch in sorted(rows, reverse=True):
    A(f'| {s} | {q} | {n} | {int(ch)} | {ratio:.1f} |')
A('')
A('چهار بخش دفاعی (`d_defa_1..4`) با ۱۴–۱۵ سؤال فقط ۵–۶ درس دارند و یکی از آن‌ها «درسنامه فشرده» است؛ کم‌عمق‌ترین بخش برنامه نسبت به وزن آزمون همین‌جاست. بعد از آن `g_ict` (۱۴ سؤال، ۸ درس) و `g_eng` (۱۲ سؤال، ۹ درس). `c_psychopath`، `c_principles`، `c_theory`، `c_psychometric` (مشاور، ۱۴–۱۵ سؤال) با ۱۲–۱۳ درس متوسط‌اند.')
A('')
# 2 thin
A('## ۲. درس‌های کم‌حجم (۱۵٪ پایین)')
A('')
A('شاخص ترکیبی = میانگین نسبت (حجم متن، تعداد بخش، جدول، ردیف نکات تستی، ردیف دام، تعداد کد، گره نقشه ذهنی) به میانه همان درس‌نامه (سقف ۱٫۵). مرز ۱۵٪: ' + o['method']['thin'].split('cutoff ')[-1] + '.')
A('')
A('| درس | عنوان | شاخص | نویسه | بخش | جدول | نکات تستی | دام | کد | نقشه |')
A('|---|---|---|---|---|---|---|---|---|---|')
for r in sorted([r for r in L.values() if r['thin_bottom15']], key=lambda r: r['thin_score']):
    m = r['metrics']
    A(f"| `{r['id']}` | {r['title'][:55]} | {r['thin_score']} | {m['chars']} | {m['sections']} | {m['tables']} | {m['tip_rows']} | {m['trap_items']} | {m['codes']} | {m['mm_nodes']} |")
A('')
A('میانه‌های هر درس‌نامه (نویسه / نکات تستی / کد) در `content_audit.json → subject_medians` است. کم‌حجم‌ترین درس‌نامه‌ها از نظر میانه: t_religion (۱۱٫۶k)، g_iq (۱۲٫۵k)، g_math (۱۲٫۸k)؛ پرحجم‌ترین: c_theory (۳۱٫۸k).')
A('')
# 3 hedges
A('## ۳. تردیدها، جای‌نگهدارها و متن ناقص')
A('')
A('### ۳-۱. همه برچسب‌های تردید (high/med) به تفکیک درس')
A('')
A('| درس | نوع | سطر | شاهد |')
A('|---|---|---|---|')
for lid in hedge_les:
    for d in L[lid]['defects']:
        if d['type'] in hedge_types:
            A(f"| `{lid}` | {d['type']} | {d.get('line','')} | {d['evidence'][:140].replace('|','¦')} |")
A('')
A('### ۳-۲. خانه‌های خالی جدول (بیشترین)')
A('')
ec = collections.Counter(lid for lid, r in L.items() for d in r['defects'] if d['type'] == 'table_empty_cell')
A(', '.join(f'`{k}` ×{v}' for k, v in ec.most_common(25)))
A('')
A('نمونه‌ها: `g_eng_9` ستون سوم ۳۵ ردیف واژه‌نامه خالی است؛ `g_maaref_29/30/31` ردیف‌هایی با ستون دوم/اول خالی (مثلاً «| سنگ (گچ، آهک، سنگ سیاه) | |»)؛ `c_theory_11` ستون اول خالی (۸ ردیف)؛ `s_teach_6` ستون عنوان خالی.')
A('')
A('### ۳-۳. متن بریده با «…» و خانه ناتمام')
A('')
ec = collections.Counter(lid for lid, r in L.items() for d in r['defects'] if d['type'] in ('ellipsis_suspicious', 'truncated_cell'))
A(', '.join(f'`{k}` ×{v}' for k, v in ec.most_common(25)))
A('')
A('### ۳-۴. سایر')
A('')
A(f'- انگلیسی ترجمه‌نشده: فقط `c_theory_11` («Case Illustration: An Integrative Approach in Working With Stan»). در ICDL/روان‌شناسی اصطلاح‌های انگلیسی داخل پرانتز عمداً حفظ شده‌اند.')
A('- موجیبیک، گلیف ارائه‌ای عربی، آرتیفکت «ال/لا» pdftotext، markdown شکسته (`**` یا `==` نیمه‌کاره، تیتر بدون فاصله)، نشت `\\n`/HTML: **صفر**.')
dd = collections.Counter(lid for lid, r in L.items() for d in r['defects'] if d['type'] == 'duplicate_paragraph')
A('- سطرهای تکراری درون‌درسی (بیشترین): ' + ', '.join(f'`{k}` ×{v}' for k, v in dd.most_common(12)))
A('- خانه‌های بلندتر از ۱۶۰ نویسه (بیشترین): ' + ', '.join(f'`{k}` ×{v}' for k, v in collections.Counter(lid for lid, r in L.items() for d in r['defects'] if d['type'] == 'table_cell_too_long').most_common(12)))
A('')
# 4 structural
A('## ۴. ساختار (کدینگ، نقشه ذهنی، بخش‌های قالب)')
A('')
A('- کدینگ: همه ۴۱۱ درس ≥۳ کد دارند؛ هیچ فیلد خالی (title/code/explain/kind/keys)، هیچ cue خارج از متن کد، هیچ سرواژه خالی. ✔')
A('- نقشه ذهنی: همه دارند؛ شاخه‌ها ۳–۷؛ برچسب تکراری صفر. برگ‌هایی که در متن نیامده‌اند:')
for lid, r in sorted(L.items()):
    for d in r['defects']:
        if d['type'] == 'mindmap_leaf_not_in_body': A(f"  - `{lid}`: {d['evidence']}")
for t, lab in [('missing_traps_section', 'بدون بخش «دام‌های آزمون»'), ('missing_from_zero_section', 'بدون «از صفر» و «۱۰ دقیقه»')]:
    ls = sorted(lid for lid, r in L.items() if any(d['type'] == t for d in r['defects']))
    bys = collections.Counter(L[l]['subject'] for l in ls)
    A(f'- {lab}: {len(ls)} درس — به تفکیک: ' + '، '.join(f'{k} {v}' for k, v in bys.most_common()))
A('')
# 5 contradictions
A('## ۵. تعارض بین درس‌ها')
A('')
A('روش: (الف) ۵۰ الگوی واقعیت کلیدی (تاریخ‌ها، تعداد مواد/اصول/مراحل، نام‌ها) با regex در همه درس‌ها، (ب) مقایسه خودکار ردیف‌های دوستونی هم‌عنوان در درس‌های مختلف با اعداد ناسازگار (`reports/audit_tools/rowconf2.txt`، ۹۶ مورد نامزد)، (ج) بازخوانی دستی سطرها. واقعیت‌های سازگار در همه درس‌ها (نمونه): سند تحول ۱۳۹۰/۸ فصل/افق ۱۴۰۴/۲۳ هدف عملیاتی/۱۳۱ راهکار/۱۵ راهبرد/۸ هدف کلان؛ سیاست‌های کلی ۵/۲/۱۳۹۲ و ۱۳ بند؛ آیین‌نامه مدارس ۱۰/۵/۱۴۰۰، ۱۶۰ ماده؛ قانون اهداف ۲۵ بهمن ۱۳۶۶ (۱۳ ماده، ۹ تبصره)؛ شوراها ۲۶ دی ۱۳۷۲ (۲۲/۲۱)؛ خدمات کشوری ۸/۷/۱۳۸۶، ۱۲۸ ماده؛ تخلفات ۳۸ تخلف/۱۱ تنبیه؛ حمایت از اطفال ۱۳۹۹، ۵۱ ماده؛ نماد ۱۴۰۳/۱/۲۶، ۳۱ ماده؛ گام دوم ۲۲ بهمن ۱۳۹۷؛ ۵۹۸ (صدور ۲۹ تیر ۶۶، پذیرش ۲۷ تیر ۶۷، آتش‌بس ۲۹ مرداد ۶۷)؛ خرمشهر ۳ خرداد ۱۳۶۱؛ بسیج ۵ آذر ۱۳۵۸؛ اریکسون ۸، کلبرگ ۳ سطح/۶ مرحله، سیمپسون ۷، هرو ۶، گاردنر ۸ (ابتدا ۷)، شفیع‌آبادی ۴۴ فن، کری ۱۶ فصل، DSM-5 ۲۰۱۳/TR ۲۰۲۲.')
A('')
A('| واقعیت | شدت | ادعاها | توضیح |')
A('|---|---|---|---|')
for c in o['contradictions']:
    cl = '<br>'.join(f"`{x['lesson']}` {x['line']}: {x['text']}" for x in c['claims'])
    A(f"| {c['fact']} | {c['severity']} | {cl} | {c['note']} |")
A('')
# totals
A('## ۶. جمع به تفکیک نوع')
A('')
A('| نوع | شدت | تعداد | درس‌های درگیر | معنی |')
A('|---|---|---|---|---|')
for t, v in tt.items():
    nl = sum(1 for r in L.values() if any(d['type'] == t for d in r['defects']))
    A(f"| {t} | {o['severity_by_type'].get(t,'')} | {v} | {nl} | {DESC.get(t,'')} |")
A('')
A('## ۷. جمع به تفکیک درس‌نامه')
A('')
KEY = ['hedge_unverified', 'hedge_unverified_text', 'hedge_key_unsourced', 'source_not_available', 'table_empty_cell', 'ellipsis_suspicious', 'truncated_cell', 'duplicate_paragraph', 'missing_traps_section', 'missing_from_zero_section', 'thin_lesson_bottom15', 'contradiction']
A('| درس‌نامه | درس | کل | ' + ' | '.join(KEY) + ' |')
A('|---|---|---|' + '---|' * len(KEY))
for s, c in o['totals_by_subject'].items():
    A(f"| {s} | {cnt[s]} | {sum(c.values())} | " + ' | '.join(str(c.get(k, 0)) for k in KEY) + ' |')
A('')
A('## ۸. سی درس بدتر')
A('')
A('امتیاز = جمع وزن شدت (high ۳، med ۲، low ۱) هر نوع نقص، با سقف ۱۲ برای هر نوع و سقف ۱–۲ برای انواع کم‌سیگنال (خانه «—»، خانه بلند، نبود بخش قالب).')
A('')
A('| # | درس | عنوان | امتیاز | نقص‌ها | مهم‌ترین نقص‌ها |')
A('|---|---|---|---|---|---|')
for i, w in enumerate(o['worst30'], 1):
    r = L[w['id']]
    c = collections.Counter(d['type'] for d in r['defects'] if d['type'] not in ('table_dash_cell', 'table_cell_too_long', 'missing_from_zero_section', 'missing_10min_section'))
    A(f"| {i} | `{w['id']}` | {w['title'][:60]} | {w['score']} | {w['n_defects']} | {', '.join(f'{k}×{v}' for k, v in c.most_common(4))} |")
A('')
A('## ۹. محدودیت‌ها')
A('')
A('- چک‌لیست پوشش بر پایه کلیدواژه است: «covered» یعنی موضوع آمده، نه اینکه عمیق و کامل آمده. فهرست فصل‌های کتاب‌های تجاری (سیف، شعبانی، برک، هالاهان، کرمی) از دانش عمومی است، نه از نسخه کتاب؛ قبل از نوشتن درس جدید با فهرست چاپ کاربر تطبیق شود.')
A('- تعارض‌ها نمونه‌گیری‌اند (طبق دستور)، نه پیمایش کامل همه واقعیت‌ها.')
A('- صحت واقعیت‌ها در برابر منبع اولیه بررسی نشد (جز جایی که دو درس با هم نمی‌خواندند).')
A('- هر نقص در JSON سطر (`line`) و شاهد (`evidence`) دارد؛ سطرها بر پایه شماره سطر `body` هستند.')
open(f'{ROOT}/reports/content_audit.md', 'w').write('\n'.join(md) + '\n')
print(len(md))
