import {NoticeBody} from '../NoticeBody'
import {visible} from '../notices'
import {useEffect,useState} from 'react'
import {Megaphone} from 'lucide-react'
import {part} from './api'

type Notice={id:string;titulo:string;mensaje:string;fechaPublicacion:string}

export default function News({tournament,zone,version,sport}:{sport?:string;tournament:string;zone?:string;version:number}){
 const [items,setItems]=useState<Notice[]>([])
 const [error,setError]=useState(false)
 const [limit,setLimit]=useState(3)
 useEffect(()=>{
  const controller=new AbortController()
  let timer:number
  async function load(){
   try {
    if(document.hidden)return
    const response=await fetch('/api/v1/public/torneos/'+part(tournament)+'/anuncios',{
     signal:controller.signal,cache:'no-store'
    })
    const result=await response.json()
    if(!response.ok||!Array.isArray(result.data))throw Error()
    if(!controller.signal.aborted){setItems(result.data);setError(false)}
   } catch {
    if(!controller.signal.aborted)setError(true)
   } finally {
    if(!controller.signal.aborted)timer=window.setTimeout(load,30000)
   }
  }
  void load()
  return ()=>{controller.abort();clearTimeout(timer)}
 },[tournament,version])
 const filtered=items.filter(item=>visible(item.titulo,sport))
 const options:Intl.DateTimeFormatOptions={dateStyle:'medium',timeStyle:'short'}
 let format:Intl.DateTimeFormat
 try {format=new Intl.DateTimeFormat('es-MX',{...options,timeZone:zone||'America/Mexico_City'})}
 catch {format=new Intl.DateTimeFormat('es-MX',options)}
 return <section className="panel news" aria-label="Avisos del torneo">
  <div className="heading"><h2><Megaphone/>Avisos del torneo</h2></div>
  {error&&<p role="status">No se pudieron actualizar los anuncios.</p>}
  {!error&&!filtered.length&&<p>Aún no hay anuncios publicados.</p>}
  {filtered.slice(0,limit).map(item=><article key={item.id}>
   <time dateTime={item.fechaPublicacion}>{format.format(new Date(item.fechaPublicacion))}</time>
   <h3>{item.titulo}</h3><NoticeBody message={item.mensaje} tour={tournament}/>
  </article>)}
  {filtered.length>limit&&<button className="link" onClick={()=>setLimit(n=>n+5)}>Ver más anuncios</button>}
 </section>
}
