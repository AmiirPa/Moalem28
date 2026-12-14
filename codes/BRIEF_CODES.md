# Brief: make memory codes (کدینگ) and mindmaps strongly meaningful
User complaint: codes and mindmaps feel silly/meaningless. Project /workspace/work/moalem2, lessons codes/L/<id>.json with keys body, codes[], mindmap. Validator `python3 codes/val2.py <id>` must print OK after each lesson (cue in each `keys` pair must appear verbatim in `code`; mindmap 3–7 roots, no duplicate labels). Never run build_content.py; never edit content.json or Kotlin.
For EACH lesson in your list (back up to reports/orig/codes_<id>.json first; one at a time; val2 OK before next):
CODES — audit every code. Rewrite any that is: a letter acronym (e.g. «مطرت», «خبفا»), a string of unrelated words, a nonsense compound, forced pun, or an image that doesn't logically connect to the fact. A good code:
- is a short, natural Persian sentence or mini-scene (max ~25 words) whose MEANING mirrors the fact (cause→effect, order, contrast), so recalling the sentence recalls the logic, not just sounds;
- uses everyday images an Iranian teacher relates to (کلاس، مدرسه، خانواده، بازار، آشپزخانه);
- every cue word in `keys` maps clearly to one fact; `explain` states the mapping line by line ("X ← Y") and ends with one «نکته تستی»;
- for lists with fixed order, the story's order matches; for numbers/dates use a logical hook (e.g. ۱۳۵۷+... or a familiar number), never arbitrary letters;
- keep good existing codes unchanged. Never introduce new facts; codes must match the body's facts exactly.
MINDMAP — rebuild if labels are cryptic, single vague words, duplicates, or don't follow the lesson's logic. Root = lesson topic; 4–7 branches = the lesson's main sections in study order; each leaf a self-explanatory short phrase (2–6 words) carrying the actual fact/keyword (e.g. «اصل ۴۴: سه بخش اقتصاد»), max depth 3, emoji per branch relevant.
Report in English: per lesson count of codes rewritten / kept, mindmap rebuilt yes/no, val2 result, plus 3 before→after examples overall.
