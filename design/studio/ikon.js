// Geometri asli untuk contoh ikon. Semua bentuk memakai ruang lokal 100 × 100.
const {canvas,save,Path2D,T,pi,lin,rad,fill,stroke,rect,arc,circle,oval,ring,line,shadow,flat,txt,block,shape,glass} = require('./material')
const bases={
 Telusuri:['#b678fa','#5639d9'],SIM:['#fe8e60','#f32755'],Web:['#44cbf9','#0660ca'],
 Kalender:['#ffffff','#f4f5f9'],Galeri:['#ffffff','#f4f5ff'],Kamera:['#eff0f4','#a2a6b1'],Jam:['#363638','#0c0d11'],
 Email:['#39d9ff','#0060fc'],Catatan:['#fff','#f4f4f6'],Peta:['#dff5ed','#c0e8fe'],Cuaca:['#39b9fc','#0743a7'],
 File:['#ffffff','#edf1fc'],'Play Store':['#fff','#edf1f9'],Pengaturan:['#e0e2e9','#878b94'],
 WhatsApp:['#55ee7b','#05b942'],Instagram:['#7025fb','#f70b6d','#ff8522'],YouTube:['#ffffff','#f3f5ff'],Spotify:['#242628','#050507'],
 Telepon:['#66f679','#08bd38'],Pesan:['#69c8ff','#0560f9'],Chrome:['#fff','#f0f1f6'],Musik:['#ff6671','#f70940'],
 Kalkulator:['#444751','#090a0f'],Perekam:['#383a43','#0e0e15'],Kompas:['#383941','#050507'],Kontak:['#f2eee4','#c3c1b7'],
 Pemindai:['#45deeb','#0d6cfa'],Unduhan:['#5de5a1','#00aa79'],Radio:['#ff9e46','#fb383a'],Senter:['#3a465e','#0c101c'],Terjemah:['#377efa','#1230a0'],
 Telegram:['#4fc2fb','#148ad4'],Video:['#c98dff','#6741ea'],Kesehatan:['#fff','#e7edfa'],Buku:['#ffb944','#ff6703'],Dompet:['#30323b','#101015'],
}
const cache=new Map()
function art(name,mode){
 let key=name+'-'+mode
 if(cache.has(key))return cache.get(key)
 const c=canvas(340,340);c.scale(3.4,3.4)
 const C=mode==='clear',D=mode==='dark',Tn=mode==='tinted',mono=C||Tn
 const bg=bases[name], black='#10151f'
 const v=(...cs)=>lin(c,50,0,50,100,...cs)
 const paint=(a,b=a,alpha=1)=>mono?(Tn?T.color.tint:'#ffffff')+Math.round(255*alpha).toString(16).padStart(2,'0'):D?b:a
 const white=mono? v(paint('',null,1),paint('',null,.95),paint('',null,.55)):v('#fff','#fff','#d8eaff')
 const ice=Tn?v('#cffaff',T.color.tint,'#21acff'):v('#fff','#fffffff9','#ffffff85')
 const m=shape(0,0,100,100,43)
 const ink=paint(black,'#fff'), accent=paint('#007aff','#52b7ff',.78)
 const l=(...a)=>line(c,...a),f=(...a)=>fill(c,...a),s=(...a)=>stroke(c,...a),o=(...a)=>circle(c,...a),rr=(...a)=>rect(c,...a)
 const glint=(x,y,r,col='#ffffff')=>o(x,y,r,rad(c,x,y,r,col,col.slice(0,7)+'00'))
 function lift(fn,d=.26){block(c,()=>{shadow(c,'rgba(0,18,51,'+d+')',5,2);fn()})}
 function spin(n,fn,dir=2*pi){for(let i=0;i<n;i++)block(c,()=>{c.translate(50,50);c.rotate(i*dir/n);c.translate(-50,-50);fn(i)})}
 function handset(x,y,z,col){block(c,()=>{c.translate(x,y);c.scale(z,z);f('M-31 -27 Q-27 -32 -23 -32 C-20 -32 -15 -28 -12 -22 L-8 -15 C-6 -11 -8 -9 -12 -6 L-15 -3 C-12 3 -4 12 4 15 L9 10 Q12 7 16 9 L28 16 Q34 20 31 25 Q25 36 13 32 C-6 27 -28 6 -32 -14 Q-34 -22 -31 -27Z',col)})}
 c.save();c.clip(m)
 if(!C)f(m,D||Tn?v('#35353a','#1c1d21','#101013'):v(...bg))
 switch(name){
  case 'Telusuri': {
   lift(()=>{ring(c,43,42,24,paint('#fff','#b694ff'),8.5);l(61,60,81,80,paint('#fff','#b694ff'),10)})
   glint(35,34,11,'#ffffff');break}
  case 'SIM': {
   lift(()=>f('M24 22Q24 14 32 14H57L77 34V78Q77 86 69 86H32Q24 86 24 78Z',D?v('#ff9670','#ff3950'):white))
   rr(33,43,35,31,paint('#ff8055','#ffdd97',.56),6)
   const col=paint('#fff1d9','#d64949',.87)
   l(45,44,45,73,col,2);l(57,44,57,73,col,2);l(34,58,44,58,col,2);l(58,58,67,58,col,2);break}
  case 'Web': {
   const col=D?v('#72ecff','#148cff'):white
   ring(c,50,50,34,col,5)
   s('M50 16C29 30 29 70 50 84C71 70 71 30 50 16Z',col,4)
   l(19,39,81,39,col,4);l(19,61,81,61,col,4);break}
  case 'Kalender':
   txt(c,'SELASA',50,26,13.8,690,paint('#f13136','#ff5757'));txt(c,'22',49,84,66,365,ink);break
  case 'Galeri':{
   const colors=['#ff9525','#ffcb00','#87ca13','#00b995','#009bff','#7566ee','#dc3fb6','#ff4757']
   spin(8,i=>{c.translate(50,50);c.rotate(.085);c.globalAlpha=mono?.8:.91
    const col=colors[i];const g=mono?lin(c,0,-40,0,-3,paint('',null,.97),paint('',null,.32)):lin(c,0,-40,0,-3,col,col+'cc')
    const petal='M0 -40 C15 -40 15 -15 3 -5 Q0 -2 -3 -5 C-16 -16 -14 -40 0 -40Z'
    f(petal,g);s(petal,'#ffffff64',.65)
   });break}
  case 'Kamera':{
   const lens=(r,...z)=>o(50,51,r,lin(c,29,13,69,89,...z))
   lift(()=>lens(40,...(mono?['#ffffffbb','#ffffff28']:['#383b46','#10131d','#777e8a'])))
   lens(37,...(mono?['#739abb66','#05163250']:['#111319','#494b5c','#0a0b12']))
   ring(c,50,51,34,'#ffffff48',.6);ring(c,50,51,31,'#0506126b',1.5)
   o(50,51,28,rad(c,44,42,36,...(mono?['#f4ffff80','#ffffff0a','#ffffff63']:['#435c91','#191a37','#020616','#254878'])))
   o(50,51,16,rad(c,50,52,17,...(mono?['#adcaff1a','#09152b60']:['#102852','#04061a','#030615','#1b396b'])))
   s(arc(50,51,24,.26,1.65),lin(c,49,75,73,53,'#ffffff00',paint('#7eacff'), '#ffffff00'),3.2)
   glint(36,35,13,paint('#79baff'));glint(60,66,8,paint('#7a87ff'));glint(70,39,6,paint('#af65d2'))
   oval(c,36,35,5,3,'#fff',-.9);o(48,45,2.5,'#ffffffa2');o(85,15,3,paint('#292a35','#c6cadc'));break}
  case 'Jam':{
   o(50,50,44,paint('#fcfdff','#141516',.15))
   const col=paint(black,'#fff')
   spin(60,i=>{l(50,8,50,i%5===0?12:10,col,i%5===0?1.5:.55)})
   for(let n=1;n<=12;n++)txt(c,n+'',50+31*Math.sin(n*pi/6),53.9-31*Math.cos(n*pi/6),11.5,580,col)
   l(50,50,33,43.5,col,4.4);l(50,50,21,63,col,3.1);o(50,50,3.3,col)
   l(44,54,82,29,paint('#ff6f00','#ff912f',.72),1.2);o(50,50,1.7,paint('#ff8100','#ff7522'));break}
  case 'Email':{
   const flap='M16 26 Q16 24 22 24 H78 Q84 24 84 26 L53 54 Q50 57 47 54Z'
   lift(()=>rr(13,24,74,53,paint(v('#ebf6fe','#acd5ff'),v('#91ebff','#027bff'),.55),8))
   f('M14 73L42 48H58L86 73Q84 77 78 77H22Q16 77 14 73Z',paint(v('#bfdfff','#fff'),v('#0c75ff','#58ccff'),.52))
   lift(()=>f(flap,D?v('#79edff','#148af9'):white));break}
  case 'Catatan':
   rr(0,0,100,28,paint(v('#ffdf60','#ffbd00'),'#ffcf34',.83))
   for(let i=0;i<19;i++)l(i*5.6,28,i*5.6,31,'#00000045',1)
   for(let y of [45,62,79])l(0,y,100,y,paint('#9fa2ab','#82828b',.65),.85)
   break
  case 'Peta':{
   f('M0 0H61L47 40L0 67Z',paint('#5cd989','#269951',.21))
   f('M100 33L76 42L68 102H100Z',paint('#58c4ff','#0b6fae',.38))
   l(8,4,67,103,paint('#fff','#6b707d',.63),13);l(75,-1,45,105,paint('#fff','#8b919d',.6),10)
   l(-5,75,103,19,paint('#fff','#777b8a',.5),18);l(-5,75,103,19,paint('#ffd44a','#ffc336',.45),10)
   lift(()=>o(49,51,25,paint('#fff','#eee',.95)));o(49,51,22,paint(v('#5eceff','#0474ff'),'#047dfa',.1))
   f('M49 33 L63 65 L49 58 L35 65Z',mono?'#376a9c':'#fff');break}
  case 'Cuaca':{
   o(65,37,21,Tn?v('#00dfff','#138afa'):mono?lin(c,65,16,65,55,'#ffffffcc','#ffffff55'):lin(c,65,17,65,55,'#fff891','#ffcb18','#ff9905'))
   const p='M26 77 C5 77 4 48 21 46 C23 24 52 22 59 43 C84 39 91 76 68 77Z'
   lift(()=>f(p,Tn?ice:mono?lin(c,40,29,40,78,'#fffffffb','#ffffffd4','#ffffff61'):lin(c,40,29,40,78,'#fff','#fffdf7','#e4f4ffec','#85c2f5ae')))
   s(p,'#ffffff9a',.8);break}
  case 'File':{
   lift(()=>f('M12 30Q12 23 19 23H38Q41 23 45 28L49 31H81Q88 31 88 38V72Q88 79 81 79H19Q12 79 12 72Z',paint('#0984ee','#0269e3',.75)))
   rr(15,34,70,30,'#ffffffd1',5);lift(()=>rr(12,37,76,42,mono?ice:lin(c,50,38,50,80,'#63dfff','#2caffe','#0274e4'),6),.22);break}
  case 'Play Store':{
   const parts=['M24 14L61 50L24 86Q20 85 20 81V19Q20 16 24 14Z','M24 14Q27 12 31 15L72 39L61 50Z','M24 86Q27 88 31 85L72 61L61 50Z','M61 50L72 39L83 45Q90 50 83 55L72 61Z']
   parts.forEach((p,i)=>f(p,paint(['#3fa2ff','#26bd6b','#f44150','#ffbf00'][i],['#3fa2ff','#26d16b','#fc4350','#ffbf00'][i],[.9,.6,.48,1][i])));break}
  case 'Pengaturan':{
   const steel=mono?ice:lin(c,23,16,63,92,'#fafcff','#969aa5','#e6e9ef','#8a909a')
   lift(()=>o(50,50,43,paint('#40454e','#101117',.11)))
   ring(c,50,50,42,steel,1.8)
   spin(48,()=>l(50,10,50,16,steel,1.55))
   spin(12,()=>{rr(46,16,8,13,steel,1.8)})
   ring(c,50,50,25,steel,8);ring(c,50,50,23,'#ffffffa8',1)
   spin(3,()=>f('M45 29H55L52 42H48Z',steel))
   ring(c,50,50,11,steel,4.8);ring(c,50,50,7,'#00000059',1);break}
  case 'WhatsApp':{
   const col=paint('#fff','#2ce56e')
   lift(()=>{s('M21 81 L25 66 A32 32 0 1 1 36 77 Z',col,5);handset(51,49,.535,col)});break}
  case 'Instagram':{
   const p=shape(18,18,64,64,24,2.5)
   if(!mono&&!D){o(15,103,97,rad(c,18,100,90,'#ffe671','#ff9723','#ff2438c9','#f9007d00'));o(89,46,61,rad(c,89,46,60,'#ff1464','#fb006900'))}
   const col=D?v('#d545ff','#ff1c78','#ff9f23'):white
   s(p,col,6);ring(c,50,50,15.5,col,6);o(68,32,4,col);break}
  case 'YouTube':
   lift(()=>f(shape(10,22,80,56,19,2.55),paint(v('#fa2537','#f60008'),'#ff142a',.87)),.12)
   f('M43 38L64 50L43 62Z',mono?'#4178ad':'#fff');break
  case 'Spotify':{
   o(50,50,39,paint('#23e26a','#1ed760',.93))
   for(let j=0;j<3;j++){const y=37+12*j;s('M'+(25+j*3)+' '+y+' Q50 '+(y-8+j*1.7)+' '+(76-j*3)+' '+(y+5),mono?'#39658e':'#0b1814',7-1.2*j)}
   break}
  case 'Telepon':lift(()=>handset(50,50,1.04,D?v('#60f77d','#13c737'):white));break
  case 'Pesan':
   lift(()=>f('M50 17 C72 17 88 30 88 49 C88 70 65 85 41 79 Q32 86 19 85 Q26 78 26 73 C17 67 12 60 12 49 C12 31 29 17 50 17Z',D?v('#7cdbff','#0588ff'):white));break
  case 'Chrome':{
   const colors=['#ff423b','#ffc229','#10b562']
   spin(3,i=>f('M15.36 30A40 40 0 0 1 84.64 30L50 30A20 20 0 0 0 32.68 60Z',paint(colors[i],colors[i],[1,.7,.5][i])))
   o(50,50,20,paint('#fff','#303034',.4));o(50,50,16.5,paint('#1885fa','#3496ff',.97));break}
  case 'Musik':{
   const col=D?v('#ff6b75','#ff113e'):white
   lift(()=>f('M36 32Q36 27 41 26L74 19Q78 18 78 23V66C78 79 58 83 56 74Q54 65 66 63L72 62V36L42 42V73C42 86 20 90 20 79Q19 71 30 69L36 68Z',col));break}
  case 'Kalkulator':{
   rr(18,13,64,14,paint('#18191d','#111',.27),6)
   for(let j=0;j<3;j++)for(let i=0;i<3;i++)o(27+i*23,41+j*20,8.15,i===2?paint('#ff9c04','#ff9b00',1):i===1?paint('#e8ebef','#eee',.8):paint('#96999e','#9f9fa3',.49))
   break}
  case 'Perekam':{
   const heights=[8,16,29,17,35,28,55,32,78,50,23,47,15,8,28,46,20,6,17,10,6]
   heights.forEach((h,i)=>l(6+i*4.4,50-h/2,6+i*4.4,50+h/2,i===8?accent:i<12?paint('#ff5735','#ff5735',1):paint('#fff','#fff',.56),2.4));break}
  case 'Kompas':{
   spin(72,i=>l(50,10,50,i%6?13:17,'#ffffffe5',i%6?.7:1.4))
   l(24,50,76,50,'#ffffff98',.8);l(50,24,50,76,'#ffffff98',.8)
   f('M66 18L57 53L43 47Z',paint('#ff4439','#ff4835',1));f('M34 82L57 53L43 47Z',paint('#fff','#fff',.52));o(50,50,3,'#ffffffbe');break}
  case 'Kontak':{
   ;['#389bff','#ff983a','#41d15c'].forEach((z,i)=>rr(88,9+29*i,13,29,paint(z,z,.5+.2*i)))
   o(45,50,36,paint('#a09d96','#8c8b88',.25));o(45,40,15,'#fff')
   f('M18 71C27 50 63 50 72 71Q45 99 18 71Z','#fff');break}
  case 'Pemindai':
   spin(4,()=>s('M18 37 V26 Q18 18 26 18H37',white,6))
   for(let i of [32,39,48,53,61,67])l(i,34,i,66,'#ffffffe0',i%2?2:4)
   l(13,50,87,50,paint('#84fff7','#84fff7'),3);break
  case 'Unduhan':
   s('M50 15V58M32 41L50 60L68 41M19 63V72Q19 80 27 80H73Q81 80 81 72V63',white,8);break
  case 'Radio':
   s('M26 35L70 13',white,4);rr(14,32,72,48,white,9);o(39,56,16,paint('#fe542c','#f63424',.36))
   for(let i=0;i<3;i++)l(62,46+i*10,75,46+i*10,paint('#ff6f29','#ff6920',.35),3);break
  case 'Senter':
   f('M32 26H68V39L61 49V78Q61 83 56 83H44Q39 83 39 78V49L32 39Z',white)
   o(50,57,5,paint('#455467','#455467',.25));rr(32,17,36,6,white,3);break
  case 'Terjemah':
   rr(12,14,55,53,white,12);txt(c,'A',38,53,34,660,'#2164c9')
   rr(39,41,50,47,paint('#131a45','#474851',.53),11)
   s('M51 56H77 M64 51V55 M71 56Q68 69 52 76 M56 60Q63 71 75 76','#fff',3.3);break
  case 'Telegram':lift(()=>f('M14 44L78 19Q86 16 84 24L72 78Q71 84 64 80L40 63Q37 60 41 56L68 32L31 55L14 50Q8 47 14 44Z',white));break
  case 'Video':lift(()=>f('M33 20 Q29 19 29 26V74Q29 81 36 79L79 54Q85 50 79 46Z',white));break
  case 'Kesehatan':f('M50 82Q11 58 13 35C15 15 40 12 50 29C60 12 85 15 87 35Q89 58 50 82Z',v('#ff816c','#fa0949'));break
  case 'Buku':f('M15 24Q32 20 48 30V79Q34 70 15 73ZM85 24Q68 20 52 30V79Q66 70 85 73Z',white);break
  case 'Dompet':
   ;['#ffc332','#5acaef','#fc5a47','#4bd986','#585866'].forEach((z,i)=>rr(12,14+10*i,76,32,z,7));break
  default: throw Error('Belum ada ikon '+name)
 }
 if(!C){
  f(m,lin(c,39,0,55,98,'#ffffff1f','#ffffff00','#0000130b'))
  s(m,lin(c,9,1,79,99,'#ffffffd7','#ffffff24','#ffffff68'),1.95)
  s(m,lin(c,10,1,71,91,'#ffffff84','#ffffff00','#ffffff05'),4.3)
 }
 if(C){ c.globalCompositeOperation='destination-in'; f(m,lin(c,48,12,54,94,'#ffffffff','#ffffffdd','#ffffff91'));c.globalCompositeOperation='source-over'; } c.restore();cache.set(key,c.canvas);return c.canvas
}
function icon(c,bg,name,x,y,z,mode='light'){
 let br=Math.round(.43*z), m=shape(x,y,z,z,br)
 if(name==='Alat'){
  glass(c,bg,x,y,z,z,br,'clear',{milk:mode==='dark'?.18:.26,shade:.1})
  T.utilities.forEach((a,i)=>{
   const size=Math.round(.207*z),u=Math.round(x+.145*z+i%3*z*.252),v=Math.round(y+.145*z+Math.floor(i/3)*z*.252)
   if(mode==='clear')fill(c,shape(u,v,size,size,size*.43),'#ffffff30')
   c.drawImage(art(a,mode),u,v,size,size)
  });return
 }
 if(mode==='clear')glass(c,bg,x,y,z,z,br,'clear')
 else block(c,()=>{
  shadow(c,'#03123242',z*.083,z*.04);fill(c,m,'#1927488c')
  shadow(c,'#00083325',z*.022,z*.018);fill(c,m,'#0b244159')
 })
 c.drawImage(art(name,mode),x,y,z,z)
}
module.exports={art,icon}
