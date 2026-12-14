import sys; sys.path.insert(0,'.')
from h import C,M,O
CODES={
2:C("چهار نوع شرطی","❓","تصویرسازی",
 "«آب در صد درجه می‌جوشد (صفر: قانون همیشگی)؛ اگر فردا باران بیاید، خانه می‌مانم (اول: ممکن)؛ اگر پولدار بودم، سفر می‌رفتم (دوم: خیال)؛ اگر خوانده بودم، قبول شده بودم (سوم: حسرت گذشته)»",
 [("قانون همیشگی","شرطی صفر: حال ساده / حال ساده"),("اگر فردا باران بیاید","شرطی اول: حال ساده / will + فعل"),("اگر پولدار بودم","شرطی دوم: گذشته ساده / would + فعل"),("اگر خوانده بودم","شرطی سوم: had p.p. / would have p.p.")],
 "قانون همیشگی ← شرطی صفر: If you heat water, it boils (حال/حال)\nاگر فردا باران بیاید ← شرطی اول، اتفاق ممکن آینده: If it rains, I will stay (حال/will)\nاگر پولدار بودم ← شرطی دوم، خیال غیرواقعی حال: If I were rich, I would travel (گذشته/would)\nاگر خوانده بودم ← شرطی سوم، حسرت گذشته: If I had studied, I would have passed\nهرچه از واقعیت دورتر شویم، زمان فعل یک پله عقب‌تر می‌رود.\nنکته تستی: will در بخش if نمی‌آید؛ و در شرطی دوم If I were you درست است، نه was."),
3:C("یک پله عقب در نقل‌قول","⏪","تصویرسازی",
 "«حرفِ دیروز را که نقل می‌کنی، هر فعل یک پله پایین می‌آید: will می‌شود would، can می‌شود could، may می‌شود might؛ must چون گذشته ندارد، دست به had to می‌گیرد»",
 [("will می‌شود would","will → would"),("can می‌شود could","can → could"),("may می‌شود might","may → might"),("دست به had to","must → had to")],
 "will می‌شود would ← He said, \"I will come\" → He said he would come\ncan می‌شود could ← can → could\nmay می‌شود might ← may → might\nدست به had to ← must شکل گذشته ندارد، پس had to جایش می‌آید\nنکته تستی: پس‌روی زمان وقتی است که فعل گزارشی گذشته باشد (said, told)."),
5:C("say، tell، unless","🗣️","مقایسه/تقابل",
 "«tell همیشه شنونده را مستقیم کنارش می‌نشاند: told me؛ say شنونده را با to می‌آورد: said to me. unless خودش «مگر اینکه» است، پس not دوباره نمی‌خواهد»",
 [("told me","tell + مفعول شخصی بدون to ✔"),("said to me","say + to + شنونده؛ said me غلط"),("مگر اینکه","unless = if … not")],
 "told me ← tell مستقیم شنونده می‌گیرد: He told me …\nsaid to me ← say بدون to شنونده نمی‌گیرد؛ said me غلط است\nمگر اینکه ← unless خودش منفی است = if … not\nنکته تستی: بعد از unless دوباره not نیاور؛ Unless you don't study غلط است."),
6:O('g_eng_2',6,keys=[("کلاهش را برمی‌دارد","حذف if"),("نوع یک","Should + فاعل + مصدر"),("نوع دو","Were + فاعل + to + مصدر"),("نوع سه","Had + فاعل + p.p.")],
 explain="کلاهش را برمی‌دارد ← if حذف می‌شود\nفعل کمکی جلو می‌دود ← جای فاعل و فعل کمکی عوض می‌شود (وارونگی)\nنوع یک ← Should you need help, …\nنوع دو ← Were I rich, … / Were he to come, …\nنوع سه ← Had I known, …\nنکته تستی: در شکل منفی، not بعد از فاعل می‌آید: Had I not seen…"),
7:O('g_eng_2',7,keys=[("It گفته می‌شود که","It is said that + جمله"),("گفته می‌شود پولدار باشد","He is said to be …")],
 explain="It گفته می‌شود که ← It is said that he is rich\nگفته می‌شود پولدار باشد ← خودِ شخص فاعل می‌شود: He is said to be rich\nنکته تستی: برای کار گذشته از to have p.p. استفاده می‌شود: He is said to have left."),
}
