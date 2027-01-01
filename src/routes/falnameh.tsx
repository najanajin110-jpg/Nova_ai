import { useMemo, useState, type FormEvent } from 'react';
import { createFileRoute } from '@tanstack/react-router';
import { abjadBreakdown, abjadTotal, interpretAbjad } from '@/lib/abjad-fal';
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
 const hasLetters=own.length>0;
 function submit(e:FormEvent<HTMLFormElement>){e.preventDefault();setSubmitted(true);}
 return <main className="abjad-page" dir="rtl">
  <header className="abjad-hero"><span>✧ دفتر حروف و اعداد در سنت‌های کهن ✧</span><h1>طالع‌نامهٔ ابجد</h1><p>محاسبهٔ ابجد کبیر و خوانش نمادین نام بر پایهٔ سنت حروف و اعداد</p></header>
  <section className="abjad-intro"><h2>از نام تا عدد</h2><p>در این بخش، ارزش عددی حروف فارسی و عربی با جدول ابجد کبیر محاسبه می‌شود. سپس جمع اعداد و ریشهٔ رقمی آن، به‌عنوان یک خوانش نمادین و فرهنگی توضیح داده می‌شود؛ نه حکم قطعی دربارهٔ سرنوشت.</p></section>
  <section className="abjad-panel">
   <form onSubmit={submit}>
    <label>نام کوچک یا نامی که می‌خواهی بررسی شود<input value={name} onChange={e=>{setName(e.target.value);setSubmitted(false);}} placeholder="نام را بنویس" required /></label>
    <label>نام مادر (اختیاری)<input value={mother} onChange={e=>{setMother(e.target.value);setSubmitted(false);}} placeholder="در صورت تمایل" /></label>
    <button type="submit">محاسبهٔ طالع ابجد <span>←</span></button>
   </form>
   <p className="abjad-privacy">نام‌ها فقط در همین صفحه محاسبه می‌شوند و به سرور ارسال یا ذخیره نمی‌شوند. واردکردن نام مادر ضروری نیست.</p>
  </section>
  {submitted&&<section className="abjad-results" aria-live="polite">
   {!hasLetters?<p className="abjad-error">برای این نام حرف قابل محاسبه‌ای پیدا نشد؛ املای دیگری وارد کن.</p>:<>
    <div className="abjad-number"><small>عدد ابجد نام</small><strong>{ownTotal.toLocaleString('fa-IR')}</strong><span>{own.map(x=>x.letter+'='+x.value.toLocaleString('fa-IR')).join(' · ')}</span></div>
    {mother.trim()&&<div className="abjad-number"><small>عدد ابجد نام مادر</small><strong>{motherTotal.toLocaleString('fa-IR')}</strong><span>{motherParts.map(x=>x.letter+'='+x.value.toLocaleString('fa-IR')).join(' · ')||'حرف قابل محاسبه‌ای یافت نشد'}</span></div>}
    <div className="abjad-reading"><div className="abjad-kicker">خوانش نمادین عدد {combined.toLocaleString('fa-IR')}</div><h2>{reading.title}</h2><p>{reading.theme}</p><p>{reading.reflection}</p></div>
    <div className="abjad-detail"><h2>جمع‌بندی محاسبه</h2><p>عدد نهایی: <b>{combined.toLocaleString('fa-IR')}</b></p><p>ریشهٔ رقمی: <b>{(combined?((combined-1)%9)+1:0).toLocaleString('fa-IR')}</b></p><p>این روش، یکی از شیوه‌های ساده‌سازی عدد در خوانش‌های معاصر است؛ همهٔ متون تاریخی از یک روش واحد پیروی نمی‌کنند.</p></div>
   </>}
  </section>}
  <section className="abjad-guide"><h2>چه چیزهایی در این بخش هست؟</h2><div className="abjad-grid"><article><b>ابجد کبیر</b><p>ارزش عددی هر حرف و جمع کل نام.</p></article><article><b>خوانش عددی</b><p>تعبیر نمادین عدد به‌عنوان موضوعی برای تأمل، نه پیش‌گویی.</p></article><article><b>روش و اختلاف روایت‌ها</b><p>توضیح تفاوت جدول‌ها و شیوه‌های محاسبه در سنت‌های مختلف.</p></article></div><div className="abjad-note"><b>یادداشت تاریخی و ایمنی</b><p>علم حروف و اوفاق در تاریخ فرهنگ اسلامی و فارسی مجموعه‌ای متنوع از باورها و روش‌ها بوده است؛ انتساب برخی کتاب‌های مشهور این حوزه محل اختلاف پژوهشگران است. این ابزار ادعای کشف غیب، تضمین بخت، تشخیص آینده یا اثرگذاری طلسم ندارد. برای تصمیم‌های واقعی زندگی به شواهد و گفت‌وگو با افراد قابل اعتماد تکیه کن.</p></div></section>
  <footer className="abjad-footer">NOVA AI · پژوهش نمادشناسی حروف و اعداد</footer>
 </main>;
}
export const Route=createFileRoute('/falnameh')({head:()=>({meta:[{title:'طالع‌نامهٔ ابجد | NOVA AI'},{name:'description',content:'محاسبهٔ ابجد کبیر و خوانش نمادین سنتی نام.'}]}),component:FalnamehPage});
