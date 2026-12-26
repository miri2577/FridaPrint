'use strict';
// Each cutout occupies a 100 × 100 local coordinate system and stays individually editable.
function motif(c,key){
 const blue='#74cafa',teal='#4ac9ba',rose='#ff8ead',violet='#ba99fb',orange='#ff964d',cream='#ffefc4',brown='#a66245',green='#92d35e',red='#ff5a62';
 const draw=(d,f,s=ink,w=3)=>{const p=new Path2D(d);if(f){c.fillStyle=f;c.fill(p)}if(s){c.strokeStyle=s;c.lineWidth=w;c.stroke(p)}};
 const ln=(d,s=ink,w=3)=>draw(d,null,s,w);
 const oval=(x,y,w,h,f,s=ink,r=0)=>{c.beginPath();c.ellipse(x,y,w,h,r,0,Math.PI*2);c.fillStyle=f;c.fill();if(s){c.strokeStyle=s;c.lineWidth=3;c.stroke()}};
 const dot=(x,y,r,f,s=null)=>oval(x,y,r,r,f,s);
 const pair=fn=>{fn(1);fn(-1)};
 const smile=(x,y)=>{pair(i=>dot(x+10*i,y-4,2.7,ink));ln('M'+(x-5)+' '+(y+3)+'q5 7 10 0')};
 const box=(x,y,w,h,f,s=ink)=>draw('M'+x+' '+y+'h'+w+'v'+h+'h-'+w+'Z',f,s);
 const pin=(x,y,f)=>{dot(x,y,9,ink);dot(x,y,4,f)};
 const glint=(x,y)=>{dot(x,y,4,white);dot(x+4,y-8,2,white)};
 const stick=(name,x,y,s,r=0)=>{c.save();c.translate(x,y);c.rotate(r);c.scale(s,s);stamp(c,name);c.restore()};
 switch(key){
 case 'Hund':case 'Hase':case 'Panda':case 'Fuchs':{
  const rabbit=key==='Hase',fox=key==='Fuchs',bear=key==='Panda',fur=fox?orange:rabbit||bear?white:cream;
  if(rabbit)pair(i=>{oval(15*i,-22,10,24,white,ink,i*.16);oval(15*i,-22,5,17,rose,null,i*.16)});
  if(fox)draw('M-34 2-36-40-7-21H7L36-40 34 2',fur);
  if(bear)pair(i=>dot(26*i,-20,14,ink));
  c.translate(0,rabbit?10:4);
  oval(0,0,35,30,fur);
  if(fox)draw('M-32 5Q-16 0 0 16Q17 0 32 5Q26 29 0 29Q-27 28-32 5',cream,null);
  if(key==='Hund')pair(i=>oval(33*i,-5,11,23,brown,ink,i*-.31));
  pair(i=>{if(bear)oval(14*i,-3,10,13,ink,null,i*.45);dot(13*i,-4,3.8,bear?white:ink);dot(21*i,7,4.5,rose)});
  draw('M-5 5Q0 1 5 5L0 10Z',rabbit?rose:ink);ln('M0 10q-3 9-9 4m9-4q3 9 9 4',ink,2.5);
  break}
 case 'Biene':
  pair(i=>oval(12*i,-18,12,22,white,ink,i*.55));oval(0,7,37,23,yellow);
  ln('M9-12Q0 5 9 26M23-8Q18 7 24 22',ink,7);smile(-14,6);break;
 case 'Pilz':
  draw('M-13 0Q-25 41-9 41H10Q24 40 14 0Z',cream);
  draw('M-39 4C-32-53 34-53 40 4Q26 11-39 4Z',red);
  dot(0,-21,9,white);dot(22,-6,6,white);dot(-21,-7,7,white);smile(0,21);break;
 case 'Schmetterling':
  pair(i=>{oval(22*i,-13,19,25,rose,ink,-i*.7);oval(19*i,20,16,17,violet);dot(i*25,-15,8,cream);dot(i*21,20,6,yellow)});
  oval(0,5,6,24,ink);ln('M0-15Q0-31 13-38M0-15Q0-31-13-38');break;
 case 'Wal':
  draw('M-21-19C-54-16-48 40-6 34Q30 34 34 6Q49-1 44-16L31-9 21-20Q14-5 26 3C10 1 13-24-21-19Z',blue);
  ln('M-19-24q-7-13-16-8M-16-25q2-18 15-15',blue,5);smile(-20,5);oval(5,18,11,6,teal,ink,.5);break;
 case 'Fisch':
  draw('M-5-19L17-35 22-12M-5 17 10 34 19 14M19 0 43-21 42 21Z',coral);
  oval(-6,0,34,23,orange);ln('M-2-19Q-13 0-2 19M13-15Q5 0 13 15',white,7);dot(-23,-4,4,ink);ln('M-36 6q6 5 10 0');break;
 case 'Insel':
  oval(0,31,43,11,yellow);draw('M-13 29Q13 4 5-23L-3-19Q0 3-24 26Z',brown);
  draw('M0-21Q-24-46-42-9Q-19-26-10-19Q-32-12-27 6Q-8-10 3-12Q25-20 35 3Q44-17 16-25L39-30Q21-45 0-21Z',green);
  dot(1,-13,6,brown,ink);dot(12,-16,6,brown,ink);break;
 case 'Boot':
  draw('M-43 13H43L30 35H-27Z',red);draw('M-4-42V6H-36Z',white);draw('M3-33V6H35Z',yellow);
  ln('M-41 37q10 10 20 0t20 0t20 0t20 0',blue,6);break;
 case 'Krabbe':
  pair(i=>{oval(33*i,-14,12,15,coral);ln('M'+i*33+' -13v-16');for(let j=0;j<3;j++)ln('M'+(i*22)+' '+(j*7)+'l'+(i*19)+' 11',red,5)});
  oval(0,7,30,21,red);smile(0,6);break;
 case 'Rakete':
  draw('M-11 20Q-11 36 0 46Q12 36 11 20Z',orange);draw('M-17-1-33 25-8 20H8L33 25 17-1',red);
  draw('M0-45Q-25-24-15 21H15Q25-24 0-45Z',white);draw('M-14-23Q-10-35 0-45Q10-35 14-23Z',coral);dot(0,-5,10,blue,ink);glint(-3,-8);break;
 case 'Astronaut':
  draw('M-15 2-37 18-31 25-12 17-16 40H-3L0 26 4 40H17L13 16 32 25 37 15 13 3Z',white);
  dot(0,-13,29,white,ink);oval(0,-14,23,16,'#3b4e89');glint(-10,-16);dot(8,-9,3,yellow);box(-7,12,14,7,blue);break;
 case 'Komet':
  draw('M-36 18Q-4-27 45-36Q21 5-9 30Z',yellow,white);ln('M-20 22 31-23',orange,6);stick('Stern',-16,14,.67,-.3);break;
 case 'Ufo':
  dot(0,-6,26,teal,ink);smile(0,-12);oval(0,9,45,13,violet);[-29,-9,9,29].forEach(x=>dot(x,9,5,yellow));break;
 case 'Mond':
  draw('M9-41C-51-46-54 42 5 42Q28 40 39 15Q-10 26 9-41Z',yellow,white,4);smile(-14,7);stick('Glitzer',26,-16,.46);break;
 case 'Einhorn':
  draw('M-19-17Q-50-14-37 12Q-44 35-18 30L15 25Z',rose);
  draw('M-8-19 4-47 13-14Z',yellow);draw('M-21-8-25-33-10-23Q18-29 19-9L37 10Q44 34 15 29L1 23-19 35Q-32 18-21-8Z',white);
  draw('M-20-19Q-9 3 19-7Q13-30-20-19Z',violet);dot(4,4,4,ink);oval(25,18,13,10,rose);dot(29,15,2,ink);break;
 case 'Schloss':
  box(-17,-18,34,56,rose);draw('M-20-18 0-44 20-18Z',violet);
  pair(i=>{c.save();c.translate(26*i,0);box(-10,-3,20,41,cream);draw('M-13-4 0-24 13-4Z',coral);box(-3,6,6,10,blue);c.restore()});
  draw('M-8 38V23Q0 10 8 23V38Z',violet);dot(0,-5,5,white,ink);break;
 case 'Drache':
  draw('M-8 15Q-9-33-44-35L-36 5-25-4-16 10Z',violet);stick('Dino',5,4,.9);draw('M15-28 25-42 26-23Z',yellow);break;
 case 'Zauberstab':
  ln('M-31 39 19-13',ink,12);ln('M-31 39 19-13',violet,7);stick('Stern',15,-15,.69,.15);stick('Glitzer',-26,-20,.37,0);break;
 case 'Torte':
  box(-34,-6,68,39,rose);box(-34,13,68,8,cream);ln('M-40 35H40',ink,5);
  for(const x of [-21,0,21]){box(x-3,-24,6,16,teal);oval(x,-32,4,7,yellow,orange)}
  draw('M-36-8Q-29-15 36-8V5Q32 17 25 7Q21-1 15 7Q8 14 3 5Q-2-1-8 7T-19 5Q-25-1-29 6Q-36 13-36 1Z',white);break;
 case 'Geschenk':
  pair(i=>oval(12*i,-25,8,15,coral,ink,i*.87));box(-31,-10,62,47,teal);box(-36,-17,72,16,blue);box(-6,-17,12,54,coral);break;
 case 'Hut':
  draw('M0-35 35 31Q0 45-35 31Z',violet);dot(0,-36,8,yellow,ink);
  for(const [x,y] of [[0,-11],[-9,9],[11,4],[12,24],[-20,24]])dot(x,y,5,cream);ln('M-34 32Q0 42 34 32',coral,8);break;
 case 'Eis':
  draw('M-24-5 0 44 24-5Z','#f3b35a');ln('M-16 4 5 25M15 5-4 24',brown);
  draw('M-29-5C-29-52 29-52 29-5Q36 9 17 6Q11 18 2 7Q-13 18-16 4Q-38 10-29-5Z',rose);smile(0,-16);dot(3,-38,7,red,ink);break;
 case 'Auto':
  draw('M-41 19V-1L-25-7-13-24H15L27-7 42-1V19Z',coral);
  draw('M-17-8-9-18H11L20-8Z',blue);ln('M2-18v10');pair(i=>pin(i*24,20,white));dot(35,5,5,yellow);break;
 case 'Flugzeug':
  draw('M-19 7-43 0-34-10-22-9 9-41Q26-49 22-28L13-15 44-6 38 3 1 2-20 26-22 40-29 43Z',white);ln('M-15 2 12-29',blue,6);break;
 case 'Zug':
  box(-38,-31,33,49,teal);box(-43,-37,43,9,red);box(-30,-20,16,16,white);box(15,-25,11,25,ink);box(-5,-9,41,27,yellow);
  for(const x of [-27,-1,24])pin(x,22,coral);ln('M-40 35H41');break;
 case 'Heißluftballon':
  draw('M-18 11-10 32H10L18 11',null);box(-12,23,24,17,orange);
  draw('M-13 15C-54-12-24-43 0-43S54-12 13 15Z',coral);draw('M-5 15Q-26-27 0-43Q26-27 5 15Z',yellow);break;
 case 'Fußball':
  dot(0,0,39,white,ink);
  for(let n=0;n<5;n++){draw('M0-15V-31M-13-35-9-27 9-27 13-35Q0-40-13-35',ink);c.rotate(Math.PI*2/5)}
  draw('M0-16 16-5 10 14-10 14-16-5Z',ink);break;
 case 'Basketball':
  dot(0,0,39,orange,ink);ln('M-39 0H39M0-39V39M-26-28Q-4 0-26 28M26-28Q4 0 26 28');glint(-15,-21);break;
 case 'Pokal':
  pair(i=>oval(28*i,-12,13,16,yellow));box(-5,12,10,19,orange);box(-22,30,44,10,brown);
  draw('M-27-33H27Q27 14 0 19Q-27 14-27-33Z',yellow);stick('Stern',0,-11,.38);break;
 case 'Skateboard':
  c.rotate(-.43);ln('M-26 0v15m52 0V0',ink,6);pair(i=>pin(i*26,19,rose));draw('M-44-13Q0-5 44-13L44-7Q43 4 25 4H-25Q-44 4-44-13',teal);stick('Glitzer',0,-26,.4);break;
 case 'Tennis':
  ln('M-32 38-1 0',ink,10);ln('M-32 38-17 20',coral,6);oval(11,-12,22,30,green,ink,.65);
  ln('M-7-17 13 1M-1-26 21-7M7-32 26-15M2-3 21-28',white,2);dot(27,25,12,yellow,ink);break;
 case 'Musik':
  draw('M-27-27 32-40V20H25V-20L-20-10V30H-27Z',violet);oval(-32,28,13,10,violet,ink,-.45);oval(19,19,13,10,rose,ink,-.45);break;
 case 'Farben':
  draw('M-15 38C-63 25-42-43 5-39S49 19 23 14Q2 7 11 25Q21 46-15 38Z',cream);
  [[-23,17,red],[-24,-5,orange],[-12,-24,green],[10,-25,teal],[25,-9,violet]].forEach(([x,y,f])=>dot(x,y,7,f));
  dot(-5,18,6,white,ink);break;
 case 'Buch':
  draw('M-43-30Q-20-33 0-22Q21-33 43-30V30Q20 25 0 36Q-18 25-43 30Z',white);ln('M0-22V36');
  for(const y of [-12,0,12])pair(i=>ln('M'+9*i+' '+y+'l'+24*i+' -3',blue));
  draw('M11-27V5L18-2 26 3V-30Z',coral);break;
 case 'Roboter':
  ln('M0-24V-40');dot(0,-39,6,coral,ink);box(-42,-9,84,21,teal);box(-33,-25,66,55,blue);box(-25,-14,50,24,ink);
  pair(i=>dot(i*13,-2,5,white));ln('M-8 17h16');break;
 case 'Tulpen':
  ln('M-25 34v-40M25 35V-5M0 41V-21M0 35L-16 20M0 30 14 16',green,5);
  for(const [x,y,f] of [[-25,0,yellow],[25,0,violet],[0,-19,coral]]){
   c.save();c.translate(x,y);draw('M-14-20-6-12 0-22 6-12 14-20Q18 7 0 8Q-18 7-14-20Z',f);c.restore()}
  break;
 case 'Osterei':
  draw('M0-42C28-42 56 39 0 39S-28-42 0-42Z',rose);
  ln('M-28 1-15-9 0 1 15-9 28 1',yellow,6);ln('M-27 18H27',teal,7);pair(i=>dot(i*10,-22,4,white));break;
 case 'Blatt':
  draw('M-5 23Q-47 15-36-38Q14-37 23 5L18 24Z',orange);ln('M-25-24 34 39M-14-11V-26M0 2H-20M10 14V-8');break;
 case 'Schneemann':
  ln('M-12 17-39-5M12 17 39-5',brown,6);dot(0,15,27,white,ink);dot(0,-19,21,white,ink);
  box(-21,-37,42,8,teal);dot(0,-43,6,teal);ln('M-21 1H21L15 25',red,9);pair(i=>dot(8*i,-20,3,ink));draw('M0-14 15-12 0-8Z',orange,orange);dot(0,15,3,ink);dot(0,27,3,ink);break;
 case 'Tannenbaum':
  box(-7,25,14,18,brown);draw('M0-36-25-7-15-7-32 11-21 11-40 31H40L21 11H32L15-7H25Z',teal);
  stick('Stern',0,-32,.35);dot(2,-7,4,red);dot(-11,7,5,yellow);dot(16,18,5,rose);dot(-15,22,4,violet);break;
 }
}
const themes=[
 ['Tiere','Katze','Hund','Hase','Panda','Fuchs'],
 ['Natur','Dino','Biene','Pilz','Schmetterling','Regenbogen'],
 ['Am Meer','Wal','Fisch','Insel','Boot','Krabbe'],
 ['Weltraum','Astronaut','Rakete','Planet','Komet','Ufo'],
 ['Zauberwelt','Einhorn','Schloss','Drache','Zauberstab','Mond'],
 ['Geburtstag','Torte','Geschenk','Hut','Ballon','Eis'],
 ['Unterwegs','Abenteuer','Auto','Flugzeug','Zug','Heißluftballon'],
 ['Sport','Fußball','Basketball','Pokal','Skateboard','Tennis'],
 ['Hobbys','Herz','Musik','Farben','Buch','Roboter'],
 ['Jahreszeiten','Tulpen','Osterei','Blatt','Schneemann','Tannenbaum']
];
const friends=[
 ['Herz','Blume','Schmetterling','Stern','Pilz'],
 ['Wolke','Blume','Blatt','Tulpen','Sonne'],
 ['Fisch','Wal','Sonne','Wolke','Fisch'],
 ['Planet','Stern','Komet','Mond','Astronaut'],
 ['Regenbogen','Krone','Schloss','Stern','Wolke'],
 ['Ballon','Hut','Torte','Geschenk','Sonne'],
 ['Sonne','Heißluftballon','Wolke','Wolke','Sonne'],
 ['Stern','Pokal','Krone','Glitzer','Sonne'],
 ['Blume','Herz','Regenbogen','Mond','Planet'],
 ['Biene','Hase','Pilz','Wolke','Geschenk']
];
const demo={name:'Abenteuer',items:[sticker('Sonne',495,133,224,10),sticker('Glitzer',105,245,114,-10),sticker('Regenbogen',119,739,190,-15),sticker('Glitzer',547,589,96,10),{kind:'text',x:396,y:721,size:86,angle:-7,font:'Hand',color:white,text:'Abenteuer!'}]};
const worlds=themes.map(([title,...names],n)=>({title,entries:names.map((name,i)=>{
 if(name==='Abenteuer')return demo;
 const friend=friends[n][i],spark=['Glitzer','Herz','Stern','Blume','Glitzer'][n%5];
 const [x,y,r,s,fx,fy,fs,sx,sy,gx,gy]=[
  [130,724,-8,234,507,126,180,85,175,541,690],
  [493,714,9,242,126,131,204,552,211,213,94],
  [149,144,-5,249,500,714,216,65,667,520,104],
  [489,133,12,208,149,722,224,325,73,407,772],
  [317,723,0,249,129,129,191,533,140,112,730]
 ][(i+n)%5];
 return {name,frame:(n+i)%3===0?1+(n+i)%4:0,items:[
   sticker(name,x,y,s,r),sticker(friend,fx,fy,fs,-r),sticker(spark,sx,sy,97,-15),sticker('Glitzer',gx,gy,94,12)
 ]}
})}));
