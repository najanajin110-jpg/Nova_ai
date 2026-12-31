const $ = (s, root=document) => root.querySelector(s);
const $$ = (s, root=document) => [...root.querySelectorAll(s)];
const fa = n => new Intl.NumberFormat('fa-IR').format(n);
const storage = { get(k,fallback){try{return JSON.parse(localStorage.getItem('echo-'+k)) ?? fallback}catch{return fallback}}, set(k,v){localStorage.setItem('echo-'+k,JSON.stringify(v))} };
let worlds=storage.get('worlds',[]);
let missions=storage.get('missions',[false,false,false]);
const tones={cyan:'#58e7ff',violet:'#9d7bff',pink:'#ff65d5'};
function renderWorlds(){
  const list=$('#worldList'); $('#worldCount').textContent=fa(worlds.length+1).padStart(2,'۰');
  if(!worlds.length){list.innerHTML='<div class="empty-state">هنوز جهانی نساخته‌ای؛ اولین جهان منتظر تولد است. ✧</div>';return}
  list.innerHTML=worlds.map(w=>`<article class="world-item"><b><i class="world-dot" style="background:${tones[w.tone]}"></i>${escapeHtml(w.name)}</b><small>${escapeHtml(w.mood)} · ${w.date}</small></article>`).join('');
}
function escapeHtml(s){return s.replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));}
function renderMissions(){
  $$('[data-mission]').forEach(el=>el.checked=!!missions[Number(el.dataset.mission)]);
  const done=missions.filter(Boolean).length;$('#progressLabel').textContent=`${fa(done)} از ۳ تکمیل‌شده`;
}
$('#worldForm').addEventListener('submit',e=>{
  e.preventDefault();const name=$('#worldName').value.trim();if(!name)return;
  const mood=$('input[name="mood"]:checked').value,tone=$('input[name="tone"]:checked').value;
  worlds.unshift({name,mood,tone,date:new Date().toLocaleDateString('fa-IR')});storage.set('worlds',worlds);missions[1]=true;storage.set('missions',missions);renderWorlds();renderMissions();
  $('#formNote').textContent='جهان «'+name+'» متولد شد و در آرشیو تو ذخیره شد ✦';$('#worldName').value='';
});
$$('[data-mission]').forEach(el=>el.addEventListener('change',()=>{missions[Number(el.dataset.mission)]=el.checked;storage.set('missions',missions);renderMissions()}));
$$('[data-scroll]').forEach(btn=>btn.addEventListener('click',()=>document.getElementById(btn.dataset.scroll).scrollIntoView({behavior:'smooth'})));
const modal=$('#guideModal');
function openGuide(){modal.classList.add('open');modal.setAttribute('aria-hidden','false');missions[2]=true;storage.set('missions',missions);renderMissions();$('#chatInput').focus()}
function closeGuide(){modal.classList.remove('open');modal.setAttribute('aria-hidden','true')}
$('#openGuide').addEventListener('click',openGuide);$('#profileBtn').addEventListener('click',openGuide);$('#closeGuide').addEventListener('click',closeGuide);
modal.addEventListener('click',e=>{if(e.target===modal)closeGuide()});
document.addEventListener('keydown',e=>{if(e.key==='Escape')closeGuide()});
const replies=['ایده جالبی است. برای شروع، یک قانون عجیب برای جهان تعریف کن؛ مثلاً زمان در آن به‌جای جلو رفتن، خاطره‌ها را دنبال می‌کند.','می‌توانی این دنیا را به سه بخش تقسیم کنی: یک مکان اسرارآمیز، یک پدیده غیرممکن و یک راز که هنوز کسی کشف نکرده است.','پیشنهاد من: یک جزیره شناور بساز که هر بار کسی واردش می‌شود، آسمان و قوانین فیزیکش تغییر می‌کند.','برای خاص‌تر شدن ایده، به ساکنان جهان یک توانایی منحصربه‌فرد بده؛ چیزی که در دنیای معمولی ممکن نیست.'];
$('#chatForm').addEventListener('submit',e=>{
  e.preventDefault();const input=$('#chatInput'),value=input.value.trim();if(!value)return;
  const log=$('#chatLog');const user=document.createElement('div');user.className='chat-bubble user';user.textContent=value;log.append(user);input.value='';
  const bot=document.createElement('div');bot.className='chat-bubble bot';bot.textContent=replies[Math.floor(Math.random()*replies.length)];setTimeout(()=>{log.append(bot);log.scrollTop=log.scrollHeight},350);log.scrollTop=log.scrollHeight;
});
renderWorlds();renderMissions();