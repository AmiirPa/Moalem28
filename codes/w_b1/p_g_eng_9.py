import sys; sys.path.insert(0,'.')
from h import C,M,O
CODES={
4:O('g_eng_9',4,keys=[("۹۷ رستوران تبعیض","1397: discriminate (نه cooperate)"),("۹۸ نمودار را در گزارش گنجاند","1398: incorporate into (نه manipulate)")],
 explain="۹۷ رستوران تبعیض ← ۱۳۹۷ (رستوران و آمریکایی‌های آفریقایی‌تبار): discriminate درست است، نه cooperate\n۹۸ نمودار را در گزارش گنجاند ← ۱۳۹۸: incorporate into، نه manipulate\nنکته تستی: ملاک انتخاب، معنای کل جمله است."),
6:O('g_eng_9',6,keys=[("در را برای مصوت‌ها باز می‌کند","an + صدای مصوت"),("huge پشت در","huge با an نمی‌آید")],
 explain="در را برای مصوت‌ها باز می‌کند ← an فقط پیش از واژه‌ای با صدای مصوت (There is an … library)\nhuge پشت در ← huge و vulnerable از نظر دستور رد می‌شوند\nabundant و applicable می‌آیند تو ← از این دو، abundant (فراوان، پرمنبع) از نظر معنا بهتر است\nنکته تستی: ملاک an صدای اول واژه است، نه حرف اول."),
7:O('g_eng_9',7,keys=[("شش دربانِ «نه»","il، im، in، ir، un، non"),("برعکس می‌کنند","dis، de"),("خراب می‌کند","mis = نادرست")],
 explain="شش دربانِ «نه» ← il-/im-/in-/ir-/un-/non- = نه (illegal، impossible، insecure، irregular، unable، non-smoking)\nبرعکس می‌کنند ← dis-/de- = برعکس کردن (disagree، decontaminate)\nخراب می‌کند ← mis- = نادرست (mislead)\nنکته تستی: mis یعنی «نادرست»، نه «نه»: mislead یعنی گمراه کردن."),
}
