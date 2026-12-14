import sys; sys.path.insert(0,'.')
from h import C,M,O
CODES={
6:C("affect، borrow، rise","↔️","مقایسه/تقابل",
 "«باران روی محصول اثر می‌گذارد (affect، کار)، بعد نتیجه‌اش دیده می‌شود (effect، اسم)؛ از دوستت کتاب قرض می‌گیری (borrow)، او قرض می‌دهد (lend)؛ خورشید خودش rise می‌کند، دستت را raise می‌کنی»",
 [("اثر می‌گذارد","affect = فعل"),("نتیجه‌اش","effect = اسم"),("قرض می‌گیری","borrow = گرفتن"),("قرض می‌دهد","lend = دادن"),("خودش rise","rise بی‌مفعول"),("دستت را raise","raise با مفعول")],
 "اثر می‌گذارد ← affect فعل است: Rain affects crops\nنتیجه‌اش ← effect اسم است: the effect of rain\nقرض می‌گیری ← borrow from\nقرض می‌دهد ← lend to\nخودش rise ← rise ناگذر است و مفعول ندارد\nدستت را raise ← raise گذراست و مفعول می‌خواهد\nنکته تستی: The sun rises درست است، نه raises."),
}
