export type PlanetPosition = { name: string; symbol: string; longitude: number; sign: string; degree: number; house: number };
export type NatalChart = { utc: string; julianDay: number; ascendant: number; ascendantSign: string; ascendantDegree: number; midheaven: number; isDayChart: boolean; fortune: number; fortuneSign: string; fortuneDegree: number; planets: PlanetPosition[]; houses: { number: number; sign: string }[]; };
const SIGNS = ['حمل','ثور','جوزا','سرطان','اسد','سنبله','میزان','عقرب','قوس','جدی','دلو','حوت'];
const RAD=Math.PI/180, DEG=180/Math.PI;
const norm=(x:number)=>((x%360)+360)%360;
const sind=(x:number)=>Math.sin(x*RAD), cosd=(x:number)=>Math.cos(x*RAD), tand=(x:number)=>Math.tan(x*RAD);
function kepler(M:number,e:number){let E=M+e*Math.sin(M)*(1+e*Math.cos(M));for(let i=0;i<8;i++)E-=(E-e*Math.sin(E)-M)/(1-e*Math.cos(E));return E;}
type Elements={N:number;i:number;w:number;a:number;e:number;M:number};
function orbital(body:string,d:number):Elements{
 const data:Record<string,[number,number,number,number,number,number]> = {
  earth:[0,0,282.9404+4.70935e-5*d,1,0.016709-1.151e-9*d,356.0470+0.9856002585*d],
  mercury:[48.3313+3.24587e-5*d,7.0047+5e-8*d,29.1241+1.01444e-5*d,0.387098,0.205635+5.59e-10*d,168.6562+4.0923344368*d],
  venus:[76.6799+2.46590e-5*d,3.3946+2.75e-8*d,54.8910+1.38374e-5*d,0.723330,0.006773-1.302e-9*d,48.0052+1.6021302244*d],
  mars:[49.5574+2.11081e-5*d,1.8497-1.78e-8*d,286.5016+2.92961e-5*d,1.523688,0.093405+2.516e-9*d,18.6021+0.5240207766*d],
  jupiter:[100.4542+2.76854e-5*d,1.3030-1.557e-7*d,273.8777+1.64505e-5*d,5.20256,0.048498+4.469e-9*d,19.8950+0.0830853001*d],
  saturn:[113.6634+2.38980e-5*d,2.4886-1.081e-7*d,339.3939+2.97661e-5*d,9.55475,0.055546-9.499e-9*d,316.9670+0.0334442282*d]
 };
 const v=data[body];if(!v)throw new Error('جرم آسمانی ناشناخته است.');return {N:norm(v[0]),i:v[1],w:norm(v[2]),a:v[3],e:v[4],M:norm(v[5])};
}
function heliocentric(el:Elements){const E=kepler(el.M*RAD,el.e), xv=el.a*(Math.cos(E)-el.e), yv=el.a*Math.sqrt(1-el.e*el.e)*Math.sin(E), v=Math.atan2(yv,xv)*DEG, r=Math.hypot(xv,yv), N=el.N*RAD,w=el.w*RAD,i=el.i*RAD, u=(v+el.w)*RAD;return {x:r*(Math.cos(N)*Math.cos(u)-Math.sin(N)*Math.sin(u)*Math.cos(i)),y:r*(Math.sin(N)*Math.cos(u)+Math.cos(N)*Math.sin(u)*Math.cos(i)),z:r*Math.sin(u)*Math.sin(i)};}
function longitude(x:number,y:number){return norm(Math.atan2(y,x)*DEG);}
function moonLongitude(d:number){
 const N=norm(125.1228-0.0529538083*d), i=5.1454, w=norm(318.0634+0.1643573223*d), a=60.2666, e=0.0549, M=norm(115.3654+13.0649929509*d);
 const E=kepler(M*RAD,e), xv=a*(Math.cos(E)-e), yv=a*Math.sqrt(1-e*e)*Math.sin(E), v=Math.atan2(yv,xv)*DEG, r=Math.hypot(xv,yv), u=(v+w)*RAD, n=N*RAD, inc=i*RAD;
 const x=r*(Math.cos(n)*Math.cos(u)-Math.sin(n)*Math.sin(u)*Math.cos(inc)), y=r*(Math.sin(n)*Math.cos(u)+Math.cos(n)*Math.sin(u)*Math.cos(inc));
 let lon=longitude(x,y);
 const Lm=norm(N+w+M), Ls=norm(282.9404+4.70935e-5*d+356.0470+0.9856002585*d), D=norm(Lm-Ls), F=norm(Lm-N);
 lon += -1.274*sind(M-2*D)+0.658*sind(2*D)-0.186*sind(356.0470+0.9856002585*d)-0.059*sind(2*M-2*D)-0.057*sind(M-2*D+356.0470+0.9856002585*d)+0.053*sind(M+2*D)+0.046*sind(2*D-356.0470-0.9856002585*d)+0.041*sind(M-356.0470-0.9856002585*d)-0.035*sind(D)-0.031*sind(M+356.0470+0.9856002585*d)-0.015*sind(2*F-2*D)+0.011*sind(M-4*D);
 return norm(lon);
}
function sunVector(d:number){return heliocentric(orbital('earth',d));}
function sunLongitude(d:number){const p=sunVector(d);return norm(longitude(p.x,p.y));}
function obliquity(jd:number){return 23.4393-3.563e-7*(jd-2451545);}
function raDec(lon:number,obl:number){const l=lon*RAD,e=obl*RAD;return {ra:norm(Math.atan2(Math.sin(l)*Math.cos(e),Math.cos(l))*DEG),dec:Math.asin(Math.sin(e)*Math.sin(l))*DEG};}
export function calculateHistoricalChart(date:string,time:string,offsetHours:number,latitude:number,longitudeEast:number):NatalChart{
 if(!/^\d{4}-\d{2}-\d{2}$/.test(date)||!/^\d{2}:\d{2}$/.test(time))throw new Error('تاریخ یا ساعت معتبر نیست.');
 const [year,month,day]=date.split('-').map(Number),[hour,minute]=time.split(':').map(Number);
 const local=new Date(Date.UTC(year,month-1,day,hour,minute));
 if(local.getUTCFullYear()!==year||local.getUTCMonth()!==month-1||local.getUTCDate()!==day||hour>23||minute>59)throw new Error('تاریخ یا ساعت معتبر نیست.');
 if(!Number.isFinite(offsetHours)||offsetHours < -12||offsetHours>14)throw new Error('اختلاف ساعت باید بین ۱۲- و ۱۴+ باشد.');
 if(!Number.isFinite(latitude)||!Number.isFinite(longitudeEast)||latitude < -90||latitude>90||longitudeEast < -180||longitudeEast>180)throw new Error('مختصات جغرافیایی خارج از محدوده است.');
 const utcMs=local.getTime()-offsetHours*3600000,jd=utcMs/86400000+2440587.5,d=jd-2451543.5;
 const sunGeo=sunVector(d), earth={x:-sunGeo.x,y:-sunGeo.y,z:-sunGeo.z}, sun=sunLongitude(d), obl=obliquity(jd);
 const bodies:[string,string,string,number][]=[['خورشید','☉','sun',sun],['ماه','☾','moon',moonLongitude(d)]];
 for(const [key,name,symbol] of [['mercury','عطارد','☿'],['venus','زهره','♀'],['mars','مریخ','♂'],['jupiter','مشتری','♃'],['saturn','زحل','♄']] as const){const p=heliocentric(orbital(key,d));bodies.push([name,symbol,key,longitude(p.x-earth.x,p.y-earth.y)]);}
 const T=(jd-2451545)/36525,gmst=norm(280.46061837+360.98564736629*(jd-2451545)+0.000387933*T*T-T*T*T/38710000),lst=norm(gmst+longitudeEast);
 const theta=lst*RAD,phi=latitude*RAD,eps=obl*RAD;
 const asc=norm(Math.atan2(-Math.cos(theta),Math.sin(eps)*Math.tan(phi)+Math.cos(eps)*Math.sin(theta))*DEG);
 const mc=norm(Math.atan2(Math.sin(theta),Math.cos(theta)*Math.cos(eps))*DEG);
 const sunEq=raDec(sun,obl),hour=norm(lst-sunEq.ra);const hourSigned=hour>180?hour-360:hour;
 const sinAlt=Math.sin(phi)*Math.sin(sunEq.dec*RAD)+Math.cos(phi)*Math.cos(sunEq.dec*RAD)*Math.cos(hourSigned*RAD);
 const isDay=sinAlt>0;
 const fortune=norm(asc+(isDay?moonLongitude(d)-sun:sun-moonLongitude(d)));
 const ascIndex=Math.floor(asc/30),houses=Array.from({length:12},(_,i)=>({number:i+1,sign:SIGNS[(ascIndex+i)%12]}));
 const planets=bodies.map(([name,symbol,,lon])=>({name,symbol,longitude:lon,sign:SIGNS[Math.floor(lon/30)],degree:lon%30,house:((Math.floor(lon/30)-ascIndex+12)%12)+1}));
 return {utc:new Date(utcMs).toISOString(),julianDay:jd,ascendant:asc,ascendantSign:SIGNS[ascIndex],ascendantDegree:asc%30,midheaven:mc,isDayChart:isDay,fortune,fortuneSign:SIGNS[Math.floor(fortune/30)],fortuneDegree:fortune%30,planets,houses};
}
export function formatDegree(value:number){const d=Math.floor(value),m=Math.floor((value-d)*60);return d+'° '+String(m).padStart(2,'0')+'′';}
