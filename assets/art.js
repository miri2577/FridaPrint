'use strict';
const W=640, H=860, ink='#212e51', white='#ffffff', yellow='#ffcc39', mint='#25c5a5', coral='#ff6669';
const icons={
 undo:'<path d="M9 5 3 11l6 6M4 11h10q7 0 7 8"/>',
 redo:'<path d="m15 5 6 6-6 6m5-6H10q-7 0-7 8"/>',
 print:'<path d="M6 8V3h12v5M6 17H2V9a1 1 0 0 1 1-1h18a1 1 0 0 1 1 1v8h-4"/><path d="M6 14h12v7H6zM17.5 11h1"/>',
 photo:'<rect x="2" y="3" width="20" height="18" rx="4" fill="#abe2ff"/><circle cx="8" cy="9" r="2" fill="#ffdd59"/><path d="m3 18 5-5 3 3 5-7 6 8v1l-2 3H5Z" fill="#76d5ae"/>',
 draw:'<path fill="#ffce55" d="m2 22 2-7L17 2q2-2 5 2l-1 3L9 20Z"/><path d="m4 15 5 5M14 5l5 5m-2-8 5 5" fill="#ff8d8d"/><path d="m2 22 1-3 2 2Z" fill="currentColor"/>',
 sticker:'<path fill="#ffdb59" d="M21 13A9.5 9.5 0 1 0 13 21Z"/><path d="M13 21q-2-10 8-8" fill="#fff"/><path d="M8 9v1m6-1v1m-6 3q2 3 4 1"/>',
 text:'<path fill="#d2b9ff" d="M3 4h15v5h-2V7h-4v12h2v2H6v-2h2V7H5v2H3Z"/><path d="M16 14q5-4 5 1v5m0-4q-5-1-5 2t5 0"/>',
 layers:'<path d="m2 15 10 6 10-6" fill="#e1c4ff"/><path d="m2 11 10 6 10-6" fill="#fed963"/><path d="m2 8 10-6 10 6-10 6Z" fill="#ff9286"/>',
 camera:'<path d="M2 9a2 2 0 012-2h3l2-3h6l2 3h3a2 2 0 012 2v10a1 1 0 01-1 1H3a1 1 0 01-1-1Z"/><circle cx="12" cy="13" r="4"/>',
 blank:'<path d="M5 2h10l5 5v15H5zM15 2v6h5M9 14h7m-3.5-3.5v7"/>',
 rotate:'<path d="M4 11a8 8 0 1 1 2 7M4 4v7h7"/>',
 save:'<path d="M5 3h14v18l-7-5-7 5ZM9 9h6m-3-3v6"/>',
 download:'<path d="M12 2v13m-5-5 5 5 5-5M4 15v6h16v-6"/>',
 close:'<path d="M5 5l14 14m0-14L5 19"/>',
 eraser:'<path fill="#ffb5c5" d="m2 15 12-13 8 7-11 12H8Z"/><path d="m2 15 5-5 8 7-4 4H8Z" fill="white"/><path d="M9 21h12"/>',
 trash:'<path d="M3 6h18M6 6l1 15h10l1-15M9 6V3h6v3m-5 4v7m4-7v7"/>',
 check:'<path d="m4 13 5 5L20 6" stroke-width="3"/>',
 zoom:'<circle cx="10" cy="10" r="7"/><path d="M10 7v6m-3-3h6m-2 0h0m4 5 6 6"/>',
 add:'<path d="M3 12h18m-9-9v18"/>',
 back:'<path d="m10 4-8 8 8 8M3 12h19"/>',
 frame:'<rect x="2" y="3" width="20" height="18" rx="3"/><path d="M6 7h12v10H6Z"/>',
 bt:'<path d="m5 6 13 11-6 5V2l6 5L5 18"/>'
};
function icon(k,size=23){
 return '<svg aria-hidden="true" viewBox="0 0 24 24" width="'+size+'" height="'+size+'" fill="none" stroke="currentColor" stroke-width="'+(size>26?1.55:2)+'" stroke-linecap="round" stroke-linejoin="round">'+icons[k]+'</svg>';
}
function layer(w=W,h=H){const c=document.createElement('canvas');c.width=w;c.height=h;return c}
function stamp(c,kind){
 c.save(); c.lineJoin='round'; c.lineCap='round';
 const line=(d,s=ink,w=4,f=null)=>{
   const p=new Path2D(d);if(f){c.fillStyle=f;c.fill(p)}if(s){c.strokeStyle=s;c.lineWidth=w;c.stroke(p)}
 };
 const disc=(x,y,r,f,s=null,w=3)=>{
   c.beginPath();c.arc(x,y,r,0,Math.PI*2);c.fillStyle=f;c.fill();if(s){c.strokeStyle=s;c.lineWidth=w;c.stroke()}
 };
 const face=(y=0)=>{disc(-10,y-3,3,ink);disc(10,y-3,3,ink);line('M-6 '+(y+4)+'q6 8 12 0',ink,3.3);disc(-17,y+3,4,'#ff9776');disc(17,y+3,4,'#ff9776')};
 const rays=(n,fn)=>{c.save();for(let i=0;i<n;i++){fn(i);c.rotate(Math.PI*2/n)}c.restore()};
 switch(kind){
 default: motif(c,kind);break;
 case 'Sonne':
   rays(12,i=>line('M0 -34l'+(i%2?1:-1)+' -11',yellow,6));
   disc(0,0,27,yellow);face();break;
 case 'Herz':
   line('M-1 41C-72 0-33-52-1-21C23-58 73-9-1 41Z',white,5,'#ff5773');
   line('M-25 -9Q-25-18-17-18',white,4);break;
 case 'Regenbogen':
   ['#ff6c78','#ffae52','#ffe46c','#42d1b0','#7090ef','#bd90fa'].forEach((col,i)=>{
    const r=43-6.1*i;c.beginPath();c.arc(0,14,r,Math.PI,2*Math.PI);c.strokeStyle=col;c.lineWidth=7;c.stroke()
   });
   for(const k of [-1,1]){disc(29*k,18,11,white);disc(39*k,21,9,white);disc(20*k,22,8,white)}break;
 case 'Stern':
   line('M0-43Q5-45 16-15Q50-15 44-6L23 12Q34 47 23 39L0 25Q-39 51-26 24L-21 11Q-58-15-36-14L-13-16Z',white,4,yellow);face();break;
 case 'Blume':
   rays(7,()=>disc(0,-24,17,'#ff97ba',white,3));disc(0,0,21,yellow);face();break;
 case 'Glitzer':
   line('M-7-38Q-4-7 20-5Q-4 0-8 37Q-11 4-35-3Q-11-8-7-38Z',white,3,yellow);
   line('M28-41q0 15 12 16-11 1-12 15-2-14-12-15 12-2 12-16M22 6q0 12 12 14-12 2-12 14-2-12-12-14 11-1 12-14',white,3,white);break;
 case 'Katze':
   line('M-34-4-37-38-11-24Q0-27 12-24L36-39 34-4C54 50-54 50-34-4Z',ink,4,'#ffb766');
   face(4);line('M-44 4l16 2m-16 7 16-2M44 4 28 6m16 7-16-2',ink,3);break;
 case 'Dino':
   line('M-29 12-45 0-22-5-36-19-13-19-21-38 0-31 6-46 17-28',white,3,'#47a78e');
   line('M-30 30Q-30-43 18-31 43-25 41 6Q40 16 6 12L4 36Z',white,4,'#64d6a5');
   disc(7,-14,4,ink);disc(29,-5,2.4,ink);line('M12 12q-8 0-9-6',ink,3);disc(-5,-6,5,'#ff9383');break;
 case 'Krone':
   line('M-32 28-43-24-16-2 0-35 16-2 42-24 32 28Z',white,4,yellow);[-41,0,41].forEach(x=>disc(x,x?-23:-36,6,'#ff995f',white));line('M-26 17h52',white,4);disc(0,5,6,'#ef698e');break;
 case 'Planet':
   disc(0,0,32,'#b29bff',white,4);disc(9,-15,6,'#8369ce');disc(5,19,4,'#8369ce');disc(-15,-6,7,'#8369ce');
   line('M-33 4C-82 46 72-1 30-17',yellow,7);break;
 case 'Ballon':
   line('M0 13q10 5 1 16t4 15',ink,3);line('M0 13C-42-10-25-43 1-43S38-7 0 13L7 20H-7Z',white,3,'#fe8390');
   line('M-15-19q0-9 10-11',white,4);break;
 case 'Wolke':
   line('M-32 25C-52 23-49-12-28-9Q-16-48 12-18 33-21 31-4 54-3 41 19Q36 28-32 25Z','#87c9e6',3,white);face(3);break;
 }
 c.restore()
}
const kinds=['Herz','Sonne','Regenbogen','Stern','Blume','Glitzer','Katze','Dino','Krone','Planet','Ballon','Wolke'];
const sticker=(kind,x,y,size,angle=0)=>({kind,x,y,size,angle});
