import {useLayoutEffect,useRef,useState} from 'react'
import {
  Bold,Italic,Underline,Strikethrough,List,ListOrdered,Quote,Code2,Undo2,Redo2,
  AlignLeft,AlignCenter,AlignRight,AlignJustify,Link2,Unlink,Minus,RemoveFormatting,
  ImagePlus,Highlighter,Baseline,PaintBucket
} from 'lucide-react'
import {cleanNotice,editorHtml,previewImages} from '../NoticeBody'
import {noticeTemplates} from './noticeTemplates'
import './noticeEditor.css'

const tools=[
  ['Deshacer','undo',Undo2],['Rehacer','redo',Redo2],
  ['Negrita','bold',Bold],['Cursiva','italic',Italic],['Subrayado','underline',Underline],
  ['Tachado','strikeThrough',Strikethrough],['Alinear a la izquierda','justifyLeft',AlignLeft],
  ['Centrar','justifyCenter',AlignCenter],['Alinear a la derecha','justifyRight',AlignRight],
  ['Justificar','justifyFull',AlignJustify],['Viñetas','insertUnorderedList',List],
  ['Lista numerada','insertOrderedList',ListOrdered],['Cita','formatBlock',Quote,'blockquote'],
  ['Separador','insertHorizontalRule',Minus],['Enlace','createLink',Link2],
  ['Quitar enlace','unlink',Unlink],['Resaltar','hiliteColor',Highlighter,'#fff1a8'],
  ['Limpiar formato','removeFormat',RemoveFormatting]
] as const

type Props={
  tour:string
  value:string
  change:(s:string)=>void
  busy:boolean
  upload:(file:File)=>Promise<{src:string;blob:string}>
  images:ReadonlyMap<string,string>
  onUploading:(active:boolean)=>void
  onTitle:(title:string)=>void
  maxLength:number
}

export function NoticeEditor({tour,value,change:notify,busy,upload,onUploading,onTitle,maxLength,images:previews}:Props){
  const ref=useRef<HTMLDivElement>(null)
  const saved=useRef<Range|null>(null)
  const [code,setCode]=useState(false)
  const [error,setError]=useState('')
  const [loading,setLoading]=useState(false)
  const [image,setImage]=useState<number|null>(null)
  const [alt,setAlt]=useState('')
  const [file,setFile]=useState<File|null>(null)
  const clean=cleanNotice(value,tour)
  const images=Array.from(clean.out.querySelectorAll('img'))
  const locked=busy||loading

  // También conserva cambios que el historial nativo no registra, como reemplazar imágenes.
  const history=useRef({items:[value],index:0})
  function change(html:string){
    const h=history.current
    if(h.items[h.index]===html)return
    h.items=h.items.slice(0,h.index+1).slice(-49)
    h.index=h.items.push(html)-1
    notify(html)
  }
  function step(offset:number){
    const h=history.current
    const next=h.index+offset
    if(next<0||next>=h.items.length)return
    h.index=next
    notify(h.items[next])
    mount(h.items[next])
  }
  function mount(html:string){
    saved.current=null
    const out=cleanNotice(html,tour).out
    previewImages(out,previews)
    ref.current?.replaceChildren(...Array.from(out.childNodes))
  }
  // El padre remonta el editor al elegir otro aviso. Reescribir al teclear perdería el cursor.
  useLayoutEffect(()=>{if(!code)mount(value)},[code])
  useLayoutEffect(()=>{
    if(ref.current)previewImages(ref.current,previews)
  },[previews,code,value])
  function remember(){
    const selection=window.getSelection()
    if(selection?.rangeCount&&ref.current?.contains(selection.getRangeAt(0).commonAncestorContainer)){
      saved.current=selection.getRangeAt(0).cloneRange()
    }
  }
  function restore(){
    const box=ref.current!
    const range=saved.current
    box.focus()
    if(range&&box.contains(range.commonAncestorContainer)){
      const selection=window.getSelection()
      selection?.removeAllRanges()
      selection?.addRange(range)
    }
  }
  function sync(){
    remember()
    change(editorHtml(ref.current!))
  }
  function command(action:string,arg?:string){
    if(action==='undo'||action==='redo'){step(action==='undo'?-1:1);return}
    restore()
    setError('')
    const collapsed=window.getSelection()?.isCollapsed
    if(action==='createLink'){
      const raw=window.prompt('Dirección del enlace (https:// o http://)')
      if(!raw)return
      try{
        const url=new URL(raw)
        if(!['https:','http:'].includes(url.protocol))throw new Error()
        arg=url.href
      }catch{setError('Escribe una dirección HTTP o HTTPS válida.');return}
      if(collapsed){
        const a=document.createElement('a')
        a.href=arg
        a.textContent=arg
        action='insertHTML'
        arg=a.outerHTML
      }
    }
    if(action==='fontSize'){
      if(collapsed){setError('Selecciona el texto para cambiar su tamaño.');return}
      // execCommand admite tamaños 1–7. Sustituir el marcador por píxeles permitidos.
      document.execCommand('styleWithCSS',false,'false')
      document.execCommand('fontSize',false,'7')
      for(const font of ref.current!.querySelectorAll('font[size="7"]')){
        const span=document.createElement('span')
        span.style.fontSize=arg+'px'
        if(font.hasAttribute('color'))span.style.color=font.getAttribute('color')!
        span.append(...Array.from(font.childNodes))
        font.replaceWith(span)
      }
    }else{
      const css=action==='foreColor'||action==='hiliteColor'||action.startsWith('justify')
      if(css)document.execCommand('styleWithCSS',false,'true')
      try{document.execCommand(action,false,arg)}
      finally{if(css)document.execCommand('styleWithCSS',false,'false')}
    }
    sync()
  }
  function template(index:number){
    const item=noticeTemplates[index]
    if(!item)return
    if(value.trim()&&!window.confirm('¿Reemplazar el título y el mensaje con esta plantilla?'))return
    onTitle(item.title)
    change(item.html)
    mount(item.html)
    setError('')
  }
  function editImage(index:number|null){
    setImage(index)
    setAlt(index!==null?images[index]?.alt??'':'')
    setFile(null)
    setError('')
  }
  async function applyImage(remove=false){
    if(image===null||locked)return
    const old=ref.current!.querySelectorAll('img')[image]
    if(!remove){
      if(!alt.trim()){setError('Añade un texto alternativo.');return}
      if(!file&&!old){setError('Selecciona una imagen.');return}
      if(file&&(!['image/jpeg','image/png'].includes(file.type)||!file.size||file.size>5*1024*1024)){
        setError('Selecciona un archivo PNG o JPEG de hasta 5 MiB.');return
      }
    }
    try{
      const img=document.createElement('template').content.ownerDocument.createElement('img')
      let blob:string|undefined
      if(!remove){
        img.alt=alt.trim()
        if(file){
          setLoading(true)
          onUploading(true)
          const uploaded=await upload(file)
          const src=uploaded.src
          blob=uploaded.blob
          if(!ref.current)return
          img.setAttribute('src',src)
        }else img.setAttribute('src',old.dataset.noticeSrc??old.getAttribute('src')!)
        if(!cleanNotice(img.outerHTML,tour).out.querySelector('img[src]'))throw new Error('Imagen no autorizada.')
      }
      if(old){
        if(remove)old.remove()
        else{
          old.alt=img.alt
          if(file){
            old.dataset.noticeSrc=img.getAttribute('src')!
            old.src=blob!
          }
        }
      }else{
        if(blob){
          img.dataset.noticeSrc=img.getAttribute('src')!
          img.src=blob
        }
        const range=saved.current
        if(range&&ref.current!.contains(range.commonAncestorContainer)){
          range.collapse(false)
          range.insertNode(img)
          range.setStartAfter(img)
          range.collapse(true)
        }else ref.current!.append(img)
      }
      previewImages(ref.current!,previews)
      change(editorHtml(ref.current!))
      editImage(null)
    }catch(e){setError(e instanceof Error?e.message:'No se pudo cargar la imagen.')}
    finally{setLoading(false);onUploading(false)}
  }
  const visual=!code&&image===null
  return <div className="notice-compose">
    <div className="notice-heading">
      <strong>Mensaje</strong>
      <select aria-label="Plantillas" value="" disabled={locked||image!==null}
        onChange={e=>template(Number(e.target.value))}>
        <option value="" disabled>Plantillas</option>
        {noticeTemplates.map((t,i)=><option key={t.name} value={i}>{t.name}</option>)}
      </select>
    </div>
    <div className="notice-tools" role="group" aria-label="Formato del mensaje">
      {visual&&<>
        <select aria-label="Encabezado" value="" onChange={e=>command('formatBlock',e.target.value)}>
          <option disabled value="">Estilo</option><option value="p">Párrafo</option>
          {[1,2,3,4,5,6].map(n=><option key={n} value={'h'+n}>Título {n}</option>)}
        </select>
        <select aria-label="Tamaño de texto" value="" onChange={e=>command('fontSize',e.target.value)}>
          <option disabled value="">Tamaño</option>
          {[12,14,16,18,20,24,28,32,36,40].map(n=><option key={n} value={n}>{n} px</option>)}
        </select>
        {tools.map(([title,action,Icon,arg])=>
          <button key={title} type="button" title={title} aria-label={title}
            onMouseDown={e=>e.preventDefault()} onClick={()=>command(action,arg)}><Icon size={17}/></button>)}
        {([['Color de texto','foreColor',Baseline,'#113856'],['Color de fondo','hiliteColor',PaintBucket,'#fff1a8']] as const)
          .map(([name,action,Icon,color])=><label key={name} title={name} className="notice-color">
            <Icon size={17}/><input type="color" aria-label={name} defaultValue={color}
              onChange={e=>command(action,e.target.value)}/>
          </label>)}
        <button type="button" title="Insertar imagen" aria-label="Insertar imagen" onClick={()=>editImage(-1)}>
          <ImagePlus size={18}/>
        </button>
      </>}
      <button type="button" className="ml-auto flex items-center gap-1" disabled={image!==null}
        onClick={()=>{if(code)change(clean.html);setCode(!code);setError('')}}>
        <Code2 size={16}/>{code?'Editor visual':'HTML'}
      </button>
    </div>
    {code?<textarea className="w-full font-mono" aria-label="Código HTML" rows={10} value={value}
      onChange={e=>change(e.target.value)} placeholder="<h3>Cambio de sede</h3><p>Jugamos a las <strong>10:00</strong>.</p>"/>:
      <div className="notice-body notice-editor" role="textbox" aria-label="Mensaje" aria-multiline="true"
        data-placeholder="Escribe los detalles del aviso" ref={ref} contentEditable={!locked&&image===null}
        onKeyDown={e=>{
          if(!(e.ctrlKey||e.metaKey)||!['z','y'].includes(e.key.toLowerCase()))return
          e.preventDefault()
          step(e.shiftKey||e.key.toLowerCase()==='y'?1:-1)
        }}
        onInput={sync} onBlur={remember} onMouseUp={remember} onKeyUp={remember}
        onDrop={e=>e.preventDefault()} onPaste={e=>{e.preventDefault();remember();command('insertText',e.clipboardData.getData('text/plain'))}}/>}
    {visual&&images.map((img,i)=><button key={i} type="button" onClick={()=>editImage(i)}>
      Editar imagen {i+1} · {img.alt}
    </button>)}
    {image!==null&&<fieldset className="notice-image" disabled={locked} onKeyDown={e=>{if(e.key==='Enter'&&e.target instanceof HTMLInputElement)e.preventDefault()}}>
      <label>{image<0?'Añadir imagen':'Reemplazar imagen (opcional)'} · PNG o JPEG, hasta 5 MiB
        <input type="file" accept="image/png,image/jpeg" onChange={e=>setFile(e.target.files?.[0]??null)}/>
      </label>
      <label>Texto alternativo<input value={alt} maxLength={180} onChange={e=>setAlt(e.target.value)}/></label>
      <button type="button" onClick={()=>applyImage()}>{loading?'Cargando…':image<0?'Insertar imagen':'Aplicar cambios'}</button>
      {image>=0&&<button type="button" onClick={()=>applyImage(true)}>Quitar imagen</button>}
      <button type="button" onClick={()=>editImage(null)}>Cancelar</button>
    </fieldset>}
    {code&&<p>Usa párrafos o &lt;br&gt; para los saltos de línea. Comprueba la vista previa antes de publicar.</p>}
    {clean.removed&&<p role="status">Al pasar al editor visual o guardar se omitirá el contenido no permitido.</p>}
    {error&&<p role="alert">{error}</p>}
    <small>{value?clean.message.length:0} / {maxLength} caracteres con formato</small>
  </div>
}
