import sys; sys.path.insert(0,'.')
from h import C,M,O
CODES={
1:C("شرطی وارونه","🔃","مقایسه/تقابل",
 "«if که حذف شود، فعل کمکی جلوی فاعل می‌نشیند؛ هرچه از واقعیت دورتر، فعل عقب‌تر: نوع یک Should (ممکن)، نوع دو Were (خیال)، نوع سه Had (گذشته رفته)»",
 [("نوع یک Should","Should ← شرطی اول"),("نوع دو Were","Were ← شرطی دوم"),("نوع سه Had","Had ← شرطی سوم")],
 "نوع یک Should ← Should you need help = If you need help (ممکن)\nنوع دو Were ← Were I you = If I were you (خیال حال)\nنوع سه Had ← Had Terry understood = If Terry had understood (گذشته رفته)\nفعل کمکی جلوی فاعل ← if حذف و جای فاعل و فعل کمکی عوض می‌شود\nنکته تستی: Had I known درست است؛ If had I known غلط است (if و وارونگی با هم نمی‌آیند)."),
6:O('g_eng_8',6,keys=[("صفت تفضیلی","No sooner … than"),("هنوز ننشسته when","Hardly / Scarcely / Barely … when")],
 explain="صفت تفضیلی ← sooner یعنی «زودتر»، پس than می‌گیرد: No sooner had the game started than …\nهنوز ننشسته when ← Hardly / Scarcely / Barely had we sat down when …\nنکته تستی: هر دو معمولاً با گذشته کامل و وارونگی می‌آیند؛ No sooner … when غلط است."),
9:O('g_eng_8',9,keys=[("امروز دیروز می‌شود","حال ساده ← گذشته ساده"),("دیروز پریروز","گذشته ساده و حال کامل ← گذشته کامل"),("همان‌جا می‌ماند","گذشته کامل تغییر نمی‌کند")],
 explain="امروز دیروز می‌شود ← حال ساده به گذشته ساده (work ← worked)\nدیروز پریروز ← حال کامل و گذشته ساده به گذشته کامل (has hurt ← had hurt، lived ← had lived)\nهمان‌جا می‌ماند ← گذشته کامل تغییر نمی‌کند\nهمراهش: will ← would؛ tomorrow ← the next day؛ ago ← before\nنکته تستی: گذشته کامل در نقل‌قول هیچ پله عقب‌تری ندارد."),
}
