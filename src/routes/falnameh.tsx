import { useState, type FormEvent } from 'react';
import { createFileRoute } from '@tanstack/react-router';
import './falnameh.css';

type Sign = { name: string; symbol: string; start: number; end: number; theme: string; reading: string };
const signs: Sign[] = [
  { name: 'حمل', symbol: '♈', start: 321, end: 419, theme: 'آغاز و ابتکار', reading: 'در خوانش نمادین سنتی، حمل با آغازگری، صراحت و حرکت پیوند دارد. این توصیف تصویری فرهنگی از یک نماد است، نه سنجش شخصیت.' },
  { name: 'ثور', symbol: '♉', start: 420, end: 520, theme: 'ثبات و داشته‌ها', reading: 'ثور در زبان نمادین با پایداری، منابع و توجه به امور ملموس همراه دانسته می‌شد.' },
  { name: 'جوزا', symbol: '♊', start: 521, end: 620, theme: 'گفت‌وگو و یادگیری', reading: 'جوزا نماد ارتباط، رفت‌وآمد و گردآوری دانسته‌هاست؛ برداشتی نمادین از تقسیم‌بندی‌های نجومی باستان.' },
  { name: 'سرطان', symbol: '♋', start: 621, end: 722, theme: 'خانه و پیوندها', reading: 'سرطان در سنت‌های تفسیری با خانه، ریشه‌ها و مراقبت پیوند داده می‌شود.' },
  { name: 'اسد', symbol: '♌', start: 723, end: 822, theme: 'نمایان‌شدن و آفرینش', reading: 'اسد نماد شکوه، آفرینش و دیده‌شدن است؛ معنایی که در متون نمادین باستانی به خورشید نزدیک می‌شود.' },
  { name: 'سنبله', symbol: '♍', start: 823, end: 922, theme: 'مهارت و سامان‌دهی', reading: 'سنبله با نظم، جزئیات و مهارت‌های روزمره پیوند نمادین دارد.' },
  { name: 'میزان', symbol: '♎', start: 923, end: 1022, theme: 'توازن و دادوستد', reading: 'میزان در سنت نمادین با سنجش، توافق و رابطه‌های متقابل همراه است.' },
  { name: 'عقرب', symbol: '♏', start: 1023, end: 1121, theme: 'دگرگونی و ژرفا', reading: 'عقرب نماد ژرف‌نگری، دگرگونی و امور پنهان دانسته می‌شد؛ نه نشانه‌ای قطعی از سرنوشت.' },
  { name: 'قوس', symbol: '♐', start: 1122, end: 1221, theme: 'جست‌وجو و معنا', reading: 'قوس در زبان نمادین با سفر، آموزش و جست‌وجوی معنا ارتباط دارد.' },
  { name: 'جدی', symbol: '♑', start: 1222, end: 119, theme: 'ساختار و مسئولیت', reading: 'جدی با ساختار، زمان و مسئولیت پیوند داده می‌شود؛ برداشتی تاریخی و نمادین.' },
  { name: 'دلو', symbol: '♒', start: 120, end: 218, theme: 'جمع و اندیشه', reading: 'دلو نماد اجتماع، اندیشه و نظم‌های جمعی است. تعبیرهای آن میان دوره‌های تاریخی تفاوت داشته‌اند.' },
  { name: 'حوت', symbol: '♓', start: 219, end: 320, theme: 'تخیل و همدلی', reading: 'حوت در سنت نمادین با تخیل، دریافت‌پذیری و مرزهای سیال پیوند دارد.' },
];
const houses = [
  ['خانهٔ یکم', 'بدن، حضور و شیوهٔ آغازکردن'], ['خانهٔ دوم', 'دارایی‌ها، منابع و پشتیبانی'],
  ['خانهٔ سوم', 'خواهران و برادران، آموزش و رفت‌وآمد'], ['خانهٔ چهارم', 'خانه، خانواده و ریشه‌ها'],
  ['خانهٔ پنجم', 'فرزندان، آفرینش و لذت'], ['خانهٔ ششم', 'کار روزمره، خدمت و دشواری‌ها'],
  ['خانهٔ هفتم', 'ازدواج، پیمان‌ها و همراهان'], ['خانهٔ هشتم', 'دارایی‌های مشترک و میراث'],
  ['خانهٔ نهم', 'سفر دور، دانش و آیین‌ها'], ['خانهٔ دهم', 'جایگاه اجتماعی و پیشه'],
  ['خانهٔ یازدهم', 'دوستان، پشتیبانان و امیدها'], ['خانهٔ دوازدهم', 'انزوا، محدودیت‌ها و امور پنهان'],
];
function getSign(date: string): Sign | undefined {
  if (!date) return undefined;
  const [, monthText, dayText] = date.split('-');
  const key = Number(monthText) * 100 + Number(dayText);
  return signs.find((sign) => sign.start <= sign.end ? key >= sign.start && key <= sign.end : key >= sign.start || key <= sign.end);
}
function FalnamehPage() {
  const [birthDate, setBirthDate] = useState('');
  const [birthTime, setBirthTime] = useState('');
  const [place, setPlace] = useState('');
  const [result, setResult] = useState<Sign | null>(null);
  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const sign = getSign(birthDate);
    if (sign) setResult(sign);
  }
  return (
    <div className="fal-page" dir="rtl">
      <header className="fal-hero">
        <div className="fal-kicker"><span>✦</span> دفتر پژوهش‌های نجومی باستان</div>
        <h1>طالع‌نامهٔ تاریخی</h1>
        <p>نگاهی آموزشی به نمادهای اخترشناسی هلنیستی و سنت منسوب به دوروتئوس صیدونی</p>
        <div className="fal-rule"><span>✧</span></div>
      </header>
      <section className="fal-intro">
        <div className="fal-intro-mark">☼</div>
        <div><h2>از آسمان تا متن‌های کهن</h2>
          <p>در این تجربه، بخشی از زبان نمادین اخترشناسی باستان را مرور می‌کنید. تاریخ تولد فقط برای نمایش نماد خورشیدی به‌کار می‌رود؛ این نسخه هنوز محاسبهٔ دقیق موقعیت سیارات، طالع یا خانه‌ها را انجام نمی‌دهد.</p>
        </div>
      </section>
      <div className="fal-layout">
        <section className="fal-card fal-form-card">
          <div className="fal-section-label">۱ — اطلاعات تولد</div><h2>مشخصات را وارد کنید</h2>
          <form onSubmit={submit}>
            <label htmlFor="fal-date">تاریخ تولد</label>
            <input id="fal-date" type="date" value={birthDate} onChange={(event) => { setBirthDate(event.target.value); setResult(null); }} required />
            <label htmlFor="fal-time">ساعت تولد <span>(اختیاری)</span></label>
            <input id="fal-time" type="time" value={birthTime} onChange={(event) => setBirthTime(event.target.value)} />
            <label htmlFor="fal-place">شهر و کشور محل تولد <span>(اختیاری)</span></label>
            <input id="fal-place" type="text" value={place} onChange={(event) => setPlace(event.target.value)} placeholder="مثلاً تبریز، ایران" />
            <button type="submit" className="fal-submit">نمایش خوانش نمادین <span>←</span></button>
          </form>
          <p className="fal-private">اطلاعات واردشده فقط در همین نشست مرورگر استفاده می‌شود و در این نسخه ذخیره یا ارسال نمی‌شود.</p>
        </section>
        <section className="fal-card fal-wheel-card">
          <div className="fal-section-label">۲ — دایرهٔ منطقةالبروج</div>
          <div className="fal-wheel" aria-label="نمای نمادین دوازده برج">
            <div className="fal-wheel-inner"><span className="fal-wheel-star">✦</span><strong>۱۲</strong><small>برج</small><span className="fal-wheel-star second">✧</span></div>
            {signs.map((sign, index) => <span key={sign.name} className="fal-zodiac" style={{ '--i': index } as React.CSSProperties} title={sign.name}><b>{sign.symbol}</b><small>{sign.name}</small></span>)}
          </div>
          <p className="fal-wheel-note">نمای آموزشی دوازده برج؛ نه نقشهٔ واقعی آسمان در لحظهٔ تولد.</p>
        </section>
      </div>
      {result && <section className="fal-result" aria-live="polite">
        <div className="fal-section-label">۳ — نتیجهٔ نمادین</div>
        <div className="fal-result-head"><div className="fal-sign-symbol">{result.symbol}</div>
          <div><span>نماد خورشیدی بر اساس تاریخ واردشده</span><h2>برج {result.name}</h2><p>{result.theme}</p></div>
        </div>
        <p className="fal-reading">{result.reading}</p>
        <div className="fal-caveat">این نتیجه صرفاً بازخوانی یک سنت تاریخی است؛ طالع‌بینی پشتوانهٔ علمی برای تشخیص شخصیت یا پیش‌بینی آینده ندارد.</div>
        {(birthTime || place) && <p className="fal-extra">اطلاعات تکمیلی ثبت‌شده در این نشست: {birthTime ? 'ساعت ' + birthTime : 'ساعت وارد نشده'}{place ? '، ' + place : ''}. برای محاسبهٔ طالع و خانه‌ها به داده‌های نجومی و مختصات دقیق نیاز است؛ این نسخه آن‌ها را محاسبه نمی‌کند.</p>}
      </section>}
      <section className="fal-houses">
        <div className="fal-section-label">واژه‌نامهٔ کوتاه</div><h2>دوازده خانه در سنت هلنیستی</h2>
        <p>خانه‌ها بخش‌هایی از نقشهٔ تولد در نظام‌های تاریخی اخترشناسی‌اند. فهرست زیر فقط موضوع کلی هر خانه را معرفی می‌کند و خانهٔ شخصی شما را تعیین نمی‌کند.</p>
        <div className="fal-house-grid">{houses.map(([name, description], index) => <article className="fal-house" key={name}><span>{String(index + 1).padStart(2, '0')}</span><div><h3>{name}</h3><p>{description}</p></div></article>)}</div>
      </section>
      <footer className="fal-footer">پژوهش تاریخی و نمادشناسی · دوروتئوس صیدونی و اخترشناسی هلنیستی</footer>
    </div>
  );
}
export const Route = createFileRoute('/falnameh')({
  head: () => ({ meta: [{ title: 'طالع‌نامهٔ تاریخی | NOVA AI' }, { name: 'description', content: 'مروری آموزشی بر نمادهای اخترشناسی هلنیستی و سنت دوروتئوس صیدونی.' }] }),
  component: FalnamehPage,
});
