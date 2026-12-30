# enrich/a: enrichment of 12 thin lessons (2026-12-18)
Method = fix6 (apply.py: new sections before «## اگر فقط ۱۰ دقیقه وقت داری», rows appended to «نکات تستی کامل», codes appended, mindmap leaves/branch added). Scripts: /workspace/work/enrich/a/<id>.py + apply.py (re-runnable; starts from backup; aborts if the lesson file was changed by someone else since the last apply).
Backups: reports/orig/enrich_a_<id>.json  (NOT enrich_<id>.json — those already existed from the 2026-12-14 enrichment pass and were left untouched).
All 12 pass codes/val2.py (marks 0). No build/merge/build_content run; notes.json/content.json/app code untouched.

| lesson | chars before → after | × | tip rows | codes | mindmap branches (nodes) | main sources |
|---|---|---|---|---|---|---|
| p_science_4 | 9587 → 16974 | 1.77 | 33→51 | 7→9 | 6 (37→42) | راهنمای معلم علوم اول/دوم ۱۴۰۴، سوم ۱۴۰۳، چهارم ۱۴۰۴ (chap.sch.ir, sources/science) |
| s_tech_2 | 9893 → 15543 | 1.57 | 42→59 | 6→7 | 7 (28→32) | سند تحول ۱۳۹۰ (sources/docs)، برنامه درسی ملی ۱۳۹۱، راهنمای علوم |
| s_teach_6 | 10282 → 16792 | 1.63 | 41→59 | 5→7 | 6 (31→38) | Johnson & Johnson / Deutsch، Slavin (STL, STAD scoring)، Sharan & Sharan، Thelen (Joyce & Weil)، Kagan، Lyman، Bergmann & Sams، Flipped Learning Network، Staker & Horn (Christensen) |
| s_tech_16 | 10283 → 16710 | 1.63 | 37→55 | 5→6 | 6 (30→36) | AECT definitions 1963–2008، ADL SCORM/xAPI/IMS LTI، Hodgins/Wiley/IEEE LOM، Gery 1991، Azuma 1997، سند تحول (راهبرد کلان ۷، هدف ۱۷) |
| t_goals_6 | 10360 → 16064 | 1.55 | 47→63 | 5→6 | 6 (32→37) | Epstein six types، Caplan prevention، Stufflebeam CIPP، قانون اساسی (مقدمه، اصل ۱۰)، سند تحول راهکارهای ۳/۲، ۲/۴، ۴/۴، ۷/۳ |
| t_religion_2 | 10549 → 16344 | 1.55 | 44→60 | 6→7 | 7 (34→39) | Quran refs، راغب (مفردات)، المیزان، سیوطی (الإتقان)، زرکشی (البرهان)، صحیح مسلم/بخاری |
| t_religion_3 | 10559 → 15835 | 1.50 | 48→63 | 6→7 | 6→7 (33→38) | Quran refs، صحیح بخاری (عرضه)، الاعتقادات صدوق، مقدمه التبیان و مجمع‌البیان، کافی، Birmingham/Tübingen/Sana'a manuscript datings |
| s_teach_2 | 10597 → 16320 | 1.54 | 44→60 | 6→7 | 6→7 (34→39) | Mager 1962، برنامه درسی ملی (local)، Anderson & Krathwohl، Biggs & Collis SOLO، Marzano & Kendall 2007، Fink 2003 |
| p_quran_1 | 10600 → 16748 | 1.58 | 36→54 | 6→7 | 6→7 (33→38) | Quran refs، نهج‌البلاغه حکمت ۳۹۹، بخاری، کافی، نهج‌القرآن (مقدمه)، برنامه درسی ملی (قلمرو حوزه قرآن و عربی)، سند تحول راهکار ۳/۱ |
| t_religion_4 | 10678 → 15668 | 1.47 | 50→67 | 6→8 | 7 (36→41) | الإتقان (اقسام قرائت)، ابن جزری، readers per standard qirāʾāt tables، دانی/شاطبی/ابن جزری، مصحف قاهره ۱۹۲۴ |
| t_role_4 | 10804 → 16344 | 1.51 | 52→69 | 6→8 | 5→6 (34→39) | Drucker، Halpin & Croft OCDQ، Schein، Lewin، Kotter، Locke، Hackman & Oldham، Simon/Barnard |
| t_religion_7 | 10805 → 16250 | 1.50 | 45→60 | 6→7 | 7 (35→41) | نهج‌البلاغه خطبه ۱۳۳ و ۱۵۸، Quran refs، کافی ج ۸، المیزان، اصول فقه (مفاهیم) |

Notes
- Tip rows added: 15–18 per lesson (a few lessons got 17–18, slightly above the 12–16 target).
- Cross-references instead of duplication: p_science_10 (جدول ارزشیابی چهارم)، s_asnad_* (راهکارها)، s_tech_20/21، s_measure_2/10، t_religion_14/16/17/18/19، p_quran_2/4/12، t_care_*.
- Discrepancy seen (not fixed, not my lesson): p_science_10 says «سطح ۴ = بی‌نیاز از کمک»، but the g4 guide kolliyat text (p.16) says «سطح ۱: دانش‌آموز به کمک نیاز ندارد … سطح ۴: به کمک بسیار زیادی نیاز دارد».
