// Offline approximation of the Pen primitives used by this handoff. No application code.
const fs = require('node:fs'), path = require('node:path')
const { chromium } = require('playwright-core')
const root = path.resolve(__dirname, '../..')
const doc = JSON.parse(fs.readFileSync(path.join(root,'FinTrack.pen')))
const frames = new Map(doc.children.find(n=>n.id==='OUQwc').children.map(n=>[n.id,n]))
const jobs = fs.readFileSync(path.join(root,'evidence/pairs.csv'),'utf8').trim().split('\n').slice(1)
const color = value => value?.startsWith('$') ? doc.variables[value.slice(1)].value : value
const px = value => typeof value === 'number' ? value+'px' : 'auto'
const escape = text => text.replaceAll('&','&amp;').replaceAll('<','&lt;').replaceAll('>','&gt;')
const fonts = path.resolve(root,'../../../core/designsystem/src/commonMain/composeResources/font')
const font = (family,weight,file) => '@font-face{font-family:'+family+';font-weight:'+weight+';src:url(data:font/'+(file.endsWith('woff2')?'woff2':'ttf')+';base64,'+fs.readFileSync(file).toString('base64')+')}'
let css = '*{margin:0;box-sizing:border-box}div{display:flex;position:relative;flex:none;align-items:flex-start;min-width:0;min-height:0}span{display:block;min-width:0;flex:none;white-space:pre-wrap;overflow-wrap:anywhere}svg{display:block;flex:none}'
for(const [w,n] of [[400,'regular'],[500,'medium'],[600,'semibold'],[700,'bold'],[800,'extrabold']])
  css+=font('Vazirmatn',w,path.join(fonts,'vazirmatn_'+n+'.ttf'))
css+=font('Inter','100 900',require.resolve('@fontsource-variable/inter/files/inter-latin-wght-normal.woff2'))
const icons = path.join(path.dirname(require.resolve('lucide-static/package.json')),'icons')
let effects
function render(n, parent='root'){
  if(n.type==='ref') return render(frames.get(n.ref),parent)
  const {width:w,height:h,type:t,layout,fill}=n
  const vertical=parent==='vertical'
  let s='width:'+px(w)+';height:'+px(h)+';'
  if((vertical?h:w)==='fill_container') s+='flex:1 1 0;'
  if((vertical?w:h)==='fill_container') s+='align-self:stretch;'
  if(parent==='none'||n.layoutPosition==='absolute') s+='position:absolute;left:'+px(n.x||0)+';top:'+px(n.y||0)+';'
  const f=typeof fill==='string'?color(fill):'transparent'
  if(/^#[0-9a-f]{8}$/i.test(f)) effects.add('alpha')
  if(t==='text')return '<span dir="auto" style="'+s+'color:'+f+';font:'+n.fontWeight+' '+px(n.fontSize)+'/'+n.lineHeight+' '+n.fontFamily+';text-align:'+(n.textAlign||'left')+'">'+escape(n.content||'')+'</span>'
  if(t==='icon'){
    if(!/^[a-z0-9-]+$/.test(n.icon))throw Error(n.icon)
    return fs.readFileSync(path.join(icons,n.icon+'.svg'),'utf8').replace('<svg','<svg style="'+s+'color:'+f+'"')
  }
  if(t==='path'){
    let defs='', paint=f
    if(fill?.type==='gradient'){
      effects.add('gradient')
      defs='<defs><linearGradient id="g'+n.id+'" x2="0%" y2="100%">'+fill.colors.map(c=>'<stop offset="'+c.position+'" stop-color="'+color(c.color)+'"/>').join('')+'</linearGradient></defs>'
      paint='url(#g'+n.id+')'
    }
    return '<svg style="'+s+'overflow:visible" viewBox="'+n.viewBox.join(' ')+'">'+defs+'<path d="'+n.geometry+'" fill="'+paint+'" stroke="'+(color(n.stroke)||'none')+'" stroke-width="'+n.strokeWidth+'" stroke-linejoin="round"/></svg>'
  }
  if(n.innerRadius){
    const r=(1+n.innerRadius)*w/4, len=2*Math.PI*r
    return '<svg style="'+s+'transform:rotate('+(-n.startAngle)+'deg) scaleY('+(-Math.sign(n.sweepAngle))+')"><circle cx="'+w/2+'" cy="'+h/2+'" r="'+r+'" fill="none" stroke="'+f+'" stroke-width="'+(w/2*(1-n.innerRadius))+'" stroke-dasharray="'+len*Math.abs(n.sweepAngle)/360+' '+len+'"/></svg>'
  }
  if(!['frame','ellipse'].includes(t))throw Error(t)
  const radius = Array.isArray(n.cornerRadius) ? n.cornerRadius.map(px).join(' ') : px(n.cornerRadius || 0)
  s+='background:'+f+';border-radius:'+(t==='ellipse'?'50%':radius)+';'
  if(n.stroke)s+='box-shadow:inset 0 0 0 '+px(n.strokeWidth)+' '+color(n.stroke)+';'
  if(n.clip)s+='overflow:hidden;'
  if(n.padding)s+='padding:'+[].concat(n.padding).map(px).join(' ')+';'
  s+='gap:'+px(n.gap||0)+';flex-direction:'+(layout==='vertical'?'column':'row')+';align-items:'+(n.alignItems||'start')+';justify-content:'+(n.justifyContent||'start').replace('_','-')+';'
  return '<div style="'+s+'">'+(n.children||[]).map(child=>render(child,layout||'horizontal')).join('')+'</div>'
}
async function main(){
  const output=process.argv[2]
  fs.mkdirSync(output,{recursive:true})
  const browser=await chromium.launch({args:['--disable-gpu','--num-raster-threads=1','--force-color-profile=srgb'],executablePath:process.env.CHROME_BIN || '/Applications/Google Chrome.app/Contents/MacOS/Google Chrome'})
  try{
    const page=await browser.newPage({viewport:{width:390,height:844},deviceScaleFactor:1})
    await page.setContent('<style>'+css+'</style><main></main>')
    const flags={}
    for(const job of jobs){
      const [key,mode,id]=job.split(',')
      effects=new Set()
      const content=render(frames.get(id))
      const height=await page.evaluate(async html=>{
        const el=document.querySelector('main')
        el.innerHTML=html
        el.offsetHeight
        await document.fonts.ready
        return Math.ceil(el.firstChild.getBoundingClientRect().height)
      },content)
      await page.screenshot({path:path.join(output,id+'.png'),clip:{x:0,y:0,width:390,height},fullPage:true})
      flags[id]=Array.from(effects)
    }
    fs.writeFileSync(path.join(output,'effects.json'),JSON.stringify(flags))
    console.log(Object.keys(flags).length+' references')
  }finally{await browser.close()}
}
main().catch(e=>{console.error(e);process.exitCode=1})
