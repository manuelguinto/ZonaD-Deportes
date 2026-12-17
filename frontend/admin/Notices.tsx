import {useEffect,useRef,useState,type FormEvent} from 'react'
import {Monitor,Smartphone} from 'lucide-react'
import {NoticeEditor} from './NoticeEditor'
import {cleanNotice,editableMessage,isNoticeImage,maxLength,NoticeBody} from '../NoticeBody'
import {destinations,prefix,visible} from '../notices'

type Item={id:string;titulo:string;mensaje:string;fechaPublicacion:string}
type Props={
 name:string;sports:(string|undefined)[];published:boolean;tour:string;token:string
 api:(path:string,method?:string,body?:object,signal?:AbortSignal)=>Promise<Item|Item[]>
}
export function Notices({name,sports,published,tour,token,api}:Props){
 const [items,setItems]=useState<Item[]>([])
 const privateImages=useRef(new Map<string,string>())
 const [editing,setEditing]=useState('')
 const [destination,choose]=useState('')
 const [title,setTitle]=useState('')
 const [message,setMessage]=useState('')
 const [busy,setBusy]=useState(false)
 const [uploading,onUploading]=useState(false)
 const [error,setError]=useState('')
 const [notice,setNotice]=useState('')
 const [generation,resetEditor]=useState(0)
 const [mobile,setMobile]=useState(false)
 const [images,setImages]=useState(new Map<string,string>())
 const drafts=useRef(new Map<string,string>())
 const mounted=useRef(true)
 const path='torneos/'+encodeURIComponent(tour)+'/anuncios'
 const body=cleanNotice(message,tour)
 const tag=prefix(destination)
 const audience=destinations.find(d=>d.id===destination)?.nombre||'Todos los deportes'
 function release(kept?:HTMLElement){
  for(const [src,blob] of drafts.current){
   URL.revokeObjectURL(blob)
   if(!kept||!Array.from(kept.querySelectorAll('img')).some(img=>img.getAttribute('src')===src)){
    void api(path+'/imagenes/'+src.split('/').pop(),'DELETE').catch(()=>{})
   }
  }
  drafts.current.clear()
  for(const blob of privateImages.current.values())URL.revokeObjectURL(blob)
  privateImages.current.clear()
 }
 useEffect(()=>{
  const ctrl=new AbortController()
  mounted.current=true
  api(path,'GET',undefined,ctrl.signal).then(rows=>{
   if(!ctrl.signal.aborted&&Array.isArray(rows))setItems(rows)
  }).catch(()=>{if(!ctrl.signal.aborted)setError('No se pudieron consultar los avisos del torneo.')})
  return ()=>{mounted.current=false;ctrl.abort();release()}
 },[tour])
 useEffect(()=>{
  if(!editing||published)return
  const ctrl=new AbortController()
  const record=items.find(i=>i.id===editing)
  if(!record)return
  const {out}=cleanNotice(editableMessage(record.mensaje),tour)
  for(const img of out.querySelectorAll('img')){
   const src=img.getAttribute('src')!
   fetch(src.replace('/public/','/admin/'),{signal:ctrl.signal,headers:{Authorization:'Bearer '+token},redirect:'error'})
    .then(async res=>{
     if(!res.ok)throw Error()
     const blob=await res.blob()
     if(ctrl.signal.aborted||privateImages.current.has(src))return
     privateImages.current.set(src,URL.createObjectURL(blob))
     setImages(new Map([...privateImages.current,...drafts.current]))
    }).catch(()=>{if(!ctrl.signal.aborted)setError('No se pudo previsualizar una imagen guardada.')})
  }
  return ()=>ctrl.abort()
 },[editing,published,tour])
 async function upload(file:File){
  const response=await fetch('/api/v1/admin/'+path+'/imagenes',{method:'POST',body:file,redirect:'error',
   headers:{Authorization:'Bearer '+token,'Content-Type':file.type}})
  const result=await response.json()
  const src=result.data?.url
  if(!response.ok||typeof src!=='string'||!isNoticeImage(src,tour))throw Error(result.message||'No se pudo guardar la imagen.')
  drafts.current.set(src,URL.createObjectURL(file))
  if(!mounted.current){release();throw Error('Se cerró el editor.')}
  setImages(new Map([...privateImages.current,...drafts.current]))
  return {src,blob:drafts.current.get(src)!}
 }
 function start(item?:Item){
  const dest=destinations.find(d=>item?.titulo.startsWith(prefix(d.id)))?.id??''
  choose(dest)
  setEditing(item?.id??'')
  setTitle(item?.titulo.slice(prefix(dest).length)??'')
  setMessage(item?editableMessage(item.mensaje):'')
  setImages(new Map())
  setError('')
  resetEditor(n=>n+1)
 }
 function select(id:string){
  if((message||title)&&!window.confirm('¿Descartar el contenido del editor para cambiar de aviso?'))return
  release()
  setNotice('')
  start(items.find(i=>i.id===id))
 }
 async function publish(e:FormEvent<HTMLFormElement>){
  e.preventDefault()
  if(busy||uploading)return
  setError('');setNotice('')
  if(e.currentTarget.querySelector('.notice-image')){setError('Termina de editar la imagen antes de guardar.');return}
  if(body.message.length>maxLength){setError('Reduce el mensaje a 24 000 caracteres incluyendo el formato.');return}
  if(!title.trim()||body.empty||title.trim().length+tag.length>120||!visible(title.trim())){
   setError('Revisa el título y el mensaje. El destino se selecciona en la lista.');return
  }
  if(body.removed&&!window.confirm('El aviso contiene elementos no permitidos. ¿Guardar únicamente lo que ves en la vista previa?'))return
  setBusy(true)
  try{
   const saved=await api(path+(editing?'/'+encodeURIComponent(editing):''),editing?'PUT':'POST',
    {titulo:tag+title.trim(),mensaje:body.message}) as Item
   setItems(old=>editing?old.map(i=>i.id===editing?saved:i):[saved,...old])
   setNotice((editing?'Aviso actualizado en ':published?'Aviso publicado en ':'Aviso guardado en ')+name+' · '+audience)
   release(body.out)
   start()
  }catch(e){setError(e instanceof TypeError?'No se pudo confirmar la operación. Revisa el portal antes de reenviar.':(e as Error).message)}
  finally{setBusy(false)}
 }
 return <div className="guide-layout notice-layout">
  <form className="zd-card" onSubmit={publish}>
   <fieldset disabled={busy} className="grid gap-4">
    <h2>{editing?'Editar aviso':'Nuevo aviso'}</h2>
    {items.length>0&&<label>Aviso<select disabled={uploading} value={editing} onChange={e=>select(e.target.value)}>
     <option value="">Crear un aviso nuevo</option>
     {items.map(i=><option key={i.id} value={i.id}>{i.titulo} · {i.fechaPublicacion.slice(0,10)}</option>)}
    </select></label>}
    <label>Destinatarios<select value={destination} onChange={e=>{choose(e.target.value);setNotice('')}}>
     <option value="">Todos los deportes</option>
     {destinations.filter(d=>sports.includes(d.id)||destination===d.id).map(d=><option key={d.id} value={d.id}>{d.nombre}</option>)}
    </select></label>
    <label>Título<input required value={title} onChange={e=>setTitle(e.target.value)} maxLength={120-tag.length} placeholder="Ej. Cambio de sede"/></label>
    <NoticeEditor key={generation} value={message} change={setMessage} busy={busy}
     {...{tour,upload,images,onUploading,maxLength}} onTitle={setTitle}/>
    <p>Evita incluir datos personales. {published?'El aviso aparecerá en el resumen público.':'Será visible cuando se publique el torneo.'}</p>
    {error&&<p role="alert">{error}</p>}
    {notice&&<p role="status" className="guide-success">{notice}</p>}
    <button disabled={uploading} className="zd-primary">{busy?'Guardando…':editing?'Guardar cambios':published?'Publicar aviso':'Guardar aviso'}</button>
   </fieldset>
  </form>
  <section className="zd-card grid gap-3 notice-preview">
   <small>VISTA PREVIA</small>
   <div className="flex gap-2 flex-wrap">
    <button type="button" aria-pressed={!mobile} onClick={()=>setMobile(false)}><Monitor size={16}/> Escritorio</button>
    <button type="button" aria-pressed={mobile} onClick={()=>setMobile(true)}><Smartphone size={16}/> Móvil</button>
   </div>
   <p>{name} · {audience}</p>
   <div className={mobile?'notice-frame narrow':'notice-frame'}>
    <h3>{tag}{title||'Título del aviso'}</h3>
    <NoticeBody tour={tour} images={images} message={body.empty?'Aquí aparecerá tu mensaje.':body.message}/>
   </div>
  </section>
 </div>
}
