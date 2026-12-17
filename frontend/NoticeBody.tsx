import DOMPurify from 'dompurify'
import {useLayoutEffect,useRef} from 'react'
import {filterStyle} from './noticeStyles'
import './noticeBody.css'

const tags='p div span section br strong b em i u s strike ul ol li h1 h2 h3 h4 h5 h6 blockquote mark a hr img table thead tbody tr th td font'.split(' ')
const prefix='<div data-zd="aviso">'
export const maxLength=24000
const imagePath=/^\/api\/v1\/public\/torneos\/([A-Za-z0-9_-]{1,1500})\/anuncios\/imagenes\/[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}$/
export function isNoticeImage(src:string,tour?:string){
 const match=imagePath.exec(src)
 return !!match&&(!tour||match[1]===tour)
}
function rich(message:string){return message.startsWith(prefix)&&message.endsWith('</div>')}
export function editableMessage(message:string){
 if(rich(message))return message.slice(prefix.length,-6)
 const text=document.createElement('div')
 text.textContent=message
 return text.innerHTML.replace(/\r\n?|\n/g,'<br>')
}

// Primer filtro en un documento inerte. Nunca se monta el HTML recibido.
export function cleanNotice(source:string,tour?:string){
 const fragment=DOMPurify.sanitize(source,{
  RETURN_DOM_FRAGMENT:true,ALLOWED_TAGS:['body',...tags],
  ALLOWED_ATTR:['style','href','src','alt','colspan','rowspan','align','color','size'],
  ALLOW_DATA_ATTR:false,ALLOW_ARIA_ATTR:false,SANITIZE_NAMED_PROPS:true,
  FORBID_CONTENTS:['script','style','iframe','object','embed','svg','math','template','form','noscript']
 })
 const doc=document.createElement('template').content.ownerDocument
 const out=doc.createElement('div')
 let removed=DOMPurify.removed.length>0
 function copy(node:Node,parent:HTMLElement,depth:number){
  if(node.nodeType===Node.TEXT_NODE){parent.append(node.textContent??'');return}
  if(node.nodeType!==Node.ELEMENT_NODE)return
  const el=node as Element,tag=el.localName
  if(el.namespaceURI!=='http://www.w3.org/1999/xhtml'||!tags.includes(tag)||depth>32){removed=true;return}
  if(tag==='img'&&(!isNoticeImage(el.getAttribute('src')??'',tour)||!el.getAttribute('alt')?.trim())){
   removed=true;return
  }
  const to=doc.createElement(tag==='font'?'span':tag)
  const styles:string[]=[]
  for(const {name,value} of el.attributes){
   if(name==='style')styles.push(value)
   else if(name==='align')styles.push('text-align:'+value)
   else if(tag==='font'&&name==='color')styles.push('color:'+value)
   else if(tag==='font'&&name==='size')styles.push('font-size:'+([0,10,13,16,18,24,32,40][Number(value)])+'px')
   else if(tag==='img'&&(name==='src'||name==='alt'))to.setAttribute(name,value)
   else if((tag==='td'||tag==='th')&&['colspan','rowspan'].includes(name)&&/^([1-9]|1[0-2])$/.test(value))to.setAttribute(name,value)
   else if(tag==='a'&&name==='href'){
    try{
     const url=new URL(value)
     if(['https:','http:'].includes(url.protocol)&&!url.username&&!url.password)to.setAttribute('href',url.href)
     else removed=true
    }catch{removed=true}
   }else removed=true
  }
  const safe=filterStyle(styles.join(';'))
  if(safe.style)to.setAttribute('style',safe.style)
  removed ||= safe.removed
  parent.append(to)
  el.childNodes.forEach(child=>copy(child,to,depth+1))
 }
 fragment?.childNodes.forEach(n=>copy(n,out,0))
 const html=out.innerHTML
 return {out,html,removed,empty:!out.textContent?.trim()&&!out.querySelector('img'),message:prefix+html+'</div>'}
}

// Las URL temporales solo existen en la vista del administrador.
export function previewImages(out:HTMLElement,images:ReadonlyMap<string,string>){
 for(const img of out.querySelectorAll('img')){
  const src=img.dataset.noticeSrc||img.getAttribute('src')||''
  const blob=images.get(src)
  if(blob&&img.getAttribute('src')!==blob){img.dataset.noticeSrc=src;img.src=blob}
 }
}
export function editorHtml(editor:HTMLElement){
 const clone=document.createElement('template').content.ownerDocument.importNode(editor,true)
 for(const img of clone.querySelectorAll<HTMLImageElement>('img[data-notice-src]')){
  img.setAttribute('src',img.dataset.noticeSrc!)
  delete img.dataset.noticeSrc
 }
 return clone.innerHTML
}

export function NoticeBody({message,tour,images}:{message:string;tour?:string;images?:ReadonlyMap<string,string>}){
 const ref=useRef<HTMLDivElement>(null)
 useLayoutEffect(()=>{
  const box=ref.current!
  if(rich(message)){
   const {out}=cleanNotice(editableMessage(message),tour)
   if(images)previewImages(out,images)
   box.replaceChildren(...Array.from(out.childNodes))
  }else box.textContent=message
 },[message,tour,images])
 return <div className={'notice-body'+(rich(message)?'':' notice-plain')} ref={ref}/>
}
