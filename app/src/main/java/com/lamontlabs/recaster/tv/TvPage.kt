package com.lamontlabs.recaster.tv

/** Original vector art and animation, served entirely from the owner's phone. */
internal const val TV_PAGE = """<!doctype html>
<html lang="en">
<head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>ReCaster · Spell Theatre</title>
<style>
*{box-sizing:border-box}html,body{margin:0;width:100%;height:100%;background:#0c0714;color:#f7e8cb;font-family:Georgia,serif}
body{overflow:hidden}main,svg{height:100%;width:100%;position:absolute;inset:0}
svg{display:none}.fireplace #fire,.storm #rain,.patronus #spirit{display:block}
main{background:radial-gradient(ellipse at 50% 50%,#321944,#0c0714 70%)}
header{position:absolute;z-index:2;top:5%;left:6%;letter-spacing:.22em;text-transform:uppercase;font-size:clamp(14px,2vw,30px);color:#e5c27b}
footer{position:absolute;z-index:2;bottom:6%;left:6%;right:6%;text-shadow:0 1px 10px black}
h1{font-size:clamp(32px,6vw,110px);font-weight:normal;margin:0 0 .12em}
p{font-size:clamp(16px,2vw,31px);margin:0}.sub{color:#dbc8e9}
button{position:absolute;z-index:4;top:5%;right:6%;padding:.55em .95em;color:#f7e8cb;background:#160e26;border:1px solid #987548;border-radius:10px;font:inherit}
button:focus-visible{outline:3px solid #fff}
.embers{animation:rise 2.8s ease-out infinite;transform-origin:500px 510px}
.flame{animation:flame 1.8s ease-in-out infinite alternate;transform-origin:510px 530px}
.rainfall{animation:fall .88s linear infinite}.cloud{animation:drift 14s ease-in-out infinite alternate}
.bolt{animation:thunder 5s linear infinite}
.guardian{animation:appear 1.5s ease-out both}
.orbit{animation:pulse 3.4s ease-in-out infinite alternate;transform-origin:500px 310px}
@keyframes rise{0%{opacity:.1;transform:translateY(40px)}60%{opacity:.9}100%{opacity:0;transform:translateY(-155px)}}
@keyframes flame{to{transform:scale(.91,1.08);opacity:.82}}
@keyframes fall{from{transform:translate(42px,-100px)}to{transform:translate(-42px,100px)}}
@keyframes drift{to{transform:translateX(75px)}}
@keyframes thunder{0%,60%,100%{opacity:.08}64%{opacity:.72}72%{opacity:.12}}
@keyframes appear{from{opacity:0;transform:translateY(25px)}to{opacity:1;transform:translateY(0)}}
@keyframes pulse{to{opacity:.4;transform:scale(1.13)}}
@media(prefers-reduced-motion:reduce){*{animation:none!important}}
</style></head>
<body>
<main id="theatre">
<header>ReCaster · Spell Theatre</header>
<button id="full" type="button">Fullscreen</button>
<svg id="fire" viewBox="0 0 1000 620" preserveAspectRatio="xMidYMid slice" aria-hidden="true">
 <defs>
  <radialGradient id="warm"><stop stop-color="#682b1b"/><stop offset="1" stop-color="#150a15"/></radialGradient>
  <linearGradient id="coals" x2=".25" y2="1"><stop stop-color="#601d20"/><stop offset="1" stop-color="#1c0b17"/></linearGradient>
  <linearGradient id="spark" x2="0" y2="1"><stop stop-color="#d34b36"/><stop offset="1" stop-color="#f8b450"/></linearGradient>
 </defs>
 <rect width="1000" height="620" fill="url(#warm)"/>
 <path d="M245 520V292a255 170 0 0 1 510 0v228Z" fill="#38212d" stroke="#694146" stroke-width="27"/>
 <path d="M297 530V316a203 147 0 0 1 406 0v214Z" fill="#1c0c17"/>
 <path d="M235 541h530v35H235Z" fill="#29151e" />
 <path d="M328 534l86-41 104 23 79-20 63 38Z" fill="url(#coals)"/>
 <g class="flame" fill="url(#spark)">
  <path d="M368 516C323 447 421 376 410 322c72 41 28 91 68 114 4-103 83-114 73-218 86 106 10 146 36 192 24-6 41-38 54-68 28 68 51 123-34 177Z"/>
  <path d="M433 525c-12-59 43-67 65-112 14 34 10 60 22 67 63-75 37-102 66-136 39 79 49 122 2 181Z" fill="#ffe7a3"/>
 </g>
 <g class="embers" fill="#f8c267"><circle cx="389" cy="417" r="3"/><circle cx="434" cy="472" r="4"/><circle cx="473" cy="402" r="3"/><circle cx="519" cy="454" r="4"/><circle cx="551" cy="416" r="3"/><circle cx="611" cy="439" r="4"/></g>
</svg>
<svg id="rain" viewBox="0 0 1000 620" preserveAspectRatio="xMidYMid slice" aria-hidden="true">
 <defs><linearGradient id="sky" x2="0" y2="1"><stop stop-color="#162033"/><stop offset="1" stop-color="#263454"/></linearGradient>
 <pattern id="drops" width="65" height="70" patternUnits="userSpaceOnUse"><path d="M48 12l-14 32M9 43l-9 21" stroke="#b4d6fc" stroke-opacity=".67" stroke-width="3"/></pattern></defs>
 <rect width="1000" height="620" fill="url(#sky)"/>
 <g class="cloud" fill="#121727"><path d="M-150 113Q-15 4 163 100Q239-40 410 66Q534 26 672 126Q833 43 1019 113L1089 271L-150 247Z" />
 <path d="M-150 206Q-13 119 126 203Q277 93 447 210Q579 117 719 210Q901 98 1044 207V300H-150Z" fill="#202843"/></g>
 <path d="M556 105l-95 174h71l-109 175 196-213h-91l71-136Z" class="bolt" fill="#b8d5ff"/>
 <rect x="-90" y="-130" width="1180" height="880" class="rainfall" fill="url(#drops)" opacity=".6"/>
 <path d="M0 531l136-58 104 22 178-57 140 56 190-56 252 40v142H0Z" fill="#0b1221"/>
</svg>
<svg id="spirit" viewBox="0 0 1000 620" preserveAspectRatio="xMidYMid slice" aria-hidden="true">
 <defs><radialGradient id="mist"><stop stop-color="#294086"/><stop offset=".62" stop-color="#191841"/><stop offset="1" stop-color="#0b0c1f"/></radialGradient>
 <radialGradient id="glow"><stop stop-color="#caecff" stop-opacity=".75"/><stop offset="1" stop-color="#a0bcff" stop-opacity="0"/></radialGradient></defs>
 <rect width="1000" height="620" fill="url(#mist)"/><circle cx="500" cy="310" r="202" fill="url(#glow)"/>
 <g class="orbit" fill="none" stroke="#9cd9fd" stroke-opacity=".65"><circle cx="500" cy="310" r="196" stroke-dasharray="3 16"/><ellipse cx="500" cy="310" rx="264" ry="96" transform="rotate(-26 500 310)"/><ellipse cx="500" cy="310" rx="264" ry="96" transform="rotate(26 500 310)"/></g>
 <g class="guardian" fill="#d9f5ff" stroke="#f2fcff" stroke-width="2" stroke-linejoin="round">
  <path id="form" d="M500 151l31 107 106 52-106 41-31 112-31-112-106-41 106-52Z"/>
 </g>
 <g fill="#e6f4ff"><circle cx="240" cy="255" r="3"/><circle cx="735" cy="235" r="4"/><circle cx="659" cy="386" r="5"/><circle cx="363" cy="205" r="4"/><circle cx="348" cy="404" r="4"/></g>
</svg>
<footer aria-live="polite">
 <h1 id="title">Waiting for a spell</h1><p class="sub" id="caption">Open this private URL from ReCaster on your TV browser.</p>
</footer>
</main>
<script>
(function(){
 var key=location.hash.slice(1), main=document.getElementById('theatre'), title=document.getElementById('title'), cap=document.getElementById('caption'), full=document.getElementById('full'), form=document.getElementById('form');
 var seen=-1, errors=0, hide;
 var styles={fireplace:'Incendio',storm:'Meteolojinx',patronus:'Expecto Patronum'}, paths={
   spirit:'M500 151l31 107 106 52-106 41-31 112-31-112-106-41 106-52Z',
   deer:'M342 400l45-72 110-19 55-55 11-45-28-36 19-9 22 28 14-34 16 7-12 44 31 37-33 46-31 14-25 50 28 72h-20l-35-63-62 3-19 61h-19l12-74-27 13-31 57h-21l34-70Z',
   bird:'M499 315Q417 229 300 215l41 59-20 18 70 17-13 25 80 14 42 60 40-60 82-14-13-25 70-17-20-18 41-59Q583 229 501 315Z',
   fourLegs:'M329 358q33 5 58-56l114 1 42-56-4-49 47 29 21-20 20 48 44 37-43 35-50 6-25 43 41 45h-30l-38-37-65-7-40 45h-28l38-65-36-8-72 15Z',
   rabbit:'M343 414q-30-63 40-111 33-16 91-13l36-29-6-67q-2-65 30-65l13 109 12-126q26 9 27 76l-11 70 41 52-35 33-61-6-44 45 70 40h-57l-63-26-33 25Z'
 };
 if(!document.documentElement.requestFullscreen) full.hidden=true;
 full.onclick=function(){ if(document.documentElement.requestFullscreen) document.documentElement.requestFullscreen(); };
 function label(a){
   var s=a.toLowerCase();
   if(/stag|deer|doe|reindeer|elk|moose/.test(s)) return 'deer';
   if(/hawk|raven|owl|eagle|bird|swan|magpie|phoenix|falcon|heron|crow|dove/.test(s)) return 'bird';
   if(/rabbit|hare/.test(s)) return 'rabbit';
   if(/wolf|dog|cat|fox|lion|tiger|hound|terrier|horse|otter|lynx|bear/.test(s)) return 'fourLegs';
   return 'spirit';
 }
 function idle(message){main.className='';title.textContent='Spell Theatre';cap.textContent=message;}
 function render(next){
   if(next.id===seen) return;
   seen=next.id;
   clearTimeout(hide);
   if(!Object.prototype.hasOwnProperty.call(styles,next.theme)){idle('Connected. Cast Incendio, Meteolojinx, or Expecto Patronum.');return;}
   main.className='';
   void main.offsetWidth;
   form.setAttribute('d',paths[label(next.animal)]);
   main.className=next.theme;title.textContent=styles[next.theme];
   cap.textContent=next.theme==='patronus'&&next.animal?next.animal+' · Patronus':'';
   hide=setTimeout(function(){idle('Ready for the next spell.');},20000);
 }
 function poll(){
   var request=new XMLHttpRequest();request.open('GET','/scene',true);request.timeout=1800;
   request.setRequestHeader('Authorization','Bearer '+key);
   function failed(){errors++;if(errors>=3){seen=-1;clearTimeout(hide);idle('Receiver unavailable. Check ReCaster on your phone.');}setTimeout(poll,1200);}
   request.onerror=failed;request.ontimeout=failed;
   request.onload=function(){
     if(request.status===401){clearTimeout(hide);idle('This private session has ended. Open the new TV link.');return;}
     if(request.status!==200){failed();return;}
     try{render(JSON.parse(request.responseText));errors=0;}catch(e){failed();return;}
     setTimeout(poll,650);
   };
   request.send();
 }
 if(!/^[a-f0-9]{40}$/.test(key)){idle('Open the complete private link from ReCaster.');return;}
 try{history.replaceState(null,'',location.pathname);}catch(e){}
 poll();
})();
</script>
</body></html>"""
