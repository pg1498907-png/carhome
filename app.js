"use strict";
(function(){
  var reduced=window.matchMedia("(prefers-reduced-motion: reduce)");
  function $(id){return document.getElementById(id)}
  /* clock */
  function clock(){var d=new Date(),h=d.getHours();
    if($("huClock"))$("huClock").textContent=String(h).padStart(2,"0")+":"+String(d.getMinutes()).padStart(2,"0");
    var days=["SUNDAY","MONDAY","TUESDAY","WEDNESDAY","THURSDAY","FRIDAY","SATURDAY"],months=["JANUARY","FEBRUARY","MARCH","APRIL","MAY","JUNE","JULY","AUGUST","SEPTEMBER","OCTOBER","NOVEMBER","DECEMBER"];
    if($("huDate"))$("huDate").textContent=days[d.getDay()]+"  "+d.getDate()+" "+months[d.getMonth()];
    if($("huGreeting"))$("huGreeting").textContent=(h<12?"Good morning":h<18?"Good afternoon":"Good evening")+", GAHLOT";
  }
  clock();setInterval(clock,15000);
  /* theme */
  var night=true,themeBtn=$("themeBtn"),cockpit=document.querySelector(".cockpit");
  function setTheme(n){night=n;if(cockpit)cockpit.classList.toggle("day",!n);if(themeBtn){themeBtn.textContent=n?"Night":"Day";themeBtn.setAttribute("aria-pressed",String(n))}draw()}
  if(themeBtn)themeBtn.addEventListener("click",function(){setTheme(!night)});
  /* gauge */
  var gauge=$("gaugeCanvas"),ctx=gauge?gauge.getContext("2d"):null,speed=0,target=0,top=0,raf=null;
  function draw(){if(!ctx)return;var dpr=window.devicePixelRatio||1,size=290;gauge.width=size*dpr;gauge.height=size*dpr;ctx.save();ctx.scale(dpr,dpr);
    var cx=size/2,cy=size/2+4,r=size*.45,arc=r-10,start=135*Math.PI/180,sweep=270*Math.PI/180,now=sweep*(speed/220);
    ctx.lineCap="round";ctx.lineWidth=8.5;ctx.strokeStyle="rgba(255,255,255,.14)";ctx.beginPath();ctx.arc(cx,cy,arc,start,start+sweep);ctx.stroke();
    if(now>.015){var g=ctx.createLinearGradient(cx-arc,cy+arc,cx+arc,cy-arc);g.addColorStop(0,night?"#FF6B2B":"#38BDF8");g.addColorStop(1,night?"#FF2E4C":"#fff");ctx.strokeStyle=g;ctx.beginPath();ctx.arc(cx,cy,arc,start,start+now);ctx.stroke()}
    ctx.textAlign="center";ctx.textBaseline="middle";
    for(var s=0;s<=220;s+=20){var rad=start+sweep*(s/220);ctx.fillStyle=s<=speed?"#fff":"rgba(255,255,255,.68)";ctx.font="600 11px sans-serif";ctx.fillText(String(s),cx+(r-26)*Math.cos(rad),cy+(r-26)*Math.sin(rad))}
    ctx.fillStyle="#fff";ctx.font="300 62px sans-serif";ctx.fillText(String(Math.round(speed)),cx,cy-2);
    ctx.fillStyle=night?"#FF8C42":"#7AD7F0";ctx.font="700 11px sans-serif";ctx.fillText("KM / H",cx,cy+36);ctx.restore()}
  function tick(){var diff=target-speed;if(Math.abs(diff)<.25){speed=target;draw();raf=null;return}speed+=diff*.16;var r=Math.round(speed);if(r>top){top=r;if($("telTopSpeed"))$("telTopSpeed").textContent=top+" km/h"}draw();raf=requestAnimationFrame(tick)}
  function setSpeed(v){target=v;if(reduced.matches){speed=v;draw();return}if(!raf)raf=requestAnimationFrame(tick)}
  if($("btnSweep"))$("btnSweep").addEventListener("click",function(){setSpeed(128);setTimeout(function(){setSpeed(0)},1100)});
  draw();if(!reduced.matches){setTimeout(function(){setSpeed(64)},350);setTimeout(function(){setSpeed(0)},1350)}
  /* multi-device demo */
  var last="iPhone A",connected="iPhone A";
  function updateMulti(){var on=[].slice.call(document.querySelectorAll(".phone.is-on")).map(function(b){return b.getAttribute("data-phone")});
    if($("lastPhone"))$("lastPhone").textContent=last;
    if(!on.length){connected="";$("multiResult").textContent="No saved iPhone in the car — waiting…";return}
    connected=on.indexOf(last)>-1?last:on[0];
    $("multiResult").textContent="Connecting to "+connected+" automatically…"+(on.length>1&&connected===last?" (last-connected priority)":on.length>1?" (fallback)":"");
  }
  document.querySelectorAll(".phone").forEach(function(b){b.addEventListener("click",function(){b.classList.toggle("is-on");b.setAttribute("aria-pressed",String(b.classList.contains("is-on")));updateMulti()})});
  if($("setLast"))$("setLast").addEventListener("click",function(){if(connected)last=connected;updateMulti()});
  updateMulti();
  /* checklist */
  var boxes=[].slice.call(document.querySelectorAll("[data-check]"));
  function checklist(){var done=0;boxes.forEach(function(b){if(b.checked)done++;try{localStorage.setItem("dash-check-"+b.getAttribute("data-check"),b.checked?"1":"")}catch(e){}});
    if($("checklistStatus"))$("checklistStatus").textContent=done+" of "+boxes.length+" done"+(done===boxes.length?" — ready to drive 🎉":"")}
  boxes.forEach(function(b){try{b.checked=localStorage.getItem("dash-check-"+b.getAttribute("data-check"))==="1"}catch(e){}b.addEventListener("change",checklist)});checklist();
  /* copy links */
  document.querySelectorAll("[data-copy]").forEach(function(b){b.addEventListener("click",function(){var t=b.getAttribute("data-copy");
    function done(){var old=b.textContent;b.textContent="Link copied ✓";setTimeout(function(){b.textContent=old},1600)}
    if(navigator.clipboard&&navigator.clipboard.writeText)navigator.clipboard.writeText(t).then(done).catch(done);else done()})});
  /* reveal */
  if("IntersectionObserver" in window&&!reduced.matches){var io=new IntersectionObserver(function(es){es.forEach(function(e){if(e.isIntersecting){e.target.classList.add("in");io.unobserve(e.target)}})},{threshold:.12});
    document.querySelectorAll(".reveal").forEach(function(el){io.observe(el)})}
  else document.querySelectorAll(".reveal").forEach(function(el){el.classList.add("in")});
  /* install + service worker */
  var deferred=null;
  window.addEventListener("beforeinstallprompt",function(e){e.preventDefault();deferred=e;if($("installBtn"))$("installBtn").hidden=false});
  if($("installBtn"))$("installBtn").addEventListener("click",function(){if(deferred){deferred.prompt();deferred=null;$("installBtn").hidden=true}});
  if("serviceWorker" in navigator)navigator.serviceWorker.register("./sw.js").catch(function(){});
})();
