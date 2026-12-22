// Studio grafis untuk ekspor gambar statis. Koordinat dalam piksel kanvas.
const {createCanvas, loadImage, GlobalFonts, Path2D} = require('@napi-rs/canvas')
const T = require('./tokens.json')
const {join} = require('node:path')
const fs = require('node:fs')
const root = join(__dirname, '..')
const W=T.canvas.width, H=T.canvas.height, pi=Math.PI
GlobalFonts.registerFromPath(join(__dirname,'node_modules/@fontsource-variable/inter/files/inter-latin-wght-normal.woff2'), 'Inter')
function canvas(w=W,h=H) {const c=createCanvas(w,h).getContext('2d'); c.lineCap='round'; c.lineJoin='round'; c.imageSmoothingQuality='high';return c}
function save(c, f) {const p=join(root,f);fs.mkdirSync(require('node:path').dirname(p),{recursive:true});fs.writeFileSync(p,c.canvas.toBuffer('image/png'))}
function grad(g,colors) {colors.forEach((v,i)=>Array.isArray(v)?g.addColorStop(...v):g.addColorStop(i/(colors.length-1),v));return g}
function lin(c,x,y,X,Y,...colors){return grad(c.createLinearGradient(x,y,X,Y),colors)}
function rad(c,x,y,r,...colors){return grad(c.createRadialGradient(x,y,0,x,y,r),colors)}
function fill(c,path,col) {c.fillStyle=col;c.fill(typeof path==='string'?new Path2D(path):path)}
function stroke(c,p,color,width=1){c.lineWidth=width;c.strokeStyle=color;c.stroke(typeof p==='string'?new Path2D(p):p)}
function rect(c,x,y,w,h,col,r=0){if(!r){c.fillStyle=col;c.fillRect(x,y,w,h);return}const p=new Path2D();p.roundRect(x,y,w,h,r);fill(c,p,col)}
function arc(x,y,r,start=0,end=2*pi){let p=new Path2D();p.arc(x,y,r,start,end);return p}
function circle(c,x,y,r,col){fill(c,arc(x,y,r),col)}
function oval(c,x,y,rx,ry,col,angle=0){let p=new Path2D();p.ellipse(x,y,rx,ry,angle,0,2*pi);fill(c,p,col)}
function ring(c,x,y,r,col,w){stroke(c,arc(x,y,r),col,w)}
function line(c,x,y,X,Y,col,w=1){c.beginPath();c.moveTo(x,y);c.lineTo(X,Y);c.lineWidth=w;c.strokeStyle=col;c.stroke()}
function shadow(c,color,b=0,y=0,x=0){c.shadowColor=color;c.shadowBlur=b;c.shadowOffsetX=x;c.shadowOffsetY=y}
function flat(c){shadow(c,'#00000000')}
function font(c,s,w){c.font=w+' '+s+'px "'+T.type.font+'"'}
function txt(c,t,x,y,size,weight=500,color='#fff',align='center',limit=0){font(c,size,weight);c.textAlign=align;c.textBaseline='alphabetic';c.fillStyle=color;if(limit && c.measureText(t).width>limit) c.fillText(t,x,y,limit);else c.fillText(t,x,y)}
function block(c,fn){c.save();fn();c.restore()}
function shape(x,y,w,h,r,n=2.65){
 const p=new Path2D(), cx=x+w*.5,cy=y+h*.5, a=w*.5-r,b=h*.5-r
 for(let q=0;q<4;q++) for(let i=0;i<=36;i++){
  const t=(q+i/36)*pi*.5, sx=q===0||q===3?1:-1, sy=q<2?1:-1
  const X=cx+sx*(a+r*Math.pow(Math.abs(Math.cos(t)),2/n)),Y=cy+sy*(b+r*Math.pow(Math.abs(Math.sin(t)),2/n))
  if(!q&&!i)p.moveTo(X,Y);else p.lineTo(X,Y)
 }
 p.closePath(); return p
}
function blur(c,sigma){
 const w=c.canvas.width,h=c.canvas.height,z=Math.max(1,Math.round(sigma/5))
 const pad=22, sw=Math.ceil(w/z),sh=Math.ceil(h/z),lo=canvas(sw+pad*2,sh+pad*2),tmp=canvas(sw+pad*2,sh+pad*2)
 lo.drawImage(c.canvas,pad,pad,sw,sh)
 for(const i of [0,1]){
  lo.drawImage(c.canvas,0,(h-1)*i,w,1,pad,(sh+pad)*i,sw,pad)
  lo.drawImage(c.canvas,(w-1)*i,0,1,h,(sw+pad)*i,pad,pad,sh)
  for(const j of [0,1])lo.drawImage(c.canvas,(w-1)*i,(h-1)*j,1,1,(sw+pad)*i,(sh+pad)*j,pad,pad)
 }
 tmp.filter='blur('+(sigma/z)+'px)';tmp.drawImage(lo.canvas,0,0)
 const out=canvas(w,h);out.drawImage(tmp.canvas,pad,pad,sw,sh,0,0,w,h);return out
}
function field(c){
 const cache=new Map(),raw=c.getImageData(0,0,W,H).data
 function blurred(s){if(!cache.has(s)){let b=blur(c,s);cache.set(s,b.getImageData(0,0,W,H).data)}return cache.get(s)}
 return {raw,blurred,at:(x,y)=>{let i=4*(Math.round(y)*W+Math.round(x));return (.213*raw[i]+.715*raw[i+1]+.072*raw[i+2])/255}}
}
function clamp(x,min=0,max=1){return Math.min(max,Math.max(min,x))}
function glass(c,bg,x,y,w,h,r,kind,extra={}){
 const {sigma,depth,bend,milk,shade,n=2.65,dark=false,cast=1}= {...T.glass[kind],...extra}
 const layer=canvas(w,h), img=layer.createImageData(w,h),d=img.data
 const sm=bg.blurred(sigma), raw=bg.raw,half=w/2,ht=h/2,rr=r**n
 const mask=shape(x,y,w,h,r,n)
 block(c,()=>{shadow(c,'rgba(3,14,47,'+0.20*cast+')',Math.min(34,w*.1),Math.min(12,w*.032));fill(c,mask,'#0a1438d8')})
 // Normal kurva menentukan arah pembiasan dan sorot. Sampel warna pada posisi layar.
 for(let j=0;j<h;j++)for(let i=0;i<w;i++){
  let u=i+.5-half,v=j+.5-ht,ax=Math.abs(u)-half+r,ay=Math.abs(v)-ht+r
  let nx=0,ny=0,t
  if(ax<=0&&ay<=0)t=r
  else if(ax<=0){ny=Math.sign(v);t=r-ay}
  else if(ay<=0){nx=Math.sign(u);t=r-ax}
  else {const f=ax**n+ay**n
   if(f>rr*1.13)continue
   nx=ax**(n-1);ny=ay**(n-1);const l=Math.hypot(nx,ny)
   t=(r-f**(1/n))*Math.pow(f,1-1/n)/l
   nx=nx/l*Math.sign(u);ny=ny/l*Math.sign(v)
  }
  t=Math.max(0,t)
  const k=clamp(1-t/depth),shift=bend*k*k, fx=clamp(Math.round(x+i-nx*shift),0,W-1),fy=clamp(Math.round(y+j-ny*shift),0,H-1)
  const src=4*(fx+fy*W),a=4*(i+j*w),luma=(sm[src]*.213+sm[src+1]*.715+sm[src+2]*.072)/255
  const light=-.61*nx-.79*ny, spec=clamp(light)**3+.78*clamp(-light)**4
  const refl=(.09+.63*spec+.13*Math.abs(nx))*Math.exp(-((t-1)**2)/2.1)+(.13*spec+.025)*k*k
  const inner=.135*(1-spec)*Math.exp(-((t-3)**2)/11)
  const m=milk*(dark?.58:1),s=shade+(dark?.115:0)+clamp(luma-.57)*(kind==='pill'?.76:.34)
  for(let z=0;z<3;z++){
   let b=sm[src+z]+(raw[src+z]-sm[src+z])*.68*k
   b=b*(1-s-m)+m*(234+10*z)+s*(6+13*z)
   d[a+z]=b*(1-inner-refl)+255*refl
  }
  d[a+3]=255
 }
 layer.putImageData(img,0,0);block(c,()=>{c.clip(mask);c.drawImage(layer.canvas,x,y)})
}
module.exports={canvas,save,loadImage,Path2D,T,root,W,H,pi,lin,rad,fill,stroke,rect,arc,circle,oval,ring,line,shadow,flat,txt,font,block,shape,blur,field,glass,clamp}
