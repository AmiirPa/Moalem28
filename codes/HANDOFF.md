# پرامپت کامل ادامه‌ی کار — اپ «معلم ۲۸» (Moalem28)

این فایل را کامل به هر هوش مصنوعی یا برنامه‌نویسی بدهید تا کار را از همین نقطه ادامه دهد.

---

## ۱. پروژه چیست
اپ اندروید (Kotlin + Jetpack Compose) برای آمادگی آزمون استخدامی آموزش‌وپرورش (مسیر معلمی ۱۴۰۶).
- ۴۱۱ درس در گروه‌های عمومی (g_*)، تخصصی (s_*، c_*، d_*)، پایه (p_*) و تربیتی (t_*).
- هر درس: متن جامع (Markdown)، جدول «### نکات تستی کامل»، «### جمع‌بندی در یک نگاه»، نقشه‌ی ذهنی (mindmap) و «کدینگ» (رمزهای حفظی).
- سؤالات سال‌های گذشته با تصویر (`assets/past_img`، حدود ۲۱۰ فایل) و فهرست ۸۲ کتاب منبع با مشخصات کتاب‌شناختی.

## ۲. ساختار سورس (داخل zip)
- `Moalem28/` پروژه‌ی کامل Gradle اپ.
  - `app/src/main/assets/notes.json` متن همه‌ی درس‌ها (خروجی merge).
  - `app/src/main/assets/content.json` کتاب‌ها، سؤالات و ساختار. **هرگز `tools/build_content.py` را اجرا نکنید؛ content.json را بازنویسی می‌کند.**
  - `app/build.gradle.kts` نسخه (الان versionCode 18، versionName "2.3.4").
  - `tools/build_apk.sh` ساخت APK دیباگ؛ `tools/setup_toolchain.sh` نصب JDK/SDK/Gradle در `/tmp/tc`؛ `tools/zip_source.sh <ver>` ساخت zip سورس.
- `codes/` خط تولید محتوا:
  - `codes/L/<id>.json` یک فایل برای هر درس (body، codes، mindmap). منبع اصلی محتوا همین‌جاست.
  - `codes/merge.py` همه‌ی `L/*.json` را در `notes.json` ادغام می‌کند (باید `full now 411 / 411` چاپ کند).
  - `codes/BRIEF4.md` دستورالعمل دقیق غنی‌سازی هر درس (همین را برای هر درس دنبال کنید).
  - `codes/enrich_queue.json` صف درس‌های باقی‌مانده؛ `python3 codes/epop.py N` تعداد N بسته را چاپ و از صف حذف می‌کند.
  - `codes/val.py` اعتبارسنج؛ `codes/RESUME.md` گزارش کامل پیشرفت و همه‌ی اصلاحات با منبع.

## ۳. ساخت
```
bash Moalem28/tools/setup_toolchain.sh   # اگر /tmp/tc وجود ندارد (محیط aarch64)
python3 codes/merge.py
bash Moalem28/tools/build_apk.sh         # خروجی: app/build/outputs/apk/release/app-release.apk (نسخه‌ی release با R8؛ نسخه‌ی debug برای کاربر کند است)
bash Moalem28/tools/zip_source.sh <ver>
```
در محیط معمولی x86 با Android Studio کافی است پروژه‌ی `Moalem28` را باز کنید و `assembleRelease` بزنید (پارامتر aapt2Override لازم نیست).
- امضا: هر دو نوع build با کلید ثابت `Moalem28/app/moalem28-signing.keystore` (رمزها: android / androiddebugkey) امضا می‌شوند؛ این فایل را حذف یا عوض نکنید، وگرنه نسخه‌ی بعدی روی نسخه‌ی نصب‌شده به‌روز نمی‌شود.
- کارایی: انیمیشن بی‌پایان در سربرگ‌ها ممنوع؛ پارس متن درس و شمارش سؤال‌ها روی Dispatchers.Default؛ JSONهای بزرگ با decodeFromStream.

## ۴. قواعد ثابت
- فارسی بنویس؛ هیچ واقعیتی را از خودت نساز؛ هر چیزی که با منبع معتبر تأیید نشد با «(با منبع چک شود)» علامت بخورد.
- قبل از ویرایش هر درس، نسخه‌ی پشتیبان در `reports/orig/enrich_<id>.json` (اگر وجود ندارد).
- منابع اولویت‌دار: متن رسمی کتاب درسی/کتاب منبع، سایت‌های رسمی (khamenei.ir، rc.majlis.ir، fa.wikisource قانون اساسی، ganjoor.net برای شعر، tanzil.net برای قرآن، support.microsoft.com برای ICDL)، سپس ویکی‌پدیا. خلاصه‌های آزمون (iranarze، kdarsi) فقط با برچسب «به نقل از خلاصه‌های آزمون».
- کدینگ‌ها: جمله یا تصویر معنادار، نه سرواژه‌ی حرفی؛ هر کلید (cue) عیناً در متن کد بیاید. بیش از ۶ کد مجاز است.
- جدول‌ها: خط خالی قبل و بعد، حداقل دو ستون، تعداد خانه‌ی برابر، بدون «|» داخل خانه، خانه‌ها زیر ~۱۲۰ نویسه.

## ۵. وضعیت فعلی (۲۲ آذر ۱۴۰۵ / 2026-12-13)
- هر ۴۱۱ درس متن کامل و کدینگ دارند (کدهای اصلی همه‌ی درس‌ها بازگردانده شد).
- ۱۱۶ درس به‌طور کامل از منابع اولیه غنی شده‌اند؛ بسته‌ی ۳۲ درسیِ بعدی در لحظه‌ی ساخت این نسخه در حال اجرا بود و ممکن است بخشی از آن نیمه‌کاره باشد (فهرست در RESUME.md؛ هر درسی که آنجا «DONE» نخورده را دوباره طبق BRIEF4 انجام دهید).
- غنی‌شده: c_principles_*، c_psychometric_*، c_psychopath_*، c_theory_*، d_defa_*، g_eng_*، g_fa_*، g_ict_*، g_info_*، g_iq_1، g_iq_10 و بسته‌ی جاری (g_iq_2–9، g_law_1–17، g_maaref_1، 10–15).

## ۶. کارهای باقی‌مانده (به ترتیب)
1. **غنی‌سازی درس‌های صف** (`codes/enrich_queue.json`): g_maaref (بقیه)، g_math، p_farsi، p_math، p_quran، p_science، p_social، s_asnad، s_dev، s_edpsy، s_measure، s_teach، s_tech، t_care، t_goals، t_religion، t_role. برای هر درس دقیقاً طبق `codes/BRIEF4.md`.
2. **اعتبارسنجی**: `python3 codes/val.py` روی همه؛ رفع برچسب‌های تکراری mindmap (g_ict_6، d_defa_1_1، s_measure_3، 10، 12)، شاخه‌های خارج از بازه‌ی ۳–۷ (c_principles_10)، و کلیدهایی که عیناً در متن کد نیستند.
3. **تعارض کلید آزمون** (برای هرکدام تصمیم + منبع ثبت شود؛ اول کلید رسمی سنجش، وگرنه معتبرترین کلید): p_quran_2، p_quran_11، p_science_9، p_science_11، t_care_14، p_social_8 سؤال ۲۴۵.
4. **علامت‌های «(با منبع چک شود)»**: حدود ۱۸۰ مورد در کل درس‌ها؛ هرکدام را با منبع اولیه تأیید یا اصلاح کنید.
5. **کتاب‌ها** (`content.json` از طریق `codes/merge_books.py`، پشتیبان در `reports/orig/`): rg_science و rg_farsi تأیید نشده؛ mabani، qanoon، siasat، aeen نیمه‌به‌روز؛ dh_python نامطمئن؛ پنج مدخل بدون کتاب: dh_jameeh_mabani، dh_jameeh_mafahim، dh_honar_tamadon، dh_moadelat، dh_balaghi.
6. **موارد جزئی**: سن دونالدسون در c_psychopath_12؛ خانه‌های بلندتر از ۱۲۰ نویسه.
7. **تست روی گوشی واقعی** (نسخه‌های ۲.۳ به بعد روی دستگاه تست نشده‌اند).
8. **انتشار نهایی**: merge → نسخه 2.4 → build → zip سورس.

## ۷. سؤال باز از کاربر
آیا متن کامل اسناد رسمی (سند تحول بنیادین، قانون اساسی، آیین‌نامه‌ها) به اپ اضافه شود؟ تا تأیید کاربر اضافه نشود.
