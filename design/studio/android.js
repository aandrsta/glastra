const {art}=require('./ikon')
const {T,canvas}=require('./material')
const fs=require('node:fs'), path=require('node:path')
const target=path.resolve(__dirname,'../../app/src/main/assets/icons')
fs.mkdirSync(target,{recursive:true})
for(const name of [...T.home,...T.shortcuts,...T.utilities,'Telusuri','SIM','Web','Video','Telegram','Buku','Kesehatan','Dompet']){
 if(name==='Alat') continue
 for(const mode of ['light','dark','clear']){
  const c=canvas(216,216)
  c.drawImage(art(name,mode),0,0,216,216)
  fs.writeFileSync(path.join(target,mode+'-'+name+'.webp'), c.canvas.toBuffer('image/webp',96))
 }
}
