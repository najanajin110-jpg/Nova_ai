import { useState, type FormEvent, type ReactNode, type CSSProperties } from 'react';
import { createFileRoute } from '@tanstack/react-router';
import { calculateHistoricalChart, formatDegree, type NatalChart } from '@/lib/historical-astrology';
import './falnameh.css';

const planetMeanings: Record<string,string> = { 'خورشید':'هویت، فرمانروایی و نیروی زندگی', 'ماه':'بدن، دگرگونی و امور روزمره', 'عطارد':'گفتار، محاسبه و پیام‌رسانی', 'زهره':'پیوند، توافق و لذت', 'مریخ':'کنش، رقابت و جداسازی', 'مشتری':'حمایت، رشد و قانون', 'زحل':'حدومرز، زمان و پایداری' };
const houseMeanings = ['هویت، بدن و شیوهٔ آغازکردن','دارایی‌ها و منابع','یادگیری، نوشتار و خواهران و برادران','خانه، خانواده و ریشه‌ها','آفرینش، سرگرمی و فرزندان','کار روزمره و خدمت','پیمان‌ها و مشارکت‌ها','منابع مشترک و میراث','سفر دور و دانش','پیشه و جایگاه اجتماعی','دوستان و پشتیبانان','خلوت و محدودیت‌ها'];
function Field({label,children}:{label:string;children:ReactNode}){return <label className="fal-field"><span>{label}</span>{children}</label>;}
function FalnamehPage(){
 const [date,setDate]=useState('');const [time,setTime]=useState('12:00');const [offset,setOffset]=useState('');const [lat,setLat]=useState('');const [lon,setLon]=useState('');const [chart,setChart]=useState<NatalChart|null>(null);const [error,setError]=useState('');
 function submit(e:FormEvent<HTMLFormElement>){e.preventDefault();setError('');setChart(null);try{setChart(calculateHistoricalChart(date,time,Number(offset),Number(lat),Number(lon)));}catch(err){setError(err instanceof Error?err.message:'ورودی‌ها را بررسی کنید.');}}
 return <div className="fal-page" dir="rtl">
  <header className="fal-hero"><div className="fal-kicker">✦ دفتر پژوهش‌های نجومی باستان</div><h1>طالع‌نامهٔ تاریخی</h1><p>محاسبهٔ تقریبی نقشهٔ تولد با الهام از اخترشناسی هلنیستی و سنت دوروتئوس صیدونی</p><div className="fal-rule">✧</div></header>
  <section className="fal-intro"><div className="fal-intro-mark">☼</div><div><h2>نقشهٔ آسمان در لحظهٔ تولد</h2><p>برای محاسبه، تاریخ و ساعت محلی، اختلاف ساعت با UTC و مختصات محل تولد لازم است. مختصات را می‌توانید از نقشه پیدا کنید. داده‌ها فقط در همین صفحه پردازش می‌شوند و به سرور فرستاده نمی‌شوند.</p></div></section>
  <div className="fal-layout">
   <section className="fal-card fal-form-card"><div className="fal-section-label">۱ — داده‌های تولد</div><h2>مشخصات را وارد کنید</h2>
    <form onSubmit={submit}>
     <Field label="تاریخ تولد"><input type="date" value={date} onChange={e=>setDate(e.target.value)} required /></Field>
     <Field label="ساعت محلی تولد"><input type="time" value={time} onChange={e=>setTime(e.target.value)} required /></Field>
     <Field label="اختلاف ساعت محل تولد با UTC (ساعت)"><input type="number" step="0.25" min="-12" max="14" value={offset} onChange={e=>setOffset(e.target.value)} placeholder="مثلاً 3.5 یا 4" required /></Field>
     <div className="fal-coordinates"><Field label="عرض جغرافیایی"><input type="number" step="0.0001" min="-90" max="90" value={lat} onChange={e=>setLat(e.target.value)} placeholder="مثلاً 35.6892" required /></Field><Field label="طول جغرافیایی"><input type="number" step="0.0001" min="-180" max="180" value={lon} onChange={e=>setLon(e.target.value)} placeholder="مثلاً 51.3890" required /></Field></div>
     <p className="fal-hint">شمال و شرق مثبت‌اند؛ جنوب و غرب منفی. اختلاف ساعت را برای همان تاریخ تولد وارد کنید، چون تغییر ساعت تابستانی ممکن است اثر داشته باشد.</p>
     <button type="submit" className="fal-submit">محاسبهٔ نقشهٔ تولد <span>←</span></button>
    </form><p className="fal-private">هیچ نام، نشانی یا شناسه‌ای لازم نیست. ورودی‌ها در حافظهٔ همین صفحه می‌مانند و ذخیره نمی‌شوند.</p>
   </section>
   <section className="fal-card fal-wheel-card"><div className="fal-section-label">۲ — چارچوب محاسبه</div><div className="fal-wheel"><div className="fal-wheel-inner"><strong>۱۲</strong><small>برج</small></div>{['♈','♉','♊','♋','♌','♍','♎','♏','♐','♑','♒','♓'].map((s,i)=><span key={s} className="fal-zodiac" style={{'--i':i} as CSSProperties}><b>{s}</b></span>)}</div><p className="fal-wheel-note">دایرهٔ منطقةالبروج استوایی؛ موقعیت‌ها به درجهٔ دایره نمایش داده می‌شوند.</p><div className="fal-method"><strong>روش</strong><p>مدل مداری کم‌دقت برای هفت جرم سنتی، محاسبهٔ تقریبی طالع و وسط آسمان، خانه‌های تمام‌برجی و سهم‌السعاده با فرمول روز/شب.</p></div></section>
  </div>
  {error&&<p className="fal-error" role="alert">{error}</p>}
  {chart&&<section className="fal-result" aria-live="polite">
   <div className="fal-section-label">۳ — نتیجهٔ محاسبه</div><div className="fal-summary-grid">
    <article><span>طالع (ASC)</span><strong>{chart.ascendantSign}</strong><small>{formatDegree(chart.ascendantDegree)}</small></article>
    <article><span>وسط آسمان (MC)</span><strong>{formatDegree(chart.midheaven)}</strong><small>{'برج '+['حمل','ثور','جوزا','سرطان','اسد','سنبله','میزان','عقرب','قوس','جدی','دلو','حوت'][Math.floor(chart.midheaven/30)]}</small></article>
    <article><span>سهم‌السعاده</span><strong>{chart.fortuneSign}</strong><small>{formatDegree(chart.fortuneDegree)}</small></article>
    <article><span>نوع نقشه</span><strong>{chart.isDayChart?'روزانه':'شبانه'}</strong><small>بر اساس ارتفاع خورشید</small></article>
   </div>
   <h2>جایگاه اجرام سنتی</h2><div className="fal-table-wrap"><table className="fal-table"><thead><tr><th>جرم</th><th>برج</th><th>درجه</th><th>خانهٔ تمام‌برجی</th></tr></thead><tbody>{chart.planets.map(p=><tr key={p.name}><td><b className="fal-planet-symbol">{p.symbol}</b>{p.name}</td><td>{p.sign}</td><td>{formatDegree(p.degree)}</td><td>{p.house}</td></tr>)}</tbody></table></div>
   <h2>خوانش نمادین جایگاه‌ها</h2><div className="fal-interpretations">{chart.planets.map(p=><article key={p.name}><strong>{p.symbol} {p.name} در {p.sign}</strong><p>در متون سنتی، {p.name} با «{planetMeanings[p.name]}» پیوند دارد. جایگاه آن در خانهٔ {p.house} ({houseMeanings[p.house-1]}) در چارچوب نمادین همان سنت بررسی می‌شد؛ این توصیف، پیش‌بینی یا ارزیابی علمی فرد نیست.</p></article>)}</div><p className="fal-hint">سهم‌السعاده در {chart.fortuneSign} و {formatDegree(chart.fortuneDegree)} قرار گرفته است. این نقطه در متون هلنیستی برای موضوعات بخت و معیشت به‌صورت نمادین بررسی می‌شد.</p><h2>دوازده خانهٔ تمام‌برجی</h2><div className="fal-house-grid">{chart.houses.map(h=><article className="fal-house" key={h.number}><span>{String(h.number).padStart(2,'0')}</span><div><h3>{h.sign}</h3><p>{houseMeanings[h.number-1]}</p></div></article>)}</div>
   <p className="fal-utc">لحظهٔ جهانی محاسبه‌شده: <bdi>{chart.utc}</bdi> · روز ژولیوسی: {chart.julianDay.toFixed(4)}</p>
  </section>}
  <section className="fal-houses"><div className="fal-section-label">راهنمای تاریخی</div><h2>خواندن این نقشه به روش سنتی</h2><p>در اخترشناسی هلنیستی، طالع و حاکم آن، جایگاه خورشید و ماه، کیفیت روزانه یا شبانهٔ نقشه، و خانه‌ها از عوامل مهم تفسیر بودند. سهم‌السعاده نیز یک نقطهٔ محاسباتی است، نه جرم آسمانی.</p><div className="fal-caveat">این ابزار آموزشی است. محاسبات مداری و ماه به‌صورت تقریبی انجام می‌شوند و جایگزین افمریس حرفه‌ای یا نرم‌افزار نجومی دقیق نیستند. تفسیرهای طالع‌بینی از نظر علمی برای تشخیص شخصیت یا پیش‌بینی آینده تأیید نشده‌اند. از این نتایج برای تصمیم‌های پزشکی، مالی یا مهم زندگی استفاده نکنید.</div></section>
  <footer className="fal-footer">پژوهش تاریخی و نمادشناسی · اخترشناسی هلنیستی · محاسبات تقریبی سمت کاربر</footer>
 </div>;
}
export const Route=createFileRoute('/falnameh')({head:()=>({meta:[{title:'طالع‌نامهٔ تاریخی | NOVA AI'},{name:'description',content:'محاسبهٔ آموزشی نقشهٔ تولد با روش‌های تقریبی اخترشناسی هلنیستی.'}]}),component:FalnamehPage});
