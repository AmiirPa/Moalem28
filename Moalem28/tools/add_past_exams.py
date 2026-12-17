"""Add/replace extra past-exam booklets in app/src/main/assets/past.json, idempotently.

merge_assets.py rebuilds past.json from exams/out/*.json (no longer present in the workspace) and also
rewrites notes.json, so it cannot be used to append a booklet. This script only touches past.json:
it loads the transcribed sources in tools/past_extra/src_*.py, turns each into a PastExam entry with the
same field layout merge_assets.py produces, and replaces any entry with the same id (or appends it).

Usage:  python3 tools/add_past_exams.py            # writes past.json
        python3 tools/add_past_exams.py --check    # validate only, print what would change
"""
import importlib.util, json, os, sys

HERE = os.path.dirname(os.path.abspath(__file__))
A = os.environ.get('MOALEM_ASSETS', os.path.join(HERE, '..', 'app', 'src', 'main', 'assets'))
NO_KEY = 'کلید رسمی سازمان سنجش برای این دفترچه یافت نشد.'
UNOFF = ('کلید رسمی سازمان سنجش برای این دفترچه یافت نشد؛ پاسخ درج‌شده از «پاسخنامه احتمالی ارسالی کاربران» '
         '(ایران استخدام) است و غیررسمی است.')
UNOFF_NONE = 'کلید رسمی سازمان سنجش یافت نشد و پاسخ احتمالی هم برای این سؤال منتشر نشده است.'


def load(name):
    spec = importlib.util.spec_from_file_location(name, os.path.join(HERE, 'past_extra', name + '.py'))
    m = importlib.util.module_from_spec(spec); spec.loader.exec_module(m); return m


def q(n, sec, stem, opts, answer, explain):
    assert len(opts) == 4 and all(o.strip() for o in opts), n
    d = dict(n=n, section=sec[0], subjectId=sec[1], q=stem, options=opts, answer=answer)
    if explain: d['explain'] = explain
    return d


def build():
    m = load('src_moshaver_1400_1401')
    out = []
    qs = [q(n, m.sec840(n), s, o, -1, NO_KEY) for n, s, o in m.Q840]
    out.append(dict(id='ie_moshaver-1400-1401-840A',
                    exam='مشاور واحد آموزشی (حیطه تخصصی، دفترچه 840A)',
                    year='۱۴۰۰-۱۴۰۱', sortKey=14000, organizer='سازمان سنجش', keyType='none',
                    group='مشاور', questions=qs))
    qs = []
    for n, s, o, k in m.Q537:
        qs.append(q(n, m.sec537(n), s, o, (k - 1) if k else -1, UNOFF if k else UNOFF_NONE))
    out.append(dict(id='ie_moshaver-1400-1401-537E',
                    exam='مشاور واحد آموزشی (حیطه تخصصی، دفترچه 537E)',
                    year='۱۴۰۰-۱۴۰۱', sortKey=14000, organizer='سازمان سنجش', keyType='unofficial',
                    group='مشاور', questions=qs))
    return out


def main():
    path = os.path.join(A, 'past.json')
    past = json.load(open(path, encoding='utf-8'))
    new = build()
    ids = {e['id'] for e in new}
    kept = [e for e in past if e['id'] not in ids]
    merged = kept + new
    for e in new:
        ns = [x['n'] for x in e['questions']]
        assert len(ns) == len(set(ns)), e['id']
        print(e['id'], 'questions', len(ns), 'keyed', sum(1 for x in e['questions'] if x['answer'] >= 0),
              'n', min(ns), '-', max(ns))
    print('past.json exams', len(past), '->', len(merged))
    if '--check' in sys.argv: return
    tmp = path + '.tmp'
    json.dump(merged, open(tmp, 'w', encoding='utf-8'), ensure_ascii=False)
    json.load(open(tmp, encoding='utf-8'))
    os.replace(tmp, path)
    print('wrote', path)


if __name__ == '__main__':
    main()
