# Resume plan: full-content pass (Moalem28 v2.x)

Goal (user, Persian): every lesson complete, meaningful mnemonics (کدینگ), meaningful mind maps, tables/boxes not run-on text.

- Brief for workers: /workspace/work/moalem2/codes/BRIEF2.md (+ BRIEF.md)
- Chunks: codes/chunks.json (103 chunks of 4 lesson ids). Pending chunk indexes: codes/queue.json.
- Pop next: `cd /workspace/work/moalem2/codes && python3 pop.py 1` → prints `full-NN <ids>`.
- Dispatch run_subagent handle full-NN, task: "Read /workspace/work/moalem2/codes/BRIEF2.md (and BRIEF.md it references) and follow it exactly. Your lessons: <ids>". Max 8 running at once; refill as each finishes.
- Watch billing_status daily %; stop dispatching at ~90%, then merge+build+deliver what is done.
- Merge: for each lesson with codes/L/<id>.json: replace body (if contains '### جمع‌بندی در یک نگاه'), codes+mindmap (if present) in Moalem28/app/src/main/assets/notes.json. Backup first to reports/orig/.
- Build: bump versionCode/versionName in Moalem28/app/build.gradle.kts, `bash Moalem28/tools/build_apk.sh`, copy APK to reports/Moalem28-v<ver>-debug.apk, check with /tmp/tc/armtools/build-tools/aapt2 dump badging.
- Deliver to user in Persian with display_file of the APK; say how many lessons are done of 411; nothing device-tested; facts marked «(با منبع چک شود)» need checking.

Status: v2.0 delivered with 84/411. On 2026-12-08 17:05 chunks 21-28 dispatched (full-21..28); their files land in L/ even if not merged. Continue from queue.json.
- 17:08: chunks 21-28 done except g_fa_7, g_fa_11, g_math_4, g_math_8, s_asnad_2 (re-queued at front). Not merged yet.
- 2026-12-09 scheduled fire: run_subagent NOT available in that run → no workers dispatched. Merged L/ into notes.json (111/411 lessons with full body; codes+mindmap for 184). Built and delivered v2.1 (versionCode 12) as reports/Moalem28-v2.1-debug.apk. Queue unchanged (76 chunks left, front: 103,104 = g_fa_7, g_fa_11, g_math_4, g_math_8, s_asnad_2). Next: continue dispatching from queue in a chat session where run_subagent exists.
- 2026-12-09 12:29–13:17 chat session: dispatched full-29..104 (all chunks). Queue empty. All 411/411 lessons now have full body + codes + mindmap in L/, merged into notes.json (merge.py). Fixed s_teach_19 adjacent tables. Bumped to v2.2 (code 13). /tmp/tc toolchain was gone → ran tools/setup_toolchain.sh, then build.
- 13:21 v2.2 (code 13) built OK, reports/Moalem28-v2.2-debug.apk, delivered. Content pass COMPLETE 411/411. Remaining: device test; «(با منبع چک شود)» items; a few one-column tables to eyeball.
- 13:50 verify pass: user wants Hark to check «(با منبع چک شود)» items itself (src/, defa_src/ = user's sources, then web). Brief VERIFY.md, chunks verify_chunks.json (113 files, 8 chunks), dispatched verify-0..7. After all report: merge.py, bump to v2.3 (code 14), build, deliver with summary of corrected/remaining.
- 13:52 USER DECISION: delete all کدینگ, add complete «### نکات تستی کامل» table to every lesson. Brief BRIEF3.md, chunks tips_chunks.json (busy-with-verify lessons are at the end), pop with `python3 tpop.py N` → handle tips-NN. Max 8 concurrent incl. verify. After all: merge (codes empty → app hides codes tab), v2.3 build, deliver.
- Every delivery: attach APK AND full source zip (Moalem28/tools/zip_source.sh <ver>).
- 2026-12-09 13:58: daily quota 97% → paused tips dispatch. Done tips-00..24 (except running 17,21,22,23,24). Queue: tips-25..68. Resume after 2026-12-10 10:19 reset via scheduled task.
- tips-23 finished by main agent (ran apply.py). Next queue item: tips-25.
- 2026-12-10 10:25 scheduled fire: daily quota 0% but run_subagent NOT available in scheduled runs again → no tips workers dispatched. L/ status: 150/411 have «### نکات تستی کامل», 261 left; tips_queue.json unchanged (tips-25..68). Continue from a chat session (user just needs to say ادامه بده).
- 2026-12-10 18:46: tips-25..56 dispatched/done. Remaining 71 lessons chunked in codes/tips_rest.json (tips-57..68).
- 2026-12-10 18:59: user msg aacfa614 «محتوای دروس رو به شدت جامع و کامل کن». Enrich pass: BRIEF4.md, queue enrich_queue.json (4/lesson chunk), popper epop.py N. Then v2.4 build+zip.

- 2026-12-10 19:00: v2.3 built (code 14), reports/Moalem28-v2.3-debug.apk + source zip. All paths absolute under /workspace/work/moalem2. Every APK delivery ships with zip_source.sh <ver>.
- 2026-12-10 19:04: user approved fixing v2.3 known issues + key conflicts («حل کن», «تایید میدم», «اضافه کن این رو هم»); folded into BRIEF4 'Also fix these'. Final v2.4 answer must cover msgs aacfa614,1ff54584,4730cfe4,12ad1281.
- 19:06 v2.3.1 code 15: dark-mode fix (LocalContentColor=onBackground in Theme.kt). Next v2.4 = code 16.
- 19:07 user reversed: restore ALL codes (meaningful). Added «Restore codes» to BRIEF4; running enrich-1..8 told; enrich-7 lessons need codes-only restore (codes-7).
- codes-7 done (24 codes, 3 rewritten).
- 19:12 plan: v2.3.2 code16 = ui-colors (handle ui-colors) + books (books-1, books-2 → tips_scratch/books/*.json; patch content.json books only, never regenerate via build_content.py - it clobbers content.json). v2.4 = code 17. Offered user to add full texts of official laws/docs (msg c76f522d), awaiting reply.
- 19:13 daily limit hit. enrich-13 did nothing (backups only) → requeued as enrich-13b at queue front. c_theory_9: tables lack |---| rows, old نکات تستی section to delete. Running at stop: enrich-9..12, ui-colors, books-1, books-2. Resume after 2026-12-11 10:19.
- 19:14 enrich-10, enrich-11 stopped by limit with nothing written → requeued (10b, 11b at front). Their notes: c_theory_* tables lack |---| rows and blank lines; old نکات تستی sections in c_psychopath_9, c_theory_11, c_theory_12; codes to rewrite: c_theory_12 «کارِ بت», c_theory_4 «دفِ باهم», c_theory_2 Dreikurs, c_theory_1 psychosexual, c_theory_10 ethics+Erikson, c_theory_11 Stan. c_theory_2: Adler was Freud's colleague not pupil (Wikipedia). Still running at limit: enrich-9, enrich-12, ui-colors, books-1, books-2 — check their output files on resume; requeue any not done.
- 19:15 LIMIT. Requeued enrich-12b (c_theory_5-8; wiki texts saved in tips_scratch/enrich_c_theory_5/; codes: rewrite Satir c_theory_7, ACT + ع‌ح‌ب c_theory_8).
- ui-colors: audit only, no edits. Full plan in its result (harmonyOf in Colorful.kt, container pairs, FactSheet/MdTableView tables, status-bar scrim + isAppearanceLightStatusBars, Book optional fields). Backups in reports/orig/ui_colors/. Re-dispatch tomorrow with that plan.
- books-1: data for 17 books gathered from excerpts (not written). books-2: booklets saved in /workspace/work/books2/ (b1402, b1403, b1403k); no 1405 booklet exists; possible missing sources: انسان در قرآن, انسان کامل (مطهری), شیوه‌های دعوت به نماز (قرائتی), جدال دو اسلام, تربیت کودک (صفایی حائری), تربیت چه چیز نیست (کریمی). 14 build_content ids absent. Re-dispatch both tomorrow; output files still missing.
- enrich-9 still running at limit; check its files on resume.
- Promise status: user asked if app replaces books → answered no (copyright/coverage); offered adding full official law/document texts, awaiting reply.
- 19:16 enrich-9: c_psychopath_5,6,7 DONE+validated (codes restored). c_psychopath_8 NOT done: run `cd /workspace/work/tips_scratch/enrich_c_psychopath_5 && python3 e8.py` (reads backup, validates). Refinement c_psychopath_7: hypochondriasis → mostly SSD, ~1/3 illness anxiety (DSM-5-TR).
- Tomorrow after 10:19: run e8.py; dispatch enrich-10b,11b,12b,13b + more from queue; re-dispatch ui-colors (with saved plan), books-1, books-2 (resume from findings above); then v2.3.2 (code 16).
- 2026-12-11 10:30 scheduled fire: ran e8.py → c_psychopath_8 DONE (L/c_psychopath_8.json, 7 codes, body 21024 chars). run_subagent NOT available in scheduled runs (3rd time) → enrich queue, ui-colors, books-1/2 not dispatched; queue unchanged (front enrich-12b,10b,11b,13b). No build. Needs chat session («ادامه بده»).
- 2026-12-11 11:30 chat resume («ادامه بده» 25fff774). Dispatched: ui-colors-2 (BRIEF_UI.md), books-1b, books-2b (BRIEF5 + BRIEF_BOOKS_RESUME), enrich-12b,10b,11b,13b,14. Next from queue: enrich-15+.
- 11:37 books-2b DONE: tips_scratch/books/books-2.json (27 books full fields + 28 missing w/ 'for'). 11 missing unverified; dh_jameeh×2, dh_honar_tamadon, dh_moadelat, dh_balaghi = no specific book; dh_python uncertain. Check همرزمان/خدمات/توسعه و مبانی تمدن غرب in content for 1403k general.
- 11:45 books-1b done. merge_books.py applied: 54 updated, 28 added (82 total) in content.json; backup reports/orig/content_pre_v2.3.2.json. NEVER run build_content.py now. Waiting ui-colors-2 → build v2.3.2 code 16.
- 11:41 enrich-13b DONE: c_theory_9, d_defa_1_1..3 (codes restored). Fixes: d_defa_1_3 names (سلیمانی, علی صیاد شیرازی, دانشمندان هسته‌ای و دفاعی).
- 11:42 enrich-12b DONE c_theory_5-8. Notes: time-out positive vs negative punishment (Corey 9e wording), desensitization order, MBSR 8–10 wk, SAMIC+involved.
- 11:43 enrich-11b DONE c_theory_2,3,4,12. Fixes: Adler colleague not pupil (left 1911); Rogers periods (P3 late1950s–70s, P4 1980s–90s); four factors Lambert 1992; Adler clinics 32 (Corey) vs 28 (Wiki).
- 11:44 enrich-10b DONE c_psychopath_9, c_theory_1,10,11. Fixes: repression basis of MANY defenses (Corey T4.1); confidentiality ethical+legal. All c_* done now? check.
- 11:44 enrich-14 DONE d_defa_1_4,1_x1,2_1,2_2. Fixes: passive defence principle مکان‌یابی (not اعلام خطر); General Staff هدایت; 4 weapon classes; Art.143 wording; Nye 1990 Bound to Lead; Fahmideh 12 vs 13 (answer 13).
- 11:50 v2.3.2 code16 built (colours+82 books). APK+zip in reports/. Next v2.4 = code 17.
- 11:49 enrich-15 DONE d_defa_2_3,2_4,2_x1,3_1. Fixes: Art.110 بند۴/۵; red siren wording; Basij ۵ آذر ۱۳۵۸; 598 accept ۲۷ تیر / ceasefire ۲۹ مرداد ۱۳۶۷; «دا» author سیده اعظم حسینی (narrator زهرا).
- 11:50 enrich-16 DONE d_defa_3_2..3_5. Fixes: انسان ۲۵۰ ساله ۳۶۰ ص (1396); والفجر مقدماتی code یاالله×3, فکه و چزابه; soud40 two editions noted. Secondary sources iranarze/kdarsi labelled.
- 11:50 enrich-19 DONE g_eng_2..5 (1 check-mark in g_eng_3).
- 11:51 enrich-17 DONE d_defa_3_x1, 4_1..4_3. Fix: هورالهویزه=هورالعظیم both Kheybar & Badr. 2 marks d_defa_4_1.
- 11:52 enrich-20 DONE g_eng_6..9. g_eng_9 1404 estesnayi key 1,2,2,2,3 (iranarze) noted; marks g_eng_9 ×5, g_eng_8 ×1.
- 11:52 enrich-18 DONE d_defa_4_4,4_5,4_x1,g_eng_1. Fixes: Baqir 19y = imamate 95-114; مقاومت/نماز/تقیه is Amir al-Mu'minin; Shu'ayb man; Jawad Ma'mun+Mu'tasim; Reza 6 tactics.
- 11:55 DAILY LIMIT HIT. Done this window: enrich-16,17,18,19,20,21 (full); enrich-24 only g_ict_2; enrich-25 only g_ict_6. enrich-22 (g_fa_3..6) still running at limit.
  Unfinished requeued at FRONT of enrich_queue.json as enrich-r1..r6 (g_ict_3,4,5,7,8, g_info_1..7,10..15, g_fa_7,8,9, g_ict_1). Backups already exist; workers should reuse scratch research:
  - g_fa_7 corrections ready: «صبر و ظفر» not Saadi (ganjoor hafez sh232 note, حکیم تبیان); پسر نوح variant vs «همسر لوط» (Foroughi); «از کوزه…» شیخ بهایی robaee sh19; verse table in tips_scratch/enrich_g_fa_7/.
  - g_info_4: largest Iranian share = فلسفه not فقه (Motahari, khadamatemotegabel.pdf); علم بیان founder مرزبانی. Texts in tips_scratch/enrich_g_info_4/ and enrich_g_info_14/ (Avini av_n.txt, mot_n.txt), enrich_g_info_10/ (sol.txt, imam_body.txt, mot.pdf).
  - g_info_6/12: will read 14 Khordad 1368 9:10 (khamenei.ir 39719) vs 15 Khordad (Sahifeh); 36 pp. khamenei.ir needs web_fetch (curl blocked).
  - g_info_14: 29% pop / 80% fuel and 192/193 confirmed -> remove (تأیید نشده). g_info_15 بنیان/بنیاد.
  - codes to rewrite: g_info_15 «واک», g_info_2 «جامِ حسن / رودِ فرد», g_info_6 «انقلابِ پاک», g_ict_7 «جواد پرسید...», g_ict_3 F12/دوازده ماه.
  - g_ict research in tips_scratch/enrich_g_ict_2/ (word.txt, lim.txt, prec.txt, xks.txt, fn/) and enrich_g_ict_6/lib.py.
  - Corrections to report in v2.4 from this window: انسان ۲۵۰ ساله 360pp; والفجر مقدماتی; هورالهویزه both Kheybar/Badr; Baqir 19y imamate; مقاومت/نماز/تقیه = Amir al-Mu'minin; Jawad Ma'mun; Reza 6 tactics; g_fa_1 ء/ع example; Mas'ud Sa'd 515; g_eng_9 1404 key.
  Next: on resume, dispatch from queue (max 8), keep going per user rule; then merge/build v2.4.
- 11:56 enrich-22: g_fa_3, g_fa_4 DONE. g_fa_5 draft body at tips_scratch/enrich_g_fa_3/b5.md (build via asm.py like r4.py); g_fa_6 not started (sources *.c.txt there). Requeued as enrich-r0 at front. Fixes: وابسته‌های وابسته 5 types (+صفت مضاف‌الیه), شاخص; تشبیه گسترده = 3-4 ارکان ≠ مفصل; سجع also in شعر; تضمین = آیه/حدیث/مصراع/بیت; Bahar period dates.
- 2026-12-12 10:30 scheduled fire (no run_subagent): g_fa_5 DONE via tips_scratch/enrich_g_fa_3/r5.py (b5.md + asm.build, codes restored from reports/orig/tips_g_fa_5.json, 6 codes, sajʿ explain updated "also in شعر"); body 7665→15385, val.py OK. Backup reports/orig/pre_r5_g_fa_5.json; queue backup reports/orig/enrich_queue_pre_r5.json. Queue: enrich-r0 now only g_fa_6; 82 chunks / 322 lessons left → 89/411 enriched.
  val.py over all L/ (old strict validator, codes 3–6, cue-in-code): enriched 89 → 16 OK; 72 fail only codes>6 (restored codes exceed old cap; acceptable per BRIEF4), of which 41 also have a key cue not literally in code text; g_ict_6 and d_defa_1_1 also duplicate mindmap labels; c_principles_10 mindmap branches out of 3–7. Pending 322 all fail codes=0 (expected until enriched); s_measure_3,10,12 also dup mindmap labels. Worth a cue/dup-mindmap fix pass before v2.4. No build, no merge.
  Next: chat session «ادامه بده» → dispatch from enrich_queue.json (max 8).
- 2026-12-13 02:00 chat resume. Mechanically restored codes for 322 unenriched L files from reports/orig/tips_* (backups prerestore_*). Pool 75% used; stop ~90%. Interim build v2.3.3 code17 + source zip to deliver first (user demand: full source before monthly limit). Final v2.4 = code 18.
- 02:05 toolchain re-setup (setup_toolchain.sh) OK. Built v2.3.3 code17 (all 411 bodies, codes non-empty, past_img 210). reports/Moalem28-v2.3.3-{debug.apk,source.zip}. Not yet delivered (answer held until r0..r6,29 finish). After they land: re-merge, rebuild, re-zip, deliver; then continue queue.
- 02:06 enrich-r0 g_fa_6 DONE (9.3k→30.4k, 9 codes, Bahar dates fixed, بازگشت cause = سستی/انحطاط اواخر هندی per علوم و فنون ۳).
- 02:07 pool 80% (was 75% at 02:00). NOT dispatching more; enrich-30 pushed back. After the 7 running finish: final merge/build v2.4 code18 + source zip, deliver, stop. Remaining queue continues next month or if user asks.
- 02:09 enrich-r3 DONE: g_fa_9, g_ict_1 (کمگت rewritten), g_info_10, g_info_11 («طبق کلید» removed; «دین و فرهنگ موازی‌اند» still marked).
- 02:10 enrich-29 DONE: g_info_8, g_info_9 (Gini 1365–1393 8.6%; obstacles 3 groups; ستون دوگانه = Middle East; gas key ششم→سوم; graduates 10× not 5×), g_iq_1, g_iq_10 (ABCD reasoning fixed).
- 02:11 enrich-r2 DONE: g_ict_8, g_info_1, g_fa_7 (3 verse attributions + اعضای یکدیگرند), g_fa_8 (مجاز/استعاره wording; rhyme rules per علوم و فنون ۱ درس ۱۱).
- 02:12 enrich-r1 DONE: g_ict_3 (F12 code rewritten), g_ict_4, g_ict_5, g_ict_7 (جواد code rewritten). 4 new «(با منبع چک شود)» marks in g_ict_4/5.
- 02:13 enrich-r6 DONE: g_info_6 (انقلاب پاک rewritten; ملیت row fixed per will), g_info_7 (facts verified; recent events: Khamenei killed 9 Esfand 1404 = 28 Feb 2026, Mojtaba 17 Esfand 1404 = 8 Mar 2026 — I verified via Reuters/BBC/khamenei.ir; UAE left OPEC 1 May 2026 per worker).
- 02:13 enrich-r5 DONE: g_info_2 (code rewritten; 'compensation' reason replaced), g_info_3 (code rewritten; کتابسوزی 47pp 8th printing 1357), g_info_4 (فلسفه not فقه), g_info_5 (table fixed).
- 02:17 enrich-r4 DONE: g_info_12..15 (واک rewritten; marks removed in g_info_14).
- 02:20 DELIVERED v2.3.3 (code17) APK + source zip (app + codes pipeline). 116/411 enriched, all 411 codes restored. Pool 86% → STOPPED dispatching. Queue 74 chunks (~295 lessons) remains; resume after pool reset 2027-01-08 14:24 or if user asks. zip_source.sh now also zips codes/.
- 02:21 user: continue until monthly limit, deliver full source. Dispatching batch of 8; deliver build+zip after batch, then reassess (~6% pool per batch).
- 02:24 splash fix: default app_name → «معلم ۲۸» (values/strings.xml), Splash text hardcoded «معلم ۲۸» (AppRoot.kt). Backups reports/orig/splashfix/. Ships in next build (v2.3.4 code 18).
- 02:27 DELIVERED v2.3.4 (code18) APK + source zip (incl codes/ + HANDOFF.md) + HANDOFF.md. Batch enrich-30..37 still running for 20bd0b5e. Next: after batch → merge, build v2.3.5 code19, zip, deliver; check pool.
- 02:27 enrich-30 DONE: g_iq_2..5 (EJOT code+mindmap label rewritten).
- 02:30 DONE: enrich-31 g_iq_6..9 (2 food-acronym codes rewritten in g_iq_8); enrich-33 g_law_13..16; enrich-35 g_law_5..8 (لاگ/مپل rewritten; g_law_7 single-col table fixed); enrich-36 g_law_9 (Art.87 amendment dates: Majlis 24 Aban 1405, GC 4 Azar, announced 9 Azar, sent to President 14 Azar — mehrnews 7033076), g_maaref_1 (تاا/دمر rewritten), g_maaref_10, g_maaref_11; enrich-37 g_maaref_12..15 (عقب, نفس آش rewritten; Sahifeh ج۲۱ ص۷۴–۱۰۰; رساله 7 vs 10 conditions noted).
- Delivered PROMPT_FULL.txt (codes/PROMPT_FULL.txt). Size Q answered (2.3.3 had ~5MB dead space from incremental packaging).
- 02:32 DONE: enrich-32 g_law_1,10,11,12 (g_law_12: 50-day = Art.131 only; 4th 3/4 quorum Art.111; g_law_11 Art.89 six-month report covers whole article; 3 acronym codes rewritten)
- 02:33 DONE: enrich-34 g_law_17, g_law_2,3,4 (Art.43 آزادگی→آزادی)

## 2026-12-13 03:06 wave results (enrich-38..45)
DONE+val2 OK: p_quran_12, g_maaref_7, p_math_5, p_math_6, g_maaref_30,31,32,33,34,4, g_maaref_16,17,18,19,2, p_farsi_2,3,4,5, p_quran_8,9, p_science_1, g_maaref_3, g_maaref_23  (24 lessons)
PENDING scripts ready: p_quran_13 (tips_scratch/enrich_p_quran_12/q13.py), g_maaref_8 (tips_scratch/enrich_g_maaref_7/m8.py; check conditional mindmap line; fix haram-break kaffara Imam=jam' ehtiyat / Khamenei=one), g_maaref_24 drafts a24_*.py
NOT DONE: g_maaref_5,6,20,21,22,24..29,8,9; g_math_1..10; p_farsi_6,7,8,12,1,9,10,11; p_math_7..12,1..4; p_quran_1,10,11,2..7; p_science_2,3,4,10,11 (+ rest of queue)
KEY DECISIONS: p_quran_2 = option4 «پس از آموزش روخوانی» (unofficial keys agree; Q number 162 not 161). p_quran_11 = option2 «تصاویر» (body wrongly says فعالیت‌ها; fix body+code explain). p_science_11 open.
FIX: p_farsi_3/4/5 lost old tip rows -> diff vs reports/orig/enrich_*.json and re-add; p_farsi_4 has 2 check marks, p_farsi_3 1; p_farsi_7 acronym code «صَسَلَد».
PERF BUILD: app-debug.apk built OK (EXIT 0, past_img 210) with perf changes; not yet delivered. Next: merge, val2 all, bump code20/2.4, build, zip_source 2.4, deliver.

## 2026-12-14 04:30 — «مشاوره» screen + «نحوه خواندن» for all 82 books (not built; for v2.4)
- content.json new key "advice" (13 sections, 74 blocks): built by codes/advice_build.py → codes/advice.json → applied by codes/add_advice.py (backs up to reports/orig/content_pre_advice_*.json). Edit advice_build.py and re-run both to change it. Validate tables: python3 codes/val_md.py.
- Book field "how_to_study" (82/82, 32–43 lines each): built by codes/how_to_study_build.py → /workspace/work/tips_scratch/books/how_to_study.json → applied ONLY via `python3 codes/merge_books.py how_to_study` (new field-only mode; full mode now also keeps the field).
- Kotlin: Models.kt (AdviceSection/AdviceBlock, Content.advice, Book.howToStudy), new ui/screens/AdviceScreen.kt (lazy: header item + one item per block, closed sections compose nothing), routes "advice" and "books/{id}" (BooksScreen focusId: shows one book + «نمایش همه منابع»), MoreScreen + Home card «مشاوره», BooksScreen card Collapsible «نحوه خواندن این کتاب», subject screen book card → books/<id>. Backups: reports/orig/advice_kt/.
- :app:compileReleaseKotlin EXIT 0. Version NOT bumped.

## 2026-12-16 05:40 — verify pass 2 + uifix2 → v2.4.2 (code 22)
- ver-a..g cleared all 249 «با منبع چک شود» marks (96 lessons; backups reports/orig/verify2_*.json); val2 411 OK. Inconsistencies fixed: conservation order (s_dev_1/15), councils law Art.1 = 3 goals (s_asnad_10), arkan-e tarbiat (two different source passages; both kept, explained), abrogated verses (Ma'refat 8 cases ≈ 20+ verses; Suyuti 21→20; Khoei 1), recitation conditions pointer in t_religion_4.
- Open human check: p_quran_10 syllable count 7/4 vs key.
- uifix2: lazy grids, small-mode mindmap start, compact code cards, DpadTest, dpadExitField; report reports/uifix2_REPORT.md.
- v2.4.2 built+tested+delivered; commit d34dfe5 tag v2.4.2 local; push pending GitHub reconnect.

## 2026-12-16 07:40 — user: content gaps + Hanofer looks terrible
- content-audit → reports/content_audit.{md,json}. Fix agents: fix3-a (c_*,s_*), fix3-b (g_,p_,t_,d_ except g_law_6/7/13), fix3-c (9 contradictions, g_law_6/7/13, new lessons for 11 gaps). Brief codes/BRIEF_FIX3.md.
- hanofer-visual: dedicated ui/hanofer layer (lively solid colours, big crisp text, keypad), A56 identical.
- After all: grep hedges, val2 all, merge.py, bump v2.4.3 code 23, build, screens.sh, zip_source, deliver; push (needs GitHub reconnect; local commit d34dfe5/tag v2.4.2 not pushed).

## 2026-12-16 07:40 — Hanofer dedicated UI layer (not built, no version bump)
- New package ui/hanofer (HTheme/HKit/HRoot/HNotes/HQuiz/HSettings); MainActivity routes to it when small-screen mode is on. Report reports/hanofer_visual/REPORT.md; backups reports/orig/hanofer_visual/. Full screens.sh PASS (run 20261216-073350); normal shots unchanged.

## 2026-12-18 02:56 — v2.4.4 delivered (code 24)
- merge.py: 421/421 lessons (10 new: s_dev_16, s_edpsy_21/22, s_tech_24, c_principles_14/15, g_eng_10, t_care_15, d_defa_3_6, d_defa_2_5). val2 all OK; 0 «تأیید نشده»/«با منبع چک شود».
- advice: new section exam28 (44 cards) via advice_build.py + add_advice.py.
- past.json: 840A (61 Q) + 537E (34 Q) مشاور 1400-1401 via tools/add_past_exams.py; no official key; 1399 not found.
- screens.sh full PASS (20261218-025029), build_apk OK signature OK; reports/Moalem28-v2.4.4.apk + -source.zip + .gitbundle. Local commit bfc9ff7, tag v2.4.4. User pushes to GitHub himself.
- Remaining: 31 g/p/d lessons missing a standard section; 23 c_/s_ traps headings not renamed (25-cap); thin lessons; p_quran_10 human check.

## 2026-12-18 22:55 — v2.4.6 in progress (daily limit hit)
User asks (f27e9afd, 3ab6e3c6, 004a6842, e911e008): codes/mindmaps ordered by lesson section & correct place; codes must be meaningful best sentences (recode ALL); more content; more graphics; per-lesson key points + cloze + frequent past Qs.
Done: order_cm.py (sec/sec_t) on all 421; enrich-a/b 24 lessons enriched; recode overlays: out_group1(27), out_group2(70), out_group4(18), out_w2(7), out_group5/out_w1/out_w3 in progress; apply via codes/recode/apply.py (not yet applied). Claims in codes/recode/claims (c_psychopath_4 released; draft /workspace/work/w2/c7.json).
Running at limit: ui-order, ui-graphics, recode-5, recode-w1, recode-w3, extras-data.
Next: more recode workers until all 421 claimed (SPEC codes/recode/SPEC.md); extras-ui after ui agents; apply.py; merge.py; screens; bump 2.4.6 code 26; build; zip; commit+push (APK in release/); release. Flag p_science_10 level-4 possible error.
- recode-5 done: group5 46/68 (s_teach_3 mm labels to fix: «مفهوم طرح درس»→«طرح درس چیست؟», «۴۵ دقیقه، پنج بخش»→«۴۵ دقیقه»); s_teach_4 claim released; not started: s_teach_7,9, s_tech_1,10-15,17-21.
- ui-graphics done (SubjectStyle.kt, SubjectVisuals.kt, StudyStats.kt; callouts/tables/home). Last edits in NotesScreens.kt LessonNotes + SubjectVisuals contrast NOT compiled; full tools/screens.sh not yet passed (OOM with parallel gradle). Run full screens when no other gradle running. Monthly limit hit 22:53 — resume from here.
- recode-w3: 6 done (p_science_4,s_tech_2,s_teach_6,s_tech_16,t_goals_6,t_religion_2); TODO t_religion_2 mm overlay (move «آخرین آیه…» and «وحی بر قلب…» to own branches); check sec after apply for t_religion_2 code1, s_tech_16 AECT codes.
- ui-order done: grouped/numbered codes (sec), numbered mindmap + outline, HNotes; CodesMindTest passes (not in screens.sh filter — add). Models.kt has sec/sec_t once. Notes.json needs merge.py to carry sec. Still running at limit: recode-w1, extras-data. Next session: finish recode (claims), extras-ui, apply.py, merge, full screens.sh alone, v2.4.6 build+push.
- recode-w1: 11 done (g_law_4-9, g_maaref_1,10-12) in out_w1/mm_w1; g_maaref_13 claimed not done (move code «الفبا، هاون، آخر خط» to «پیام ۲۹ تیر ۱۳۶۷»; mm leaf «خطاب به حوزه‌ها» not verbatim). Total recoded ≈ 186 lessons; rest unclaimed. extras-data still running.
- extras-data: codes/extras/<id>.json for 421 lessons (key_points 10 each, cloze ~12, frequent for 157 lessons), build_extras.py. TODO: filter bad g_math_8 cloze (Q____), merge.py block for key_points/cloze/frequent (test on temp), SCHEMA.md, extras-ui screens, rerun build_extras after recode/enrich settle.
- 2026-12-30: past.json — ia_dabiri-mordad-1404 checked vs official Jahad key (sources/past1404): 151/154 matched; q106 option order fixed to booklet (answer=درجه‌بندی), q87 set to official key 3 with math note, q77 deleted note; keyType official; also ia_1716446641_moshaver-1403 keyType official. Ships in v2.4.6.
- 2026-12-30 11:15 resumed: rc-1..6 (out_rcN.json, rem1-6 queues, claims), extras-ui (extras merge + UI + tests). Then: apply.py, re-run build_extras for changed bodies, merge.py, screens, v2.4.6 code 26 build, zip, push+release (GitHub reconnected).
- 11:40 all 421 recoded (out_*.json). Fixed p_science_6/10 level direction (guide g4: سطح۱ بی‌نیاز، سطح۴ کمک بسیار زیاد) in bodies + overlays. Waiting extras-ui; then apply.
- 11:45 apply.py run on all 421 (backups reports/orig/recode_<id>.json). DO NOT re-run apply.py (fixes now go into codes/L directly). 132 val2 fails (cue not in code; mindmap >7 branches; dup leaves) → vfix-a/b.
