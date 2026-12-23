// Ekspor papan desain 1080 × 2340. Hanya untuk tinjauan visual.
const {canvas,loadImage,save,T,root,W,H,pi,lin,rad,fill,stroke,rect,circle,arc,ring,line,shadow,flat,txt,font,block,shape,blur,field,glass,clamp} = require('./material')
const {icon,art}=require('./ikon')
const {join}=require('node:path')
const {grid:G,search:S,dock:D,color:K,type:F}=T
function clone(c){const v=canvas();v.drawImage(c.canvas,0,0);return v}
function shade(c,col){rect(c,0,0,W,H,col)}
function magnify(c,x,y,size,col='#fff'){
 const s=size/40;ring(c,x-3*s,y-3*s,13*s,col,4*s);line(c,x+7*s,y+7*s,x+18*s,y+18*s,col,4.5*s)
}
function caption(c,bg,t,x,y,limit=G.labelWidth,style=F.label){
 const k=clamp((bg.at(x,y-12)-.41)*2.8)
 block(c,()=>{
  c.translate(x,y-11);c.scale(1,.37)
  circle(c,0,0,148,rad(c,0,0,148,'rgba(4,19,60,'+(.09+k*.32)+')','#031b4900'))
 })
 block(c,()=>{shadow(c,'#00102fc0',8,3);txt(c,t,x,y,...style,K.paper,'center',limit)})
}
function system(c,keyboard=false){
 // Ilustrasi area sistem. Jam dan simbol hanya ilustrasi komposisi.
 block(c,()=>{
  shadow(c,'#00173531',4,1);txt(c,'9:41',178,104,47,670,'white')
  flat(c)
  for(let i=0;i<4;i++)rect(c,767+i*15,102-i*8-11,11,11+i*8,'#fff',3)
  const wifi=(outer,inner)=>{const p=new (require('./material').Path2D)()
   p.arc(864,104,outer,-pi*.743,-pi*.257)
   if(inner)p.arc(864,104,inner,-pi*.257,-pi*.743,true)
   else p.lineTo(864,104)
   p.closePath();fill(c,p,'#fff')}
  wifi(38,30);wifi(25,17);wifi(12,0)
  // Ilustrasi bentuk baterai penuh, tanpa persentase.
  const body=new (require('./material').Path2D)()
  body.roundRect(909,68,67,34,10)
  stroke(c,body,'#ffffff77',3)
  rect(c,913,72,59,26,'#fff',6.5)
  fill(c,'M981 78 C989 80 989 90 981 92Z','#ffffff98')
  rect(c,407,2307,266,11,keyboard?'#41454b':'#ffffffdb',6)
 })
}
function grid(c,bg,mode,top=G.top,step=G.step){
 T.home.forEach((a,i)=>{
  const x=G.centers[i%4],y=top+Math.floor(i/4)*step
  icon(c,bg,a,x-G.size/2,y,G.size,mode)
  caption(c,bg,a,x,y+G.labelBaseline)
 })
}
function landing(wall,mode,dots=false){
 const c=clone(wall),bg=field(wall)
 grid(c,bg,mode)
 const dark=mode==='dark'
 glass(c,bg,D.x,D.y,D.width,D.height,D.corner,'dock',{dark})
 T.shortcuts.forEach((a,i)=>icon(c,bg,a,D.centers[i]-G.size/2,D.y+(D.height-G.size)/2,G.size,mode))
 if(dots){
  glass(c,bg,468,1853,144,70,35,'pill',{n:2,dark})
  for(let i=0;i<S.dots;i++)circle(c,540+(i-(S.dots-1)/2)*32,1888,8,i===0?'#fff':'#ffffff63')
 }else{
  glass(c,bg,S.x,S.y,S.width,S.height,S.corner,'pill',{n:2,dark})
  magnify(c,496,1886,36);txt(c,'Cari',567,1900,36,550)
 }
 return c
}
async function wall(name){
 const a=await loadImage(join(root,'aset/master/selat-'+name+'.png')),c=canvas()
 const sc=Math.max(W/a.width,H/a.height)
 console.log(name,a.width,a.height)
 c.drawImage(a,(W-a.width*sc)/2,(H-a.height*sc)/2,a.width*sc,a.height*sc)
 save(c,'aset/Selat-'+name+'.png');return c
}
function publish(c,id,ime=false){
 const v=clone(c);system(v,ime)
 save(v,'mockup/'+id+'.png')
 const th=canvas(486,1053);th.drawImage(v.canvas,0,0,486,1053);save(th,'pratinjau/'+id+'.png')
 console.log(id)
}
function overlay(home,sigma,depth){
 const base=blur(home,sigma);shade(base,'rgba(4,18,53,'+depth+')')
 return {c:clone(base),bg:field(base)}
}
function folder(home){
 const {c,bg}=overlay(home,54,.27)
 block(c,()=>{shadow(c,'#0315384a',19,7);txt(c,'Alat',540,550,...F.folder)})
 glass(c,bg,68,647,944,953,177,'folder',{shade:.18})
 T.utilities.forEach((t,i)=>{
  let x=256+(i%3)*284,y=729+Math.floor(i/3)*282
  icon(c,bg,t,x-87,y,174);caption(c,bg,t,x,y+221,260)
 })
 return c
}
function library(day){
 const {c,bg}=overlay(day,24,.14)
 glass(c,bg,64,158,952,131,65,'pill',{n:2,milk:.19,shade:.13})
 magnify(c,340,222,49)
 txt(c,'Pustaka Aplikasi',582,240,46,510)
 const categories=[
  ['Saran',['WhatsApp','Kamera','Galeri','Chrome']],
  ['Baru Ditambahkan',['Video','Spotify','Peta',['Buku','Telegram','Terjemah','Kompas']]],
  ['Sosial',['Instagram','Pesan','Telepon',['WhatsApp','Telegram','Kontak','Email']]],
  ['Utilitas',['Pengaturan','Kalkulator','Jam',['Pemindai','Kompas','Unduhan','Senter']]],
  ['Kreativitas',['Kamera','Galeri','Perekam','Video']],
  ['Produktivitas',['File','Catatan','Kalender',['Terjemah','Dompet','Email','Chrome']]],
  ['Hiburan',['Musik','YouTube','Radio','Spotify']],
  ['Informasi',['Buku','Cuaca','Peta','Kesehatan']]
 ]
 categories.forEach(([title,apps],i)=>{
  let x=64+i%2*502,y=370+Math.floor(i/2)*554
  glass(c,bg,x,y,450,450,113,'tile')
  apps.forEach((a,k)=>{
   const u=x+35+k%2*206,v=y+35+Math.floor(k/2)*206
   if(Array.isArray(a))a.forEach((b,j)=>icon(c,bg,b,u+j%2*95,v+Math.floor(j/2)*95,79))
   else icon(c,bg,a,u,v,174)
  })
  if(y+504<H)caption(c,bg,title,x+225,y+501,459,F.category)
 })
 rect(c,0,2170,W,170,lin(c,0,2170,0,2340,'#011a4200','#011a428c'))
 return c
}
function keyboard(c,y){
 // Contoh keyboard Android statis. Tata letak IME sebenarnya ditentukan pengguna.
 const gray='#43474f',base='#dce0e7'
 rect(c,0,y,W,H-y,base)
 const key=(x,top,w,t,shade='#fff',col=gray,size=58)=>{
  rect(c,x,top+3,w,117,'#b7bdc7',17)
  rect(c,x,top,w,117,shade,17)
  if(t)txt(c,t,x+w/2,top+76,size,430,col)
 }
 const keys=['qwertyuiop','asdfghjkl','zxcvbnm']
 keys.forEach((row,j)=>{
  const x=(W-106*row.length)/2
  Array.from(row).forEach((letter,i)=>key(x+106*i+6,y+44+j*152,94,letter))
 })
 const a=y+348,b=y+500
 key(16,a,129,'','#bcc4d0')
 stroke(c,'M54 '+(a+58)+'l27 -27 27 27 h-14 v30 h-26 v-30Z',gray,5)
 key(935,a,129,'','#bcc4d0')
 block(c,()=>{c.translate(1001,a+58);stroke(c,'M-35 0L-17 -24H32V24H-17Z M-4 -10L15 10M-4 10L15 -10',gray,4.5)})
 key(16,b,164,'?123','#bcc4d0',gray,39)
 key(194,b,101,',','#cbd1db')
 key(308,b,464,'Bahasa Indonesia','#fff','#636974',34)
 key(786,b,101,'.','#cbd1db')
 key(900,b,164,'',K.selection)
 magnify(c,980,b+57,54)
}
function spotlight(home){
 const {c,bg}=overlay(home,63,.34)
 txt(c,'Saran aplikasi',79,193,...F.title,'#fff','left')
 glass(c,bg,49,235,982,581,116,'tile',{milk:.13,shade:.15})
 ;['WhatsApp','Galeri','Spotify','Kamera','Chrome','Peta','Catatan','File'].forEach((a,i)=>{
  const x=189+i%4*234,y=289+Math.floor(i/4)*269
  icon(c,bg,a,x-87,y,174)
  caption(c,bg,a,x,y+219,223)
 })
 txt(c,'Pencarian terakhir',79,921,...F.title,'#fff','left')
 txt(c,'Hapus',1001,919,39,520,'#d9f6ff','right')
 glass(c,bg,49,965,982,396,89,'tile',{milk:.1,shade:.22})
 ;['Kalkulator','Instagram','YouTube'].forEach((a,i)=>{
  const y=1031+i*132
  icon(c,bg,a,99,y-42,84)
  txt(c,a,224,y+16,...F.control,'white','left')
  if(i!==2)line(c,222,y+66,978,y+66,'#ffffff47',1.6)
  stroke(c,arc(939,y,22,-pi*.76,pi*1.03),'#ffffffbd',4)
  line(c,939,y,939,y-11,'#ffffffbd',3.5);line(c,939,y,948,y+6,'#ffffffbd',3.5)
 })
 glass(c,bg,48,1430,826,135,67,'pill',{n:2,milk:.18,shade:.37})
 magnify(c,123,1498,54)
 rect(c,181,1465,5,66,'#8ae9ff',3);txt(c,'Cari aplikasi',198,1514,47,445,'#ffffffcf','left')
 glass(c,bg,896,1430,136,136,68,'pill',{n:2,shade:.36})
 line(c,944,1478,984,1518,'#fff',6);line(c,984,1478,944,1518,'#fff',6)
 keyboard(c,1610);return c
}
function settings(page,day){
 const home=clone(page);home.drawImage(day.canvas,0,0,W,1300,0,0,W,1300);grid(home,field(day),'light',160,248);const c=clone(home),bg=field(home)
 const left=32,top=1194
 glass(c,bg,left,top,1016,1070,128,'sheet',{shade:.4,milk:.135})
 const cy=1314
 circle(c,148,cy,53,'#ffffff26')
 line(c,131,cy-17,165,cy+17,'#fff',6);line(c,165,cy-17,131,cy+17,'#fff',6)
 txt(c,'Sesuaikan',540,1332,...F.title)
 circle(c,932,cy,53,lin(c,930,1260,930,1368,'#49baff','#0076ff'))
 stroke(c,'M909 1314l16 16 31 -34','#fff',7)
 ;['Terang','Gelap','Bening','Berwarna'].forEach((t,i)=>{
  let x=200+227*i,y=1428
  if(!i)stroke(c,shape(x-93,y-16,186,186,79),'#ffffff',6)
  if(i===2){
   const p=shape(x-77,y,154,154,66)
   fill(c,p,lin(c,x,y,x,y+154,'#bfeaff64','#71e1ff31'))
   stroke(c,p,lin(c,x-33,y,x+33,y+154,'#ffffffcc','#ffffff20','#ffffff7e'),2.4)
   c.drawImage(art('Cuaca','clear'),x-77,y,154,154)
  }else icon(c,bg,'Cuaca',x-77,y,154,['light','dark','clear','tinted'][i])
  if(i===0)rect(c,x-88,1617,176,67,'#ffffff2b',33)
  txt(c,t,x,1664,36,i===0?650:490,'#fff')
 })
 rect(c,85,1740,910,451,'#081a363d',64)
 function row(y,t,value){
  txt(c,t,137,y+15,43,510,'white','left')
  if(value)txt(c,value,865,y+14,39,460,'#ffffffd4','right')
  stroke(c,'M909 '+(y-16)+'l16 16 -16 16','#ffffffb0',5)
  line(c,138,y+75,948,y+75,'#ffffff40',1.4)
 }
 row(1815,'Wallpaper','Selat')
 block(c,()=>{c.clip(shape(651,1771,75,88,26));c.drawImage(day.canvas,0,1152,1080,1080,651,1771,75,88)})
 row(1965,'Paket ikon','Glastra')
 txt(c,'Mode hemat',137,2130,43,510,'white','left')
 rect(c,789,2073,150,85,'#ffffff48',43)
 block(c,()=>{shadow(c,'#00000040',6,3);circle(c,832,2115,36,'white')})
 return c
}
async function main(){
 const day=await wall('siang'),night=await wall('malam')
 const home=landing(day,'light')
 publish(home,'01-Beranda')
 publish(landing(night,'dark'),'02-Gelap')
 publish(landing(day,'clear'),'03-Bening')
 publish(spotlight(home),'04-Pencarian',true)
 publish(library(day),'05-Pustaka')
 publish(folder(home),'06-Folder')
 publish(settings(home,day),'07-Sesuaikan')
// Ringkasan dua baris untuk membandingkan tampilan tanpa bingkai perangkat.
async function board(){
 const v=canvas(1900,2100)
 rect(v,0,0,1900,2100,'#0b1019')
 const files=["01-Beranda","02-Gelap","03-Bening","04-Pencarian","05-Pustaka","06-Folder","07-Sesuaikan"]
 const labels=['Beranda','Gelap','Bening','Pencarian','Pustaka Aplikasi','Folder','Kustomisasi']
 const gx=63
 function note(str,y,size,col='#f6f8ff',w=500){txt(v,str,gx,y,size,w,col,'left')}
 note('DESAIN     /     01',125,24,'#89d6f6',660)
 note('Glastra',260,88,'#f5f8ff',650)
 note('Tinjauan visual',321,39,'#a9b9d1',450)
 line(v,gx,392,418,392,'#344154',2)
 note('Galaxy A15 4G',457,32)
 note('1080 × 2340 px',505,31,'#a9b9d1',430)
 note('Android 16  ·  One UI 8',551,29,'#a9b9d1',430)
 note('Wallpaper Selat',748,30)
 block(v,()=>{v.clip(shape(gx,779,166,113,29));v.drawImage(day.canvas,0,950,W,1100,gx,779,166,113)})
 block(v,()=>{v.clip(shape(gx+188,779,166,113,29));v.drawImage(night.canvas,0,950,W,1100,gx+188,779,166,113)})
 for(let i=0;i<files.length;i++){
  const img=await loadImage(join(root,'mockup/'+files[i]+'.png'))
  const x=61+(i+1)%4*456,y=64+Math.floor((i+1)/4)*1008
  block(v,()=>{v.clip(shape(x,y,408,884,45));v.drawImage(img,x,y,408,884)})
  txt(v,'0'+(i+1),x+3,y+936,23,530,'#86cfea','left')
  txt(v,labels[i],x+55,y+937,30,550,'#f1f6ff','left')
 }
 save(v,'Ringkasan.png')
 const sm=canvas(950,1050);sm.drawImage(v.canvas,0,0,950,1050);save(sm,'pratinjau/Ringkasan.png')
}
await board()
}
main().catch(e=>{console.error(e);process.exitCode=1})
