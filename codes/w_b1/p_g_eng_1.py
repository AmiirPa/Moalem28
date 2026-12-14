import sys; sys.path.insert(0,'.')
from h import C,M,O
CODES={
0:C("since یا for؟","📏","مقایسه/تقابل",
 "«since مثل «از ساعت ۸» است، نقطه شروع؛ for مثل «به مدت دو ساعت» است، طول زمان؛ ago مثل «دو روز پیش» است، تمام‌شده و رفته»",
 [("از ساعت ۸","since + نقطه شروع"),("به مدت دو ساعت","for + مدت زمان"),("دو روز پیش","ago ← گذشته ساده")],
 "از ساعت ۸ ← since + نقطه شروع (since 2010, since Monday)\nبه مدت دو ساعت ← for + مدت (for two hours, for ten years)\nدو روز پیش ← ago، کار تمام‌شده ← فعل گذشته ساده\nنکته تستی: since و for با حال کامل می‌آیند؛ ago با گذشته ساده، نه حال کامل."),
4:C("used to و be used to","🔁","مقایسه/تقابل",
 "«پدربزرگ می‌گوید I used to walk to school، یعنی قبلاً پیاده می‌رفتم و دیگر نه؛ من می‌گویم I am used to walking، یعنی به پیاده‌روی عادت دارم»",
 [("used to walk","used to + فعل ساده = عادت گذشته که تمام شده"),("am used to walking","be used to + V-ing = عادت داشتن")],
 "used to walk ← used to + شکل ساده فعل: کاری که قبلاً می‌کردیم و دیگر نمی‌کنیم\nam used to walking ← be used to + V-ing: به چیزی عادت داشتن\nقاعده: هر وقت be (یا get) قبلش آمد، فعل بعدی ing می‌گیرد\nنکته تستی: I used to living غلط است؛ I'm used to living درست است."),
}
