export const ABJAD: Record<string, number> = {
  ا:1,أ:1,إ:1,آ:1,ء:1,ب:2,ج:3,د:4,ه:5,ة:5,و:6,ؤ:6,ز:7,ح:8,ط:9,
  ي:10,ى:10,ی:10,ک:20,ك:20,ل:30,م:40,ن:50,س:60,ع:70,ف:80,ص:90,
  ق:100,ر:200,ش:300,ت:400,ث:500,خ:600,ذ:700,ض:800,ظ:900,غ:1000,
  پ:2,چ:3,ژ:7,گ:20
};
export type LetterValue={letter:string;value:number};
const normalize=(s:string)=>s.normalize('NFC').replace(/[\u064B-\u065F\u0670\u0640]/g,'').replace(/[يى]/g,'ی').replace(/ك/g,'ک');
export function abjadBreakdown(input:string):LetterValue[]{
  return Array.from(normalize(input)).filter(ch=>ABJAD[ch]!==undefined).map(letter=>({letter,value:ABJAD[letter]}));
}
export function abjadTotal(input:string):number{return abjadBreakdown(input).reduce((sum,item)=>sum+item.value,0);}
export function digitalRoot(n:number):number{return n===0?0:((n-1)%9)+1;}
export function abjadSaghir(input:string):number{return abjadBreakdown(input).reduce((sum,item)=>sum+digitalRoot(item.value),0);}
export function reducedSaghir(input:string):number{return digitalRoot(abjadSaghir(input));}
export type ElementName='آتش'|'هوا'|'آب'|'خاک';
const ELEMENTS:Record<string,ElementName>={
  ا:'آتش',ه:'آتش',ط:'آتش',م:'آتش',ف:'آتش',ش:'آتش',ذ:'آتش',
  ب:'هوا',و:'هوا',ی:'هوا',ن:'هوا',ص:'هوا',ت:'هوا',ض:'هوا',پ:'هوا',
  ج:'آب',ز:'آب',ک:'آب',س:'آب',ق:'آب',ث:'آب',ظ:'آب',چ:'آب',ژ:'آب',
  د:'خاک',ح:'خاک',ل:'خاک',ع:'خاک',ر:'خاک',خ:'خاک',غ:'خاک',گ:'خاک'
};
export function elementCounts(input:string){
  const counts:Record<ElementName,number>={آتش:0,هوا:0,آب:0,خاک:0};
  for(const {letter} of abjadBreakdown(input)){const key=normalize(letter)[0];const el=ELEMENTS[key]??ELEMENTS[letter];if(el)counts[el]++;}
  return counts;
}
export const ELEMENT_READINGS:Record<ElementName,string>={
  آتش:'در این نظام نمادین با گرمی، حرکت و آغازگری پیوند دارد.',
  هوا:'در این نظام نمادین با گفت‌وگو، اندیشه و جابه‌جایی همراه است.',
  آب:'در این نظام نمادین با انعطاف، دریافت و دگرگونی ارتباط دارد.',
  خاک:'در این نظام نمادین با ثبات، ساختار و پرورش پیوند داده می‌شود.'
};
const SIGN_NAMES=['حمل','ثور','جوزا','سرطان','اسد','سنبله','میزان','عقرب','قوس','جدی','دلو','حوت'];
export function nameBurj(total:number){const remainder=((total%12)+12)%12;return SIGN_NAMES[remainder===0?11:remainder-1];}
const readings:Record<number,{title:string;theme:string;reflection:string}>={
  1:{title:'آغاز و ابتکار',theme:'در خوانش نمادین، یک با شروع، استقلال و پیش‌قدم‌شدن همراه دانسته می‌شود.',reflection:'هدف را روشن کن و آغازهای کوچک را به برنامه‌ای پیوسته تبدیل کن.'},
  2:{title:'همراهی و توازن',theme:'دو نماد دوگانگی، همکاری و سنجیدن دو سوی یک موضوع است.',reflection:'در تصمیم‌ها دیدگاه‌های مختلف را بشنو و مرزهای شخصی را حفظ کن.'},
  3:{title:'بیان و آفرینش',theme:'سه در برخی سنت‌های عددی با گفتار، آموختن و آفرینندگی پیوند دارد.',reflection:'فکرهایت را بنویس و برای بیان ایده‌هایت راهی سازنده پیدا کن.'},
  4:{title:'ساختار و پایداری',theme:'چهار در خوانش نمادین نشانهٔ نظم، چارچوب و پایه‌گذاری است.',reflection:'کارهای بزرگ را به گام‌های روشن تقسیم کن و استمرار را جدی بگیر.'},
  5:{title:'دگرگونی و تجربه',theme:'پنج به‌صورت نمادین با حرکت، تجربه و تغییر ارتباط داده می‌شود.',reflection:'تغییر را با کنجکاوی بررسی کن و پیش از انتخاب مهم اطلاعات کافی جمع کن.'},
  6:{title:'پیوند و مسئولیت',theme:'شش در برخی تفسیرهای سنتی نماد پیوند، مراقبت و مسئولیت متقابل است.',reflection:'به رابطه‌های محترمانه و حمایت دوطرفه توجه کن.'},
  7:{title:'جست‌وجو و شناخت',theme:'هفت در سنت‌های عددی گوناگون با پژوهش و جست‌وجوی معنا همراه شده است.',reflection:'مطالعه کن و میان ادعا، شاهد و برداشت شخصی تفاوت بگذار.'},
  8:{title:'مدیریت و سامان',theme:'هشت در خوانش نمادین می‌تواند نشانهٔ سامان‌دادن منابع و پیگیری هدف باشد.',reflection:'زمان و منابع خود را آگاهانه مدیریت کن.'},
  9:{title:'جمع‌بندی و بخشندگی',theme:'نه در بعضی نظام‌های نمادین نشانهٔ پایان یک چرخه و جمع‌بندی است.',reflection:'از تجربه‌ها درس بگیر و برای مرحلهٔ بعد آماده شو.'}
};
export function interpretAbjad(total:number){return readings[digitalRoot(total)]??readings[1];}
