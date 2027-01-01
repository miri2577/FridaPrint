'use strict';
const $=id=>document.getElementById(id);
const art=$('drawing'), ctx=art.getContext('2d'), topLayer=layer(), pen=topLayer.getContext('2d');
const native=window.FridaPrint, shots=new Map(), before=[],after=[];
const colors=[ink,white,coral,'#ff9345',yellow,'#2dcd98','#4594ff','#ab70ec','#ff76b5'];
const clamp=(x,a,b)=>Math.max(a,Math.min(x,b));
function initial(photo=''){return {photo,zoom:1,dx:0,dy:0,turn:0,items:[],frame:0}}
let data=initial('bergsee.jpg'), tab='photo', color=coral, width=14, erase=false, selected=-1, font='Hand', textColor=white;
let db, templates=[], timer, saveTimer, gesture=null, ready=false;
const copy=()=>({...data,items:data.items.slice()});
function fit(){
 const slot=$('stage'), s=Math.min((slot.clientWidth-48)/W,(slot.clientHeight-45)/H);
 $('paper').style.width=W*s+'px'; $('paper').style.height=H*s+'px'
}
window.addEventListener('resize',fit);fit();
function notify(s){clearTimeout(timer);$('toast').hidden=false;$('toast').textContent=s;timer=setTimeout(()=>$('toast').hidden=true,2750)}
function openDB(){return new Promise((ok,no)=>{
 const req=indexedDB.open('Frida-Print-Atelier',1);
 req.onupgradeneeded=()=>{req.result.createObjectStore('bilder');req.result.createObjectStore('rahmen')};
 req.onsuccess=()=>ok(req.result);req.onerror=()=>no(req.error)
})}
function store(table,method,...args){
 return new Promise((ok,no)=>{
   if(!db){no();return}
   const tx=db.transaction(table,method.startsWith('get')?'readonly':'readwrite');
   const r=tx.objectStore(table)[method](...args);
   tx.oncomplete=()=>ok(r.result);tx.onabort=tx.onerror=()=>no(tx.error)
 })
}
function autosave(){
 clearTimeout(saveTimer);
 if(ready&&db)saveTimer=setTimeout(()=>store('bilder','put',data,'draft').catch(()=>notify('Speicher voll. Bitte Bild exportieren.')),350)
}
async function load(src){
 if(!src||shots.has(src))return shots.get(src);
 const img=new Image();
 await new Promise((ok,no)=>{img.onload=ok;img.onerror=no;img.src=src});
 shots.set(src,img);return img
}
async function assets(obj){
 await Promise.all([load(obj.photo),...obj.items.filter(i=>i.kind==='png').map(i=>load(i.src))])
}
function snapshot(s=copy()){
 before.push(s);if(before.length>45)before.shift();after.length=0
}
function change(fn){snapshot();fn();endEdit()}
function endEdit(){selected=-1;render();controls();autosave();prune()}
function prune(){
 const keep=new Set(['bergsee.jpg']);
 for(const s of [data,...before,...after]){keep.add(s.photo);for(const i of s.items)if(i.src)keep.add(i.src)}
 for(const k of shots.keys())if(!keep.has(k))shots.delete(k)
}
function historyStep(from,to){
 if(!from.length)return;to.push(copy());data=from.pop();endEdit()
}
function bgBox(){
 const image=shots.get(data.photo);if(!image)return;
 const sw=data.turn%2?image.height:image.width,sh=data.turn%2?image.width:image.height;
 const scale=Math.max(W/sw,H/sh)*data.zoom;
 const mx=Math.max(0,(sw*scale-W)/2),my=Math.max(0,(sh*scale-H)/2);
 data.dx=clamp(data.dx,-mx,mx); data.dy=clamp(data.dy,-my,my);
 return {image,scale}
}
function background(c){
 c.fillStyle=white;c.fillRect(0,0,W,H);
 const box=bgBox();if(!box)return;
 c.save();c.translate(W/2+data.dx,H/2+data.dy);c.rotate(data.turn*Math.PI/2);
 c.scale(box.scale,box.scale);c.drawImage(box.image,-box.image.width/2,-box.image.height/2);c.restore()
}
function textStyle(c,a){
 c.textAlign='center';c.textBaseline='middle';c.font=(a.font==='DM'?'850':'700')+' '+a.size+'px '+a.font+', sans-serif';
}
function renderItem(c,a){
 c.save();
 if(a.kind==='line'){
   const p=a.points;
   if(a.erase)c.globalCompositeOperation='destination-out';
   c.strokeStyle=c.fillStyle=a.color;c.lineCap='round';c.lineJoin='round';c.lineWidth=a.size;
   c.beginPath();c.arc(p[0],p[1],a.size/2,0,Math.PI*2);c.fill();
   c.beginPath();c.moveTo(p[0],p[1]);
   for(let j=2;j<p.length;j+=2)c.lineTo(p[j],p[j+1]);c.stroke()
 }else if(a.kind==='png'){
   const img=shots.get(a.src);if(img)c.drawImage(img,0,0,W,H)
 }else{
   c.translate(a.x,a.y);c.rotate(a.angle*Math.PI/180);
   if(a.kind==='text'){
     textStyle(c,a);c.fillStyle=a.color;c.shadowColor='#18284a85';c.shadowBlur=5;c.shadowOffsetY=3;
     c.fillText(a.text,0,0,W-50)
   }else{c.scale(a.size/100,a.size/100);stamp(c,a.kind)}
 }
 c.restore()
}
function overlay(c,obj){
 c.clearRect(0,0,W,H);const f=obj.frame;
 if(f){
   c.save();c.strokeStyle=[white,white,'#ff9bb6','#91e7cd',yellow][f];c.lineWidth=f===1?52:32;c.strokeRect(0,0,W,H);
   if(f>1){c.lineCap='round';c.setLineDash([.4,29]);c.lineWidth=11;c.strokeRect(24,24,W-48,H-48)}
   c.restore()
 }
 for(const i of obj.items)renderItem(c,i)
}
function bounds(i){
 const a=data.items[i];
 if(!a||a.x==null)return null;
 if(a.kind!=='text')return [a.size,a.size];
 textStyle(ctx,a);return [Math.min(ctx.measureText(a.text).width,W-50)+14,a.size*1.1]
}
function render(){
 background(ctx);overlay(pen,data);ctx.drawImage(topLayer,0,0);
 const b=bounds(selected);
 if(b){
   const a=data.items[selected];ctx.save();ctx.translate(a.x,a.y);ctx.rotate(a.angle*Math.PI/180);
   ctx.strokeStyle=white;ctx.lineWidth=4;ctx.setLineDash([12,7]);ctx.shadowColor=ink;ctx.shadowBlur=5;
   ctx.strokeRect(-b[0]/2,-b[1]/2,b[0],b[1]);ctx.restore()
 }
 $('undo').disabled=!before.length;$('redo').disabled=!after.length
}
function thumb(obj){
 const full=layer(),mini=layer(144,194);overlay(full.getContext('2d'),obj);
 mini.getContext('2d').drawImage(full,0,0,144,194);return mini.toDataURL()
}
function position(e){
 const r=art.getBoundingClientRect();return [Math.round((e.clientX-r.left)*W/r.width),Math.round((e.clientY-r.top)*H/r.height)]
}
function hit(x,y){
 for(let j=data.items.length-1;j>=0;j--){
   const a=data.items[j],b=bounds(j);if(!b)continue;
   const t=-a.angle*Math.PI/180,dx=x-a.x,dy=y-a.y;
   if(Math.abs(Math.cos(t)*dx-Math.sin(t)*dy)<b[0]/2+9&&Math.abs(Math.sin(t)*dx+Math.cos(t)*dy)<b[1]/2+9)return j
 }
 return -1
}
art.onpointerdown=e=>{
 if(!ready||gesture||e.button!==0)return;
 const [x,y]=position(e);art.setPointerCapture(e.pointerId);
 const g={id:e.pointerId,x,y,state:copy()};
 if(tab==='draw'){
    data.items.push({kind:'line',points:[x,y],size:erase?Math.max(32,width*2):width,color,erase});g.line=true
 }else if(tab==='photo'){
    if(!data.photo){notify('Wähle ein Foto oder tippe auf Malen.');return}
    g.photo=true
 }else{
    selected=hit(x,y);const a=data.items[selected];
    if(!a){controls();render();if(tab==='layers')notify('Wähle unten eine Vorlage.');return}
    tab=a.kind==='text'?'text':'sticker';g.index=selected;g.obj=a;controls()
 }
 gesture=g;render()
};
art.onpointermove=e=>{
 const g=gesture;if(!g||g.id!==e.pointerId)return;
 const [x,y]=position(e),dx=x-g.x,dy=y-g.y;
 if(g.line){data.items[data.items.length-1].points.push(x,y)}
 else if(g.photo){data.dx=g.state.dx+dx;data.dy=g.state.dy+dy}
 else{data.items[g.index]={...g.obj,x:clamp(g.obj.x+dx,0,W),y:clamp(g.obj.y+dy,0,H)}}
 render()
};
function finish(e){
 const g=gesture;if(!g||g.id!==e.pointerId)return;
 if(g.line||data.dx!==g.state.dx||data.dy!==g.state.dy||g.obj&&g.obj!==data.items[g.index])snapshot(g.state);
 gesture=null;render();autosave()
}
art.onpointerup=art.onpointercancel=art.onlostpointercapture=finish;
function b(id,label='',ic='',cls='',title=''){
 return '<button id="'+id+'" class="'+cls+'" '+(title?'aria-label="'+title+'"':'')+'>'+(ic?icon(ic):'')+label+'</button>'
}
function row(content,cls=''){return '<div class="row '+cls+'">'+content+'</div>'}
function range(id,label,value,min,max){return '<input type="range" id="'+id+'" aria-label="'+label+'" min="'+min+'" max="'+max+'" value="'+value+'">'}
function click(id,fn){$(id).onclick=()=>{if(!gesture&&ready)fn()}}
function slider(id,fn){
 let saved=false;
 $(id).oninput=e=>{if(!saved){snapshot();saved=true}fn(+e.target.value);render();autosave()};
 $(id).onchange=()=>{saved=false}
}
function switchTab(name){selected=-1;tab=name;render();controls()}
function addItem(a){
 snapshot();data.items.push(a);selected=data.items.length-1;
 controls();render();autosave();notify('Verschiebe mich mit dem Finger!')
}
function palette(s,fn){
 const names=['Dunkelblau','Weiß','Rot','Orange','Gelb','Grün','Blau','Lila','Rosa'];
 const r=document.createElement('div');r.className='palette row';
 colors.forEach((v,i)=>{
   const el=document.createElement('button');el.className='color'+(v===s?' selected':'');el.setAttribute('aria-label',names[i]);el.innerHTML='<span style="background:'+v+'"></span>';el.onclick=()=>fn(v);r.append(el)
 });
 const other=document.createElement('label');other.className='custom'+(s&&!colors.includes(s)?' selected':'');
 other.innerHTML='<span></span><input type="color" aria-label="Eigene Farbe" value="'+(s||ink)+'">';
 other.lastChild.onchange=e=>fn(e.target.value);r.append(other);$('controls').append(r)
}
function controls(){
 const el=$('controls'),a=data.items[selected];el.innerHTML='';
 for(const node of $('tabs').children){node.classList.toggle('on',node.id===tab);node.setAttribute('aria-pressed',String(node.id===tab))}
 art.style.cursor=tab==='draw'?'crosshair':'grab';
 if(tab==='photo'){
  el.innerHTML=row(b('snap','Kamera','camera','yellow pick grow')+b('choose','Galerie','photo','green pick grow')+b('new','','blank','square pick','Neues Blatt'))+
    (data.photo?row(b('turn','','rotate','square','Foto drehen')+icon('zoom',21)+range('zoom','Foto vergrößern',data.zoom*100,100,400)+b('hide','','trash','square','Foto entfernen')):row('Nimm ein Foto auf oder male auf dem weißen Blatt.','hint'));
  click('snap',()=>pick('camera'));click('choose',()=>pick('gallery'));click('new',blank);
  if(data.photo){
    click('turn',()=>change(()=>{data.turn=(data.turn+1)%4;data.dx=data.dy=0;data.zoom=1}));
    slider('zoom',v=>data.zoom=v/100);click('hide',()=>change(()=>{data={...initial(),items:data.items,frame:data.frame}}))
  }
 }else if(tab==='draw'){
   el.innerHTML=row(b('brush','','draw','square '+(!erase?'on':''),'Stift')+range('width','Stiftbreite',width,3,68)+b('rub','','eraser','square '+(erase?'on':''),'Radiergummi')+b('clear','','trash','square','Zeichnung löschen'));
   palette(erase?null:color,v=>{color=v;erase=false;controls()});
   $('width').oninput=e=>{width=+e.target.value;$('brush').innerHTML='<span style="background:'+color+';width:'+Math.max(6,width*.46)+'px;height:'+Math.max(6,width*.46)+'px;border-radius:50%"></span>'};
   click('brush',()=>{erase=false;controls()});click('rub',()=>{erase=!erase;controls()});click('clear',clearDrawing)
 }else if(a&&(tab==='text'||tab==='sticker')){
   el.innerHTML=row(icon('zoom',20)+range('scale','Größe',a.size,tab==='text'?24:60,tab==='text'?185:490)+b('spin','','rotate','square','Drehen')+b('remove','','trash','square','Löschen')+b('ok','','check','green square','Fertig'))+
    (tab==='text'?'':row('<span class="hint">Mit dem Finger verschieben</span>'+b('more','Mehr','add')));
   function edit(p){data.items[selected]={...data.items[selected],...p}}
   slider('scale',v=>edit({size:v}));click('spin',()=>{snapshot();edit({angle:(data.items[selected].angle+15)%360});render();autosave()});
   click('remove',()=>change(()=>data.items.splice(selected,1)));click('ok',()=>switchTab(tab));
   if(tab==='text')palette(a.color,v=>{snapshot();edit({color:v});textColor=v;render();controls();autosave()});
   else click('more',()=>switchTab(tab))
 }else if(tab==='sticker'){
   for(let k=0;k<2;k++){
     const strip=document.createElement('div');strip.className='row stamps';
     for(const kind of kinds.slice(k*6,k*6+6)){
       const btn=document.createElement('button');btn.setAttribute('aria-label',kind);
       const pic=layer(120,120),c=pic.getContext('2d');c.translate(60,60);c.scale(1.13,1.13);stamp(c,kind);btn.append(pic);
       btn.onclick=()=>addItem(sticker(kind,W/2,H/2,190));strip.append(btn)
     }
     el.append(strip)
   }
 }else if(tab==='text'){
   el.innerHTML=row(b('write','Text schreiben','add','yellow grow')+b('fonts',font==='DM'?'Block':font==='Book'?'Buch':'Hand','','grow'));
   $('fonts').style.fontFamily=font;$('fonts').style.fontSize='21px';
   click('fonts',()=>{font={Hand:'DM',DM:'Book',Book:'Hand'}[font];controls()});
   click('write',()=>writeText());palette(textColor,v=>{textColor=v;controls()})
 }else{
   el.innerHTML=row(b('lib','Öffnen','layers','green grow pick')+b('save','Speichern','save','yellow grow pick'))+row(b('border','Rahmen','frame','grow')+b('fresh','Leeres Blatt','blank','grow'));
   click('save',saveTemplate);click('lib',library);click('fresh',blank);
   click('border',()=>change(()=>data.frame=(data.frame+1)%5))
 }
}
function closeSheet(){$('shade').hidden=true;$('dialog').innerHTML=''}
function sheet(title,body){
 $('shade').hidden=false;
 $('dialog').innerHTML=row('<h2 id="dialogtitle"></h2>'+b('dismiss','','close','round','Schließen'))+body;
 $('dialogtitle').textContent=title;$('dialog').scrollTop=0;click('dismiss',closeSheet)
}
function confirmSheet(title,note,btn,fn){
 sheet(title,'<p>'+note+'</p>'+b('yes',btn,'check','green')+b('no','Abbrechen'));
 click('yes',()=>{closeSheet();fn()});click('no',closeSheet)
}
function blank(){confirmSheet('Neu anfangen?','Foto und Zeichnung kommen vom Blatt. Deine gespeicherten Vorlagen bleiben erhalten.','Leeres Blatt',()=>{
 change(()=>data=initial());switchTab('draw');erase=false;controls()
})}
function clearDrawing(){
 confirmSheet('Blatt aufräumen?','Dein Foto bleibt. Alles, was du darauf gemalt oder geklebt hast, kommt weg.','Zeichnung löschen',()=>change(()=>{data.items=[];data.frame=0}))
}
function writeText(){
 sheet('Dein Text','<input id="words" type="text" maxlength="36" placeholder="Hallo Welt!" aria-label="Dein Text">'+b('writeOK','Aufs Bild','check','green'));
 const w=$('words');w.style.fontFamily=font;w.style.fontSize='22px';w.focus();w.onkeydown=e=>{if(e.key==='Enter')$('writeOK').click()};
 click('writeOK',()=>{const t=w.value.trim();if(t){closeSheet();addItem({kind:'text',x:320,y:430,size:91,angle:0,font,color:textColor,text:t})}})
}
function saveTemplate(){
 if(!data.frame&&!data.items.length){notify('Male zuerst etwas auf dein Blatt.');return}
 sheet('Vorlage speichern','<img id="proof" style="background:#daf1ee" alt="Deine Vorlage ohne Foto"><p>Das Foto bleibt draußen. Du kannst später jedes andere Foto einsetzen.</p><input type="text" maxlength="26" id="name" aria-label="Name der Vorlage">'+b('saveOK','In meine Mappe','save','yellow')+b('png','Als PNG sichern','download'));
 const t={items:data.items.slice(),frame:data.frame,id:Date.now()};
 $('proof').src=t.thumb=thumb(t);$('name').value='Mein Bild '+(templates.length+1);$('name').onfocus=e=>e.target.select();
 click('saveOK',async()=>{
   t.name=$('name').value.trim()||'Meine Vorlage';$('saveOK').disabled=true;
   try{await store('rahmen','put',t,t.id);templates.unshift(t);closeSheet();notify('In deiner Mappe gespeichert!')}
   catch(_){if($('name')){$('name').value=t.name;$('saveOK').disabled=false;$('dialog').querySelector('p').textContent='Speichern nicht möglich. Sichere die Vorlage als PNG.'}}
 });
 click('png',()=>exportFile('png'))
}
async function apply(t){
 try{
   await assets(t);closeSheet();change(()=>{data.items=t.items.slice();data.frame=t.frame||0});switchTab('photo');notify('Deine Vorlage sitzt! Wähle ein Foto.')
 }catch(_){notify('Die Vorlage lässt sich nicht laden.')}
}
function library(){
 sheet('Deine Mappe','<div id="mine" class="tiles"></div><label>50 Vorlagen</label><div id="worlds" class="tiles"></div>'+b('readPNG','Eigene PNG öffnen','photo'));
 function tile(t,where){
   const el=document.createElement('button');el.innerHTML='<img alt=""><span></span>';el.lastChild.textContent=t.name;el.firstChild.src=t.thumb||thumb(t);
   el.onclick=()=>{if(!t.id)return apply(t);
     sheet(t.name,'<img alt="" id="proof" style="background:#daf1ee">'+b('use','Vorlage benutzen','check','green')+b('delT','Vorlage löschen','trash','danger')+b('return','Zurück','back'));
     $('proof').src=t.thumb;click('use',()=>apply(t));click('return',library);
     click('delT',()=>confirmSheet('Vorlage löschen?','Sie verschwindet für immer aus deiner Mappe.','Ja, löschen',async()=>{
       try{await store('rahmen','delete',t.id);templates=templates.filter(x=>x.id!==t.id);library()}catch(_){notify('Löschen nicht möglich.')}
     }))
   };$(where).append(el)
 }
 if(!templates.length)$('mine').outerHTML='<p>Hier landen deine gespeicherten Vorlagen.</p>';
 templates.forEach(t=>tile(t,'mine'));worlds.forEach(world=>{
   const el=document.createElement('button');const pic=layer(132,132),c=pic.getContext('2d');
   c.translate(66,66);c.scale(1.34,1.34);stamp(c,world.entries[0]===demo?'Regenbogen':world.entries[0].name);
   el.append(pic);const title=document.createElement('span');title.textContent=world.title;el.append(title);
   el.onclick=()=>{
     sheet(world.title,'<div id="samples" class="tiles"></div>'+b('themes','Alle Themen','back'));
     world.entries.forEach(t=>tile(t,'samples'));click('themes',library)
   };
   $('worlds').append(el)
 });
 click('readPNG',()=>{closeSheet();pick('overlay')})
}
function pick(kind){
 if(native){native.pick(kind);return}
 const input=$(kind);input.value='';input.click()
}
async function inputImage(src,kind){
 try{
   const img=await load(src),overlayImage=kind==='overlay';
   const ratio=Math.min(1,2048/Math.max(img.width,img.height));
   const tmp=layer(Math.max(1,Math.round(img.width*ratio)),Math.max(1,Math.round(img.height*ratio)));
   const c=tmp.getContext('2d');if(!overlayImage){c.fillStyle=white;c.fillRect(0,0,tmp.width,tmp.height)}
   c.drawImage(img,0,0,tmp.width,tmp.height);shots.delete(src);
   const id=tmp.toDataURL(overlayImage?'image/png':'image/jpeg',.95);
   if(!id.startsWith('data:image/'))throw Error();
   await load(id);
   if(overlayImage){await apply({items:[{kind:'png',src:id}]});return}
   change(()=>{data={...initial(id),frame:data.frame,items:data.items}});
   switchTab('photo');notify('Ziehe dein Foto an die richtige Stelle.')
 }catch(_){notify('Das Bild konnte nicht geöffnet werden.')}
}
for(const id of ['camera','gallery','overlay']){
 $(id).onchange=async e=>{
   const f=e.target.files[0];if(!f)return;
   const source=URL.createObjectURL(f);await inputImage(source,id);URL.revokeObjectURL(source)
 }
}
function exportFile(mode){
 selected=-1;render();const overlayOnly=mode==='png';
 const uri=overlayOnly?topLayer.toDataURL():art.toDataURL('image/jpeg',.98);
 if(native){native.output(mode,uri);return}
 const a=document.createElement('a');a.download='Frida-Print-'+Date.now()+(overlayOnly?'.png':'.jpg');a.href=uri;a.click();
 notify('Dein Download wurde gestartet.')
}
function printPicture(){
 if(!native){savePicture();return}
 if(!data.photo&&!data.items.length&&!data.frame){notify('Male etwas oder wähle ein Foto aus.');return}
 const button=$('print');
 button.disabled=true;
 try{selected=-1;controls();exportFile('direct')}
 finally{setTimeout(()=>{button.disabled=false},1500)}
}
function savePicture(){
 selected=-1;render();controls();
 sheet('Dein Bild','<img id="proof" alt="Fertiges Bild">'+b('export','Foto speichern','download','green'));
 $('proof').src=art.toDataURL('image/jpeg',.98);
 click('export',()=>exportFile('save'))
}
function printerSettings(){
 sheet('Für Erwachsene','<p>Ein Tipp auf „Drucken“ druckt ein Foto. Bei einem gekoppelten 5582 findet die App den Drucker automatisch.</p>'+
   b('paired','Drucker & Status','bt','green')+b('find','Neuen Drucker koppeln','bt')+
   b('colors','Druckfarben','draw')+b('compare','Farben vergleichen …','print','plain')+
   b('checkUpdates','GitHub-Updates','download','plain'));
 click('paired',()=>native.printers(false));click('find',()=>native.printers(true));
 click('colors',()=>native.colors());
 click('compare',()=>confirmSheet('Farben vergleichen?','Alle vier Varianten kommen auf ein Blatt.','Vergleich drucken',()=>exportFile('compare')));
 click('checkUpdates',()=>{closeSheet();native.updates()})
}
window.nativeReport=(title,note)=>{
 sheet(title,'<p id="report"></p>'+b('got','Okay','check','green'));$('report').textContent=note;click('got',closeSheet)
};
window.goBack=()=>{
 if(!$('shade').hidden){closeSheet();return true}
 if(selected!==-1){switchTab(tab);return true}
 if(tab!=='photo'){switchTab('photo');return true}
 return false
};
function help(){
 sheet('Frida Print', (native?b('setup','Für Erwachsene · Drucker & mehr','bt','green'):'')+
   b('savePicture','Foto speichern','download')+
   '<p><b>1. Foto aussuchen</b><br>Tippe auf Kamera oder Galerie.</p>'+
   '<p><b>2. Bild gestalten</b><br>Male auf dein Foto. Ziehe Sticker und Text dorthin, wo sie dir gefallen. Der Pfeil oben macht den letzten Schritt rückgängig.</p>'+
   '<p><b>3. Vorlage behalten</b><br>Tippe auf Vorlagen und dann auf Speichern. So kannst du dein Bild mit einem anderen Foto noch einmal machen.</p>'+
   (native?'<p><b>4. Drucken</b><br>Schalte den Drucker ein. Tippe einmal auf Drucken. Dein Foto wird sofort gedruckt.</p>':'')+
   b('got','Los geht’s','check','green'));
 click('got',closeSheet);click('savePicture',savePicture);
 if(native)click('setup',printerSettings)
}
async function boot(){
 try{
   db=await openDB();templates=(await store('rahmen','getAll')).reverse();
   data=(await store('bilder','get','draft'))||{...data,items:demo.items.slice()}
 }catch(_){notify('Kein lokaler Speicher. Nutze den PNG-Export.');data.items=demo.items.slice()}
 try{await assets(data)}catch(_){data=initial();notify('Wähle ein Foto aus deiner Galerie.')}
 await Promise.all(['700 80px Hand','700 80px Book','850 80px DM'].map(s=>document.fonts.load(s).catch(()=>null)));
 ready=true;render();controls();fit()
}
$('tabs').innerHTML=[['photo','Foto'],['draw','Malen'],['sticker','Sticker'],['text','Text'],['layers','Vorlagen']].map(([id,t])=>'<button id="'+id+'">'+icon(id,32)+t+'</button>').join('');
for(const el of $('tabs').children)click(el.id,()=>switchTab(el.id));
$('undo').innerHTML=icon('undo');$('redo').innerHTML=icon('redo');
$('print').innerHTML=native?icon('print',21)+'Drucken':icon('download',21)+'Speichern';
click('undo',()=>historyStep(before,after));click('redo',()=>historyStep(after,before));
click('print',printPicture);click('help',help);
$('shade').onclick=e=>{if(e.target===$('shade'))closeSheet()};
document.addEventListener('keydown',e=>{if(e.key==='Escape')window.goBack()});
document.addEventListener('visibilitychange',()=>{if(document.hidden&&db&&ready){clearTimeout(saveTimer);store('bilder','put',data,'draft').catch(()=>{})}});
controls();boot()
