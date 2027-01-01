import { useMemo, useState, type FormEvent } from 'react';
import { createFileRoute } from '@tanstack/react-router';
import { abjadBreakdown, abjadTotal, abjadSaghir, reducedSaghir, elementCounts, ELEMENT_READINGS, nameBurj, interpretAbjad } from '@/lib/abjad-fal';
import './falnameh.css';

function FalnamehPage(){
 const [name,setName]=useState('');
 const [mother,setMother]=useState('');
 const [submitted,setSubmitted]=useState(false);
 const own=useMemo(()=>abjadBreakdown(name),[name]);
 const motherParts=useMemo(()=>abjadBreakdown(mother),[mother]);
 const ownTotal=abjadTotal(name), motherTotal=abjadTotal(mother);
 const combined=ownTotal+motherTotal;
 const reading=interpretAbjad(combined);
 const elements=elementCounts(name);
 const hasLetters=own.length>0;
 function submit(e:FormEvent<HTMLFormElement>){e.preventDefault();setSubmitted(true);}
 return <main className="abjad-page" dir="rtl">
  <header className="abjad-hero"><span>✧ دفتر حروف و اعداد در سنت‌های کهن ✧</span><h1>طالع‌نامهٔ ابجد</h1><p>ابجد کبیر و صغیر، طالع اسمی، طبایع چهارگانه و خوانش نمادین</p></header>
  <section className="abjad-intro"><h2>محاسبه بر پایهٔ نام</h2><p>نام را با املای رایج وارد کن. نام مادر اختیاری است. ابزار، جدول ابجد کبیر را محاسبه می‌کند و چند شیوهٔ عددی و نمادین را جداگانه نشان می‌دهد. این روش‌ها در نسخه‌ها و سنت‌های تاریخی یکسان نیستند؛ نتیجه را به‌عنوان میراث فرهنگی و تأمل نمادین بخوان، نه حکم قطعی سرنوشت.</p></section>
  <section className="abjad-panel"><form onSubmit={submit}>
   <label>نام مورد بررسی<input value={name} onChange={e=>{setName(e.target.value);setSubmitted(false);}} placeholder="مثلاً: علی" required /></label>
   <label>نام مادر (اختیاری)<input value={mother} onChange={e=>{setMother(e.target.value);setSubmitted(false);}} placeholder="در صورت تمایل" /></label>
   <button type="submit">گشودن طالع ابجد <span>←</span></button>
  </form><p className="abjad-privacy">اطلاعات فقط در همین صفحه پردازش می‌شوند؛ نام‌ها به سرور ارسال یا ذخیره نمی‌شوند.</p></section>
  {submitted&&<section className="abjad-results" aria-live="polite">
   {!hasLetters?<p className="abjad-error">برای این نام حرف قابل محاسبه‌ای پیدا نشد؛ املای دیگری وارد کن.</p>:<>
    <div className="abjad-result-head"><span>نتیجهٔ محاسبه</span><h2>{name.trim()}</h2><p>روش اصلی: ابجد کبیر، با ارزش‌های استاندارد حروف عربی و معادل‌های رایج فارسی</p></div>
    <div className="abjad-stats">
     <article><small>ابجد کبیر نام</small><strong>{ownTotal.toLocaleString('fa-IR')}</strong></article>
     <article><small>ابجد صغیر نام</small><strong>{abjadSaghir(name).toLocaleString('fa-IR')}</strong></article>
     <article><small>ریشهٔ رقمی</small><strong>{reducedSaghir(name).toLocaleString('fa-IR')}</strong></article>
     <article><small>طالع اسمی در یک تقسیم‌بندی ۱۲گانه</small><strong>{nameBurj(ownTotal)}</strong></article>
    </div>
    <div className="abjad-card"><h3>جدول ارزش حروف نام</h3><div className="abjad-letter-grid">{own.map((x,i)=><div key={i}><b>{x.letter}</b><span>{x.value.toLocaleString('fa-IR')}</span></div>)}</div><p className="abjad-equation">{own.map(x=>x.value).join(' + ')} = <b>{ownTotal.toLocaleString('fa-IR')}</b></p></div>
    {mother.trim()&&<div className="abjad-card"><h3>محاسبهٔ نام مادر و جمع دو نام</h3><p>ابجد نام مادر: <b>{motherTotal.toLocaleString('fa-IR')}</b></p><p>حروف قابل محاسبه: {motherParts.map(x=>x.letter+' ('+x.value+')').join('، ')||'یافت نشد'}</p><p>جمع دو نام: <b>{combined.toLocaleString('fa-IR')}</b></p><p>طالع اسمی بر اساس این جمع: <b>{nameBurj(combined)}</b></p><small>ترکیب نام و نام مادر در برخی دستورهای عامیانه و متأخر دیده می‌شود؛ قاعده‌ای همگانی یا مورد توافق همهٔ منابع نیست.</small></div>}
    <div className="abjad-reading"><div className="abjad-kicker">خوانش عددی نمادین · عدد {combined.toLocaleString('fa-IR')}</div><h2>{reading.title}</h2><p>{reading.theme}</p><p>{reading.reflection}</p><small>این متن برداشت نمادین امروزی از عدد ریشه‌ای است، نه نقل قول از یک کتاب کهن.</small></div>
    <div className="abjad-card"><h3>طبایع چهارگانهٔ حروف نام</h3><p className="abjad-muted">بر پایهٔ یک دسته‌بندی رایج و متأخرِ نسبت‌دادن حروف به عناصر؛ در نسخه‌ها و مکاتب دیگر ممکن است متفاوت باشد.</p><div className="abjad-elements">{(['آتش','هوا','آب','خاک'] as const).map(el=><article key={el}><b>{el}</b><strong>{elements[el].toLocaleString('fa-IR')}</strong><p>{ELEMENT_READINGS[el]}</p></article>)}</div></div>
   </>}
  </section>}
  <section className="abjad-guide"><h2>روش‌ها و پیشینه</h2><div className="abjad-grid">
   <article><b>ابجد کبیر</b><p>ترتیب عددی «اَبجَد هَوَّز حُطّی...»؛ هر حرف مقدار مشخصی دارد و جمع حروف، عدد اسم را می‌دهد.</p></article>
   <article><b>ابجد صغیر</b><p>در این ابزار، مقدار هر حرف به چرخهٔ ۱ تا ۹ فروکاسته و سپس جمع می‌شود. این فقط یکی از قراردادهای رایج محاسبه است.</p></article>
   <article><b>طالع اسمی ۱۲گانه</b><p>باقی‌ماندهٔ عدد بر ۱۲ به یکی از نام‌های برج‌ها نگاشت می‌شود. این نگاشت یک قرارداد تفسیری است، نه روش نجومی.</p></article>
  </div>
  <div className="abjad-sources"><h3>متون و سنت‌های مرتبط برای مطالعه</h3><ul><li><b>مقدمهٔ ابن‌خلدون</b> — بحثی انتقادی دربارهٔ علوم سحر، طلسمات و اسرار حروف؛ برای شناخت نگاه تاریخی و نقد آن.</li><li><b>شمس‌المعارف</b> — متن مشهور منسوب به احمد بن علی بونی؛ نسخه‌ها و انتساب بخش‌های مختلف آن محل بحث پژوهشی است.</li><li><b>رسائل اخوان‌الصفا</b> — برای زمینهٔ تاریخیِ پیوند اندیشهٔ عددی، هندسه و فلسفه در جهان اسلام.</li></ul><p>این صفحه از این آثار نقل قول یا دستورالعمل عملی استخراج نمی‌کند؛ نام آن‌ها برای معرفی زمینهٔ مطالعاتی است. انتساب و تاریخ‌گذاری آثار علوم حروف را باید موردبه‌مورد سنجید.</p></div>
  <div className="abjad-note"><b>دربارهٔ «سرنوشت»</b><p>متون علوم حروف و جفر در دوره‌های مختلف ادعاها و روش‌های گوناگونی داشته‌اند، اما محاسبهٔ اسم نمی‌تواند آیندهٔ واقعی، ازدواج، عمر، بیماری یا بخت قطعی کسی را تعیین کند. این ابزار برای آشنایی با تاریخ نمادها و محاسبات است؛ تصمیم‌های مهم را بر پایهٔ شواهد واقعی بگیر.</p></div></section>
  <footer className="abjad-footer">NOVA AI · دفتر پژوهش نمادشناسی حروف و اعداد</footer>
 </main>;
}
export const Route=createFileRoute('/falnameh')({head:()=>({meta:[{title:'طالع‌نامهٔ ابجد | NOVA AI'},{name:'description',content:'محاسبهٔ ابجد کبیر و صغیر، طالع اسمی و طبایع حروف.'}]}),component:FalnamehPage});
