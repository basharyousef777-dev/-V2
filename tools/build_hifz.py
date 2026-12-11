#!/usr/bin/env python3
"""
يولّد app/src/main/assets/hifz.json كاملاً من ملفات موثوقة تنزّلها أنت.

المدخلات:
  --quran   ملف نص المصحف بصيغة Tanzil:  رقم_السورة|رقم_الآية|النص   (مثل quran-uthmani.txt)
  --tafsir  (اختياري) ملف JSON:  {"2:285": "نص التفسير الميسر", ...}
  --reasons (اختياري) ملف JSON:  {"2:285": "سبب النزول مع المصدر", ...}  ما ليس فيه يُخفى سبب النزول
  --surahs  (اختياري) ملف JSON: {"1": "الفاتحة", ...} أسماء السور
  --order   ترتيب الحفظ: "mushaf" (من الفاتحة) أو "juz-amma" (من النبأ إلى الناس) أو "reverse" (من الناس نزولاً)

مثال:
  python3 tools/build_hifz.py --quran quran-uthmani.txt --tafsir tafsir.json --order juz-amma
"""
import argparse, json, sys

ap = argparse.ArgumentParser()
ap.add_argument("--quran", required=True)
ap.add_argument("--tafsir")
ap.add_argument("--reasons")
ap.add_argument("--surahs")
ap.add_argument("--order", default="mushaf", choices=["mushaf", "juz-amma", "reverse"])
ap.add_argument("--out", default="app/src/main/assets/hifz.json")
a = ap.parse_args()

load = lambda p: json.load(open(p, encoding="utf-8")) if p else {}
tafsir, reasons, names = load(a.tafsir), load(a.reasons), load(a.surahs)

rows = []
for line in open(a.quran, encoding="utf-8"):
    line = line.strip()
    if not line or line.startswith("#"):
        continue
    parts = line.split("|", 2)
    if len(parts) != 3:
        continue
    s, v, t = int(parts[0]), int(parts[1]), parts[2]
    key = f"{s}:{v}"
    rows.append({
        "surah": s, "ayah": v,
        "surahName": names.get(str(s), f"سورة {s}"),
        "text": t,
        "tafsir": tafsir.get(key, ""),
        "reason": reasons.get(key),  # None => يُخفى في التطبيق
        "verified": key in tafsir,
    })

if a.order == "juz-amma":
    rows = sorted([r for r in rows if r["surah"] >= 78], key=lambda r: (r["surah"], r["ayah"]))
elif a.order == "reverse":
    rows = sorted(rows, key=lambda r: (-r["surah"], r["ayah"]))
else:
    rows = sorted(rows, key=lambda r: (r["surah"], r["ayah"]))

json.dump(rows, open(a.out, "w", encoding="utf-8"), ensure_ascii=False, indent=1)
print(f"wrote {len(rows)} ayat -> {a.out}", file=sys.stderr)
