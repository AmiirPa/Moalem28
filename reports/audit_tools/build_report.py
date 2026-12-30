import json, statistics, collections, re
ROOT = '/workspace/work/moalem2'
raw = json.load(open(f'{ROOT}/reports/audit_tools/raw.json'))
cov = json.load(open(f'{ROOT}/reports/audit_tools/coverage.json'))
content = json.load(open(f'{ROOT}/Moalem28/app/src/main/assets/content.json'))
QN = {s['id']: s.get('questions') for d in content['domains'] for s in d['subjects']}
STITLE = {s['id']: s['title'] for d in content['domains'] for s in d['subjects']}

# ---------- curated contradictions (verified by reading the lines) ----------
CONTRA = [
 {'fact': 'تاریخ همه‌پرسی جمهوری اسلامی', 'severity': 'high',
  'claims': [('d_defa_1_3', 'L46', 'همه‌پرسی جمهوری اسلامی = «۱۲ فروردین ۱۳۵۸»'),
             ('d_defa_3_x1', 'L16', 'همه‌پرسی «۱۰ و ۱۱ فروردین ۱۳۵۸»'), ('g_law_1', '', 'همه‌پرسی ۱۰ و ۱۱ فروردین؛ ۱۲ فروردین اعلام نتیجه'), ('g_info_7', '', '۱۲ فروردین = اعلام نتیجه؛ همه‌پرسی ۱۰ و ۱۱ فروردین')],
  'note': 'd_defa_1_3 روز اعلام نتیجه را تاریخ همه‌پرسی نوشته؛ سه درس دیگر درست تفکیک کرده‌اند.'},
 {'fact': 'طول مرز خشکی ایران', 'severity': 'high',
  'claims': [('g_info_7', 'L107', '«حدود ۵٬۸۹۴ کیلومتر»'), ('p_social_7', 'L72', 'خشکی «۳۹۶۵» (+ رودخانه‌ای/دریاچه‌ای جدا)')],
  'note': 'دو تعریف متفاوت (با/بدون مرز رودخانه‌ای و دریاچه‌ای) بدون توضیح؛ داوطلب دو عدد متعارض می‌بیند.'},
 {'fact': 'نسبت جنسی اوتیسم', 'severity': 'med',
  'claims': [('s_dev_8', 'L100', 'پسران «حدود ۴ برابر» دختران'), ('c_psychopath_2', 'L132', 'DSM-5-TR «حدود ۳ به ۱»')],
  'note': '۴:۱ رقم DSM-5 (۲۰۱۳) و ۳:۱ رقم DSM-5-TR است؛ یکی‌سازی یا ذکر منبع هر عدد لازم است.'},
 {'fact': 'تاریخ جمله «دفاع جزئی از هویت یک ملت زنده است»', 'severity': 'med',
  'claims': [('d_defa_1_2', 'L6', '۱۳۶۸/۰۸/۲۸'), ('d_defa_1_x1', '', '۶۸/۰۸/۲۸'), ('d_defa_2_3', 'L29', '۱۳۶۸/۸/۲۹')],
  'note': 'یک روز اختلاف بین درس‌ها.'},
 {'fact': 'شرط بازنشستگی اجباری (قانون مدیریت خدمات کشوری م ۱۰۳)', 'severity': 'high',
  'claims': [('g_law_9', 'L254', '«۶۵ سال سن و حداقل ۲۵ سال سابقه؛ تخصصی تا ۷۰»'), ('g_law_14', 'L596', '«۳۰ سابقه + ۶۰ سن؛ ۳۵ سابقه + ۶۵ سن (تخصصی)؛ یا ۶۵ سن + ۲۵ سابقه»')],
  'note': 'دو صورت‌بندی ناهمسان از یک ماده؛ باید با متن ماده ۱۰۳ یکی شود.'},
 {'fact': 'تعداد سطوح هرم مازلو', 'severity': 'med',
  'claims': [('s_edpsy_14', 'L7', '«مازلو هفت نیاز را … چیده است» (بی‌قید)'), ('s_edpsy_7', 'L207', 'هرم ۵ طبقه‌ای به‌عنوان صورت اصلی + ۷ طبقه‌ای به‌عنوان صورت دیگر')],
  'note': 'یک درس ۷ را مطلق می‌گوید، دیگری ۵ را اصل می‌گیرد؛ باید یکی شود (سیف: ۷ طبقه).'},
 {'fact': 'الگوی الیس', 'severity': 'low',
  'claims': [('t_goals_14', 'L121', 'ABC «گسترش‌یافته به ABCDE»'), ('c_theory_6', 'L271', '«ABCDEF الیس»')],
  'note': 'کری ABCDEF می‌آورد؛ t_goals_14 ناقص است.'},
 {'fact': 'مدت تبعید امام', 'severity': 'low',
  'claims': [('d_defa_1_3', 'L44', '«۱۵ سال»'), ('d_defa_3_x1', '', '۱۳ آبان ۱۳۴۳ تا ۱۲ بهمن ۱۳۵۷ (≈ ۱۴ سال و ۳ ماه)')],
  'note': 'عدد گرد «۱۵ سال» با تاریخ‌های درس دیگر نمی‌خواند.'},
 {'fact': 'مرحله کلبرگ برای «پیروی از مقررات با امکان تغییر»', 'severity': 'med',
  'claims': [('s_edpsy_10', 'L132', 'کلبرگ = مرحله ۵ پس‌قراردادی؛ «در یک تست کلید «قراردادی» آمده (تأیید نشده)»'), ('s_dev_13', '', 'مرحله ۵ قرارداد اجتماعی')],
  'note': 'تعارض کلید آزمون با نظریه؛ تکلیف قطعی نشده.'},
]
for c in CONTRA:
    for lid, ln, txt in c['claims']:
        if lid in raw:
            raw[lid]['defects'].append({'type': 'contradiction', 'severity': c['severity'], 'evidence': f"{c['fact']}: {txt}", **({'line': int(ln[1:])} if ln else {})})

# ---------- thinness ----------
MET = ['chars', 'sections', 'tables', 'tip_rows', 'trap_items', 'codes', 'mm_nodes']
bysub = collections.defaultdict(list)
for lid, r in raw.items(): bysub[r['subject']].append(lid)
med = {s: {m: statistics.median(raw[l]['metrics'][m] for l in ls) for m in MET} for s, ls in bysub.items()}
for lid, r in raw.items():
    s = r['subject']; rat = []
    for m in MET:
        md = med[s][m]; v = r['metrics'][m]
        rat.append(min(1.5, v / md) if md else 1.0)
        if md and v < 0.5 * md and m in ('chars', 'sections', 'tables', 'tip_rows', 'codes', 'mm_nodes'):
            r['defects'].append({'type': f'thin_{m}', 'severity': 'med', 'evidence': f'{m}={v} vs subject median {md:g}'})
    r['thin_score'] = round(sum(rat) / len(rat), 3)
cut = sorted(r['thin_score'] for r in raw.values())[int(len(raw) * 0.15)]
for r in raw.values():
    r['thin_bottom15'] = r['thin_score'] < cut
    if r['thin_bottom15']:
        r['defects'].append({'type': 'thin_lesson_bottom15', 'severity': 'high', 'evidence': f"composite {r['thin_score']} (< {cut}); chars={r['metrics']['chars']} sections={r['metrics']['sections']} tables={r['metrics']['tables']} tips={r['metrics']['tip_rows']} traps={r['metrics']['trap_items']} codes={r['metrics']['codes']} mm={r['metrics']['mm_nodes']}"})
# ---------- coverage defects attached to lessons / subjects ----------
cov_sub = cov['coverage']
# d_defa_1 and d_defa_2 share one book: a topic counts as missing only if missing in both
pair = {x['topic']: x for x in cov_sub.get('d_defa_2', [])}
for x in cov_sub.get('d_defa_1', []):
    y = pair.get(x['topic'])
    if y and (x['status'] != 'missing' or y['status'] != 'missing'):
        best = x if x['mentions'] >= y['mentions'] else y
        if best['status'] == 'covered':
            for z in (x, y):
                if z['status'] != 'covered': z['status'] = 'covered_in_pair'
for lid, v in cov['range_claims'].items():
    for c in v:
        raw[lid]['defects'].append({'type': 'coverage_range_partial', 'severity': 'med', 'evidence': f"title claims «{c['claim']}» but body lacks {c['unit']} {', '.join(c['missing'])}"})
# ---------- scoring ----------
W = {'high': 3, 'med': 2, 'low': 1}
CAP = 12
LOWCAP = {'table_dash_cell': 2, 'table_cell_too_long': 2, 'missing_from_zero_section': 1, 'missing_10min_section': 1, 'missing_traps_section': 1, 'secondary_web_source': 1, 'hedge_conflicting_sources': 2, 'code_cue_not_in_code': 2}
for r in raw.values():
    per = collections.Counter()
    for d in r['defects']: per[d['type']] += W[d['severity']]
    r['score'] = sum(min(v, LOWCAP.get(t, CAP)) for t, v in per.items())
    r['n_defects'] = len(r['defects'])
# ---------- totals ----------
tot_type = collections.Counter(d['type'] for r in raw.values() for d in r['defects'])
sev_type = {}
for r in raw.values():
    for d in r['defects']: sev_type[d['type']] = d['severity'] if d['type'] not in sev_type else sev_type[d['type']]
tot_sub = collections.defaultdict(collections.Counter)
for r in raw.values():
    for d in r['defects']: tot_sub[r['subject']][d['type']] += 1
worst = sorted(raw.values(), key=lambda r: -r['score'])[:30]
out = {
 'generated': '2026-12-16', 'scope': 'codes/L/*.json (411 lessons), read-only',
 'method': {'thin': f'composite of {MET} as ratio to subject median (capped 1.5); bottom 15% cutoff {cut}',
            'coverage': 'keyword checklist per subject from official book scope (content.json) + chapter TOCs; see reports/audit_tools/syllabus.py',
            'score': 'sum of severity weights (high 3, med 2, low 1) per defect type, capped per type (12; low-signal types 1-2)'},
 'totals_by_type': dict(tot_type.most_common()), 'severity_by_type': sev_type,
 'totals_by_subject': {s: dict(c.most_common()) for s, c in sorted(tot_sub.items())},
 'subject_medians': med, 'subject_questions_1404': QN,
 'coverage': cov_sub, 'coverage_range_claims': cov['range_claims'],
 'contradictions': [{**c, 'claims': [{'lesson': a, 'line': b, 'text': t} for a, b, t in c['claims']]} for c in CONTRA],
 'worst30': [{'id': r['id'], 'subject': r['subject'], 'title': r['title'], 'score': r['score'], 'n_defects': r['n_defects'], 'thin_score': r['thin_score']} for r in worst],
 'lessons': {lid: r for lid, r in sorted(raw.items())},
}
json.dump(out, open(f'{ROOT}/reports/content_audit.json', 'w'), ensure_ascii=False, indent=1)
print('cut', cut)
for t, v in tot_type.most_common(): print(v, t)
print('---worst')
for r in worst: print(r['score'], r['id'], r['n_defects'], r['thin_score'], r['title'][:60])
