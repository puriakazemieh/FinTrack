"""Generate an offline visual index from PROGRESS.md and screens.csv."""
import csv
import html
import json
import re
from pathlib import Path

root = Path(__file__).resolve().parents[1]
table = {line.split("`")[1]: line.split("|")
         for line in (root / "PROGRESS.md").read_text().splitlines() if line.startswith("| `")}
with (root / "evidence/pixels/results.csv").open() as results:
    counts = {(r["key"], r["theme"]): r for r in csv.DictReader(results)}
data = []
with (root / "screens.csv").open(encoding="utf-8-sig") as source:
    for row in csv.DictReader(source):
        if row["scope"] != "redesign":
            continue
        key = row["key"]
        cells = table[key]
        urls = []
        for cell in cells[5:7]:
            match = re.search(r"\((evidence/[^)]+)\)", cell)
            urls.append(match[1][9:] if match else "")
        data.append(dict(key=key, title=row["title"], page=row["preview_page"],
                         ids=[row["light_id"], row["dark_id"]], images=urls,
                         status=cells[3].strip(), notes=cells[7].split(" [اختلاف روشن]")[0].strip(),
                         metrics=[counts[key, m] for m in ("light", "dark")]))
assert len(data) == 108
options = "".join(f'<option value="{i}">{r["key"]} · {html.escape(r["title"])}</option>'
                  for i, r in enumerate(data))
template = """<!doctype html>
<html lang="fa" dir="rtl"><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>مقایسهٔ طرح و اجرا در فین‌ترک</title>
<style>
*{box-sizing:border-box}body{margin:0 auto;padding:16px;background:#F4F7F6;color:#142F2C;font:16px/1.7 Tahoma,sans-serif}
header{display:flex;align-items:center;gap:12px;flex-wrap:wrap}
select,button{padding:10px;border:1px solid #607470;border-radius:12px;background:white;color:#142F2C;font:inherit;max-width:100%}
button{background:#006D58;color:white;cursor:pointer}a{color:#006D58}
main{display:grid;grid-template-columns:1fr 1fr 2fr;gap:12px}figure{margin:0;min-width:0}img{width:100%;height:auto}object{width:100%;height:78vh}
@media(max-width:850px){main{grid-template-columns:1fr 1fr}figure:last-child{grid-column:span 2}}
#compare{max-width:1170px;margin:auto}#compare img{display:block}
button[aria-pressed=true]{background:#004F43;border-color:#004F43}
#metrics{padding:12px;background:white;border-radius:16px}
[hidden]{display:none!important}
</style>
<header><button id="prev">قبلی</button><select id="key">OPTIONS</select><button id="next">بعدی</button>
<a href="../PROGRESS.md">گزارش آزمون</a><a href="pairs.csv">بررسی رنگ‌ها</a><a id="lightDiff">اختلاف روشن</a><a id="darkDiff">اختلاف تاریک</a>
<a href="pixels/results.csv">شمار پیکسل‌های متفاوت</a></header>
<p id="info"></p>
<header><button data-mode="0">روشن</button><button data-mode="1">تاریک</button>
<button data-mode="2">دو اجرا و PDF</button>
<a href="pixels/README.md">روش اندازه‌گیری</a></header>
<section id="compare"><p id="metrics"></p>
<p>از چپ به راست، رندر محلی طرح، تصویر هم‌عرض برنامه و اختلاف RGB. خاکستری محدودهٔ ثبت‌نشده است.</p>
<a><img alt="مقایسهٔ ردیف انتخاب‌شده"></a></section>
<main hidden>
<figure><figcaption>اجرای روشن</figcaption><a><img alt="شاهد روشن"></a></figure>
<figure><figcaption>اجرای تاریک</figcaption><a><img alt="شاهد تاریک"></a></figure>
<figure><a id="pdf" target="_blank">مرجع PDF</a><object type="application/pdf"></object></figure>
</main><script>
const data=DATA, sel=document.querySelector('select');
let mode=0;
const modes=document.querySelectorAll('[data-mode]');
for(const button of modes)button.onclick=()=>{mode=Number(button.dataset.mode);show(+sel.value)};
function show(i) {
  const r=data[(i+data.length)%data.length];
  sel.value=data.indexOf(r);
  location.hash=r.key;
  for(const mode of ['light','dark']){
    document.getElementById(mode+'Diff').href='pixels/images/'+r.key+'-'+mode+'.png';
  }
  document.querySelector('#info').textContent=r.status+' — '+r.notes;
  modes.forEach((btn,n)=>btn.setAttribute('aria-pressed',mode===n));
  document.querySelector('#compare').hidden=mode===2;
  document.querySelector('main').hidden=mode!==2;
  if(mode!==2){
    const m=r.metrics[mode], pic=document.querySelector('#compare img');
    pic.parentElement.href=pic.src='pixels/images/'+r.key+'-'+m.theme+'.png';
    const size=m.actual_width+'×'+m.actual_height;
    const fmt=x=>Number(x).toLocaleString('fa');
    document.querySelector('#metrics').textContent='مرجع ۳۹۰×'+fmt(m.reference_height)+' · اجرا '+size+
      ' · اختلاف مستقیم '+fmt(m.direct_changed)+' از '+fmt(m.direct_pixels)+' پیکسل مشترک · خارج از قاب '+
      fmt(m.direct_unmatched)+' پیکسل · اختلاف در نمای هم‌عرض '+fmt(m.changed_percent)+'٪';
    return;
  }
  document.querySelectorAll('main img').forEach((img,n)=>{
    img.hidden=!r.images[n];
    if(!img.hidden) img.parentElement.href=img.src=r.images[n];
  });
  const pdf=document.querySelector('#pdf');
  pdf.textContent='صفحهٔ '+r.page+' مرجع · '+r.ids.join(' / ');
  pdf.href='../paired-preview.pdf#page='+r.page+'&view=FitH';
  document.querySelector('object').data=pdf.href;
}
sel.onchange=()=>show(+sel.value);
document.querySelector('#prev').onclick=()=>show(+sel.value-1);
document.querySelector('#next').onclick=()=>show(+sel.value+1);
show(Math.max(0,data.findIndex(r=>r.key===location.hash.slice(1))));
</script></html>"""
(root / "evidence" / "index.html").write_text(
    template.replace("OPTIONS", options).replace("DATA", json.dumps(data, ensure_ascii=False).replace("<", "\\u003c")))
