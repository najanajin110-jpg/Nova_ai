import { createFileRoute } from '@tanstack/react-router';
import './team.css';
import { askAdvisers } from '@/lib/adviser-api';
import { useEffect, useRef, useState } from 'react';
import { Mic, MicOff, Users, Send, Volume2, VolumeX, Sparkles, ShieldCheck, Globe2, MessageCircle, Radio, CircleStop } from 'lucide-react';

type Persona = { id: string; name: string; role: string; detail: string; tone: string; initials: string; accent: string; voiceHint: string };
const people: Persona[] = [
 { id:'sina', name:'سینا', role:'مشاور مالی', detail:'بودجه، پس‌انداز و مدیریت پول', tone:'آرام و دقیق', initials:'س', accent:'#43b9ee', voiceHint:'صدای مردانه آرام' },
 { id:'babak', name:'بابک', role:'تحلیلگر ارز و بازار', detail:'رمزارز، نمودار، خبر و ریسک بازار', tone:'قاطع و تحلیلگر', initials:'ب', accent:'#57d6a2', voiceHint:'صدای مردانه قاطع' },
 { id:'ali', name:'علی', role:'مشاور اقتصادی', detail:'اقتصاد کلان و هزینه‌های زندگی', tone:'متین و منطقی', initials:'ع', accent:'#a78bfa', voiceHint:'صدای مردانه متین' },
 { id:'arman', name:'آرمان', role:'متخصص انیمیشن', detail:'سناریو، ویدئو و شخصیت‌سازی', tone:'خلاق و پرانرژی', initials:'آ', accent:'#f5a65b', voiceHint:'صدای مردانه پرانرژی' },
 { id:'reza', name:'رضا', role:'مشاور آزاد', detail:'پرسش‌های عمومی و ایده‌پردازی', tone:'صمیمی و کنجکاو', initials:'ر', accent:'#f18aaa', voiceHint:'صدای مردانه صمیمی' },
];
function TeamPage() {
 const [active,setActive] = useState('sina');
 const [group,setGroup] = useState(false);
 const [listening,setListening] = useState(false);
 const [speaking,setSpeaking] = useState(false);
 const [loading,setLoading] = useState(false);
 const [message,setMessage] = useState('');
 const [transcript,setTranscript] = useState('');
 const [reply,setReply] = useState('سلام! من آماده‌ام. موضوعت رو بگو تا با نگاه تخصصی خودم بررسیش کنیم.');
 const [status,setStatus] = useState('آماده گفت‌وگو');
 const recognition = useRef<any>(null);
 const current = people.find(p=>p.id===active)!;
 useEffect(()=>()=>{ recognition.current?.stop(); window.speechSynthesis?.cancel(); },[]);
 const speak = (text:string, person:Persona) => {
   if (!('speechSynthesis' in window)) { setStatus('پخش گفتار در این مرورگر پشتیبانی نمی‌شود'); return; }
   window.speechSynthesis.cancel();
   const utterance = new SpeechSynthesisUtterance(text);
   utterance.lang='fa-IR'; utterance.rate=person.id==='babak'?1.02:0.94; utterance.pitch=person.id==='arman'?1.12:person.id==='ali'?0.88:1;
   const voices=window.speechSynthesis.getVoices();
   const fa=voices.find(v=>v.lang.toLowerCase().startsWith('fa'));
   if(fa) utterance.voice=fa;
   utterance.onstart=()=>setSpeaking(true); utterance.onend=()=>setSpeaking(false); utterance.onerror=()=>setSpeaking(false);
   window.speechSynthesis.speak(utterance);
 };
 const answer = async (raw:string, who=active, forceGroup?:boolean) => {
   const p=people.find(x=>x.id===who)!;
   const clean=raw.trim(); if(!clean || loading) return;
   setTranscript(clean); setMessage(''); setLoading(true);
   setStatus('در حال دریافت نظر مشاور…');
   try {
     const result = await askAdvisers({ mode: (forceGroup ?? group) ? 'group' : 'single', personaId: who as any, message: clean });
     if ('answers' in result) {
       const discussion = result.answers.map(a => `\n\n◆ ${a.name} — ${a.role}\n${a.text}`).join('');
       const full = `گزارش جلسه پنج‌نفره:${discussion}\n\nجمع‌بندی جلسه:\n${result.summary}`;
       setReply(full); setStatus('جلسه گروهی · پاسخ واقعی دریافت شد'); speak(result.summary, people[4]);
     } else {
       setReply(result.answer); setStatus(p.name+' · پاسخ هوش مصنوعی دریافت شد'); speak(result.answer,p);
     }
   } catch (error) {
     const reason = error instanceof Error ? error.message : 'خطای ناشناخته';
     setReply('اتصال برقرار نشد: '+reason);
     setStatus('سرویس هوش مصنوعی در دسترس نیست');
   } finally { setLoading(false); }
 };
 const startListening=()=>{
   const SR=(window as any).SpeechRecognition||(window as any).webkitSpeechRecognition;
   if(!SR){setStatus('تشخیص گفتار فارسی در این مرورگر در دسترس نیست؛ از تایپ استفاده کن.');return;}
   if(listening){recognition.current?.stop();setListening(false);setStatus('شنود متوقف شد');return;}
   const rec=new SR(); recognition.current=rec; rec.lang='fa-IR'; rec.continuous=true; rec.interimResults=true;
   rec.onresult=(event:any)=>{
     const text=Array.from(event.results).map((r:any)=>r[0]?.transcript||'').join(' ').trim(); setTranscript(text);
     const wantsGroup=/همه|پنج.?نفر|جلسه گروهی/.test(text);
     const found=people.find(p=>text.includes(p.name));
     if(wantsGroup){setGroup(true);setStatus('دعوت همه مشاورها به جلسه');}
     else if(found){setActive(found.id);setGroup(false);setStatus(found.name+' صدایت کرد');}
     if(event.results[event.results.length-1]?.isFinal){
       const chosen=found||people.find(p=>p.id===active)!;
       const prompt=text.replace(chosen.name,'').replace(/همه|پنج.?نفر|جلسه گروهی/g,'').replace(/^(سلام|لطفاً|بیا|یه لحظه)/,'').trim();
       if(prompt) answer(prompt,chosen.id,wantsGroup);
       else setReply('صدایم کردی؟ بگو چه چیزی را بررسی کنم.');
     }
   };
   rec.onerror=(e:any)=>setStatus('خطای میکروفون: '+e.error);
   rec.onend=()=>{setListening(false);};
   try{rec.start();setListening(true);setStatus('در حال شنیدن نام مشاورها · فقط داخل همین صفحه');}catch{setStatus('برای شروع شنود دوباره دکمه میکروفون را بزن');}
 };
 return <div className="team-page" dir="rtl">
  <section className="team-hero">
   <div><div className="team-kicker"><Sparkles size={15}/> NAGHI AI TEAM · شورای پنج‌نفره</div><h1>تیم مشاوران تو</h1><p>پنج دیدگاه مستقل؛ یک تصمیم آگاهانه‌تر.</p><div className="team-trust"><ShieldCheck size={15}/> مشاوره بی‌تعارف · مخالفت مستدل · بدون تأیید کورکورانه</div></div>
   <div className="team-orbit"><div className="team-orbit-ring"/><div className="team-orbit-core"><Users size={36}/><span>۵</span></div><i/><b/></div>
  </section>
  <div className="team-toolbar"><div><span className="team-live-dot"/> {status}</div><button className={listening?'team-listen active':'team-listen'} onClick={startListening}>{listening?<Mic size={17}/>:<MicOff size={17}/>} {listening?'توقف شنود':'شنود داخل برنامه'}</button></div>
  <section className="team-grid">{people.map(p=><button key={p.id} className={'persona-card '+(active===p.id&&!group?'chosen':'')} onClick={()=>{setActive(p.id);setGroup(false);setReply('سلام، من '+p.name+' هستم. موضوعت رو مطرح کن.');}} style={{'--persona':p.accent} as React.CSSProperties}>
   <div className="persona-head"><span className="persona-status"/><span>{p.tone}</span></div><div className="persona-portrait"><div className="portrait-aura"/><div className="portrait-neck"/><div className="portrait-body"/><div className="portrait-face"><div className="portrait-hair"/><i className="eye left"/><i className="eye right"/><i className="nose"/><i className="mouth"/></div><div className="portrait-light"/></div>
   <strong>{p.name}</strong><b>{p.role}</b><small>{p.detail}</small><span className="voice-tag"><Volume2 size={12}/> {p.voiceHint}</span>
  </button>)}</section>
  <section className="team-chat">
   <div className="team-chat-head"><div><span className="chat-icon"><MessageCircle size={18}/></span><div><strong>{group?'جلسه مشورتی پنج‌نفره':current.name+' · '+current.role}</strong><small>{group?'هر پنج نفر در یک میزگرد':'گفت‌وگوی اختصاصی با مشاور'}</small></div></div><button className={group?'group-toggle on':'group-toggle'} onClick={()=>{setGroup(!group);setReply(!group?'جلسه گروهی انتخاب شد. پرسشت را مطرح کن.':'به گفت‌وگوی اختصاصی برگشتی.');}}><Users size={16}/> {group?'حالت گروهی روشن':'دعوت همه به جلسه'}</button></div>
   <div className="chat-reply"><div className="reply-avatar" style={{'--persona':current.accent} as React.CSSProperties}>{group?'۵':current.initials}</div><div><b>{group?'دبیر جلسه':current.name}</b><p>{reply}</p></div></div>
   {transcript&&<div className="recognized"><span>آخرین گفتار تشخیص‌داده‌شده</span>{transcript}</div>}
   <form className="team-compose" onSubmit={e=>{e.preventDefault();answer(message);}}><input value={message} onChange={e=>setMessage(e.target.value)} placeholder={loading ? "در حال دریافت پاسخ…" : "موضوعت را بنویس یا با نام مشاور صدایش کن…"}/><button type="submit" disabled={!message.trim()||loading} aria-label="ارسال">{loading ? <span className="team-spinner"/> : <Send size={18}/>}</button></form>
   <div className="team-footnote"><Globe2 size={14}/> پاسخ‌ها از موتور هوش مصنوعی سرور دریافت می‌شوند؛ جست‌وجوی وب فقط در صورت پیکربندی سرویس فعال است. <span>نسخه متصل پس از تنظیم کلید</span></div>
  </section>
 </div>;
}
export const Route = createFileRoute('/team')({ head:()=>({meta:[{title:'تیم مشاوران | NOVA AI'},{name:'description',content:'پنج مشاور هوشمند مستقل در تیم ناجی'}]}), component:TeamPage });
