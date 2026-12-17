// El navegador valida la sintaxis final. Cada propiedad tiene un vocabulario limitado.
const keywords:Record<string,RegExp>={
 'font-weight':/^(normal|bold|[1-9]00)$/,
 'font-style':/^(normal|italic)$/,
 'text-align':/^(left|center|right|justify|start|end)$/,
 'text-transform':/^(uppercase|lowercase|capitalize|none)$/,
 'text-decoration':/^(underline|line-through|none)$/,
 'vertical-align':/^(top|middle|bottom|baseline)$/,
 'display':/^(inline|inline-block|block|flex|inline-flex)$/,
 'justify-content':/^(center|space-between|space-around|space-evenly|flex-start|flex-end)$/,
 'align-items':/^(center|flex-start|flex-end|stretch)$/,
 'flex-direction':/^(column|row)$/,
 'flex-wrap':/^wrap$/,
 'border-collapse':/^(collapse|separate)$/,
 'border-style':/^(solid|dashed|dotted|double|none)$/,
 'font-family':/^(arial|verdana|georgia|system-ui|sans-serif|serif|monospace)(,\s*(sans-serif|serif|monospace))?$/i
}
function color(v:string){
 return !/^(inherit|initial|unset|revert)$/i.test(v)&&/^(#[a-f\d]{3,8}|[a-z]+|rgba?\([\d.,% ]+\)|hsla?\([\d.,% ]+\))$/i.test(v)&&CSS.supports('color',v)
}
function lengths(v:string,max:number,min=0,count=4){
 const parts=v.split(/\s+/)
 return parts.length<=count&&parts.every(part=>{
  const m=/^(\d{1,4}(?:\.\d+)?)(px|rem)?$/.exec(part)
  if(!m)return false
  const px=Number(m[1])*(m[2]==='rem'?16:1)
  return px>=min&&px<=max
 })
}
function permitted(k:string,v:string){
 if(!/^[a-z0-9#%.,() -]+$/i.test(v)||!/^[a-z-]+$/.test(k)||v.length>240||!CSS.supports(k,v))return false
 if(Object.hasOwn(keywords,k))return keywords[k].test(v)
 if(['color','background-color','border-color'].includes(k))return color(v)
 if(k==='background'||k==='background-image'){
  if(k==='background'&&color(v))return true
  const gradient=/^linear-gradient\((.+)\)$/.exec(v)
  if(!gradient)return false
  const stops=gradient[1].split(/,(?![^()]*\))/).map(x=>x.trim())
  if(/^(\d{1,3}deg|to (right|bottom|left|top)( (right|left))?)$/.test(stops[0]))stops.shift()
  return stops.length>=2&&stops.length<=5&&stops.every(stop=>color(stop.replace(/\s+\d{1,3}%$/,'')))
 }
 if(k==='font-size')return lengths(v,40,10,1)
 if(k==='line-height')return /^\d(\.\d{1,2})?$/.test(v)&&Number(v)>=1&&Number(v)<=2
 if(k==='letter-spacing')return lengths(v,4,0,1)
 if(k==='border-radius')return lengths(v,999)
 if(k==='border-width')return lengths(v,8)
 if(/^(margin|padding)(-(top|bottom|left|right))?$|^gap$/.test(k))return lengths(v,32)
 if(/^border(-(top|bottom|left|right))?$/.test(k)){
  const m=/^(\dpx) (solid|dashed|dotted|double) (.+)$/.exec(v)
  return v==='0'||v==='none'||!!m&&color(m[3])
 }
 if(k==='width'||k==='max-width')return /^(100|[1-9]\d?)%$/.test(v)||lengths(v,1200,1,1)&&v.endsWith('px')
 if(k==='box-shadow'){
  if(v==='none')return true
  const parts=v.split(/\s+(?![^()]*\))/)
  if(color(parts[0]))parts.shift()
  else if(color(parts[parts.length-1]))parts.pop()
  return parts.length>=2&&parts.length<=4&&parts.every((n,i)=>
   /^(0|-?\d{1,2}px)$/.test(n)&&parseInt(n)>=(i<2?-24:0)&&parseInt(n)<=[24,24,48,12][i])
 }
 return false
}

export function filterStyle(raw:string){
 const safe:string[]=[]
 let removed=false
 for(const part of raw.split(';')){
  if(!part.trim())continue
  const colon=part.indexOf(':')
  const key=part.slice(0,colon).trim().toLowerCase(),value=part.slice(colon+1).trim().replace(/\s+/g,' ')
  if(colon>0&&permitted(key,value))safe.push(key+':'+value)
  else removed=true
 }
 return {style:safe.join(';'),removed}
}
