import {useEffect,useState} from 'react'
export type Named={id:string;nombre:string}
export type Tournament=Named & {fechaInicio?:string;fechaFin?:string;estadoTorneo:string;zonaHoraria?:string;municipio?:string}
export type Division=Named & {deporteId:string;categoriaId:string;rama:string;criteriosDesempate?:string[]}
export type Entry={id:string;equipoId:string;grupoId?:string}
export type Match={
 id:string;estadoPartido:string;grupoId?:string;jornada:number;fechaHoraInicio?:string;sedeId?:string;nombreSede?:string
 equipoLocalInscripcionId:string;equipoVisitanteInscripcionId:string
 marcadorLocal?:number;marcadorVisitante?:number;resultadoConfirmado:boolean
}
export type Standing={equipoId:string;inscripcionId:string;grupoId?:string;clasificado:boolean;posicion:number;partidosJugados:number;partidosGanados:number;partidosEmpatados:number;partidosPerdidos:number;diferenciaGoles?:number;diferenciaPuntos?:number;golesFavor?:number;golesContra?:number;puntosFavor?:number;puntosContra?:number;puntosClasificacion:number}
export type Leader={nombreJugador?:string;nombreEquipo?:string;dorsal?:number;equipoId:string;inscripcionId:string;posicionRanking:number;goles:number;totalPuntos:number;totalCanastas:number;tirosLibres:number;dobles:number;triples:number}
export const part=encodeURIComponent
export function useRows<T>(path:string,version:number){
 const key=path+'#'+version
 const [data,set]=useState<{key:string;rows:T[];error?:boolean}>()
 useEffect(()=>{
  if(!path)return
  const abort=new AbortController()
  const timeout=setTimeout(()=>abort.abort('timeout'),18000)
  fetch('/api/v1/public/'+path+'?limite=500',{signal:abort.signal,cache:'no-store'})
   .then(async r=>{if(!r.ok)throw Error();return r.json()})
   .then(j=>{
    if(!j.success||!Array.isArray(j.data))throw Error()
    if(!abort.signal.aborted)set({key,rows:j.data})
   }).catch(()=>{if(!abort.signal.aborted||abort.signal.reason==='timeout')set({key,rows:[],error:true})})
   .finally(()=>clearTimeout(timeout))
  return ()=>{clearTimeout(timeout);abort.abort()}
 },[key,path])
 return {rows:data?.key===key?data.rows:[],error:data?.key===key&&data.error,loading:!!path&&data?.key!==key}
}
export function label(id?:string){
 if(!id)return 'Por definir'
 const nice=id.replace(/^b-/,'').replace(/[-_]/g,' ').toLowerCase().replace(/^aguilas$/,'águilas').replace(/^condores$/,'cóndores')
 return nice.replace(/(^|\s)\S/g,s=>s.toUpperCase())+(id.startsWith('b-')?' BC':'')
}
export function date(iso?:string,zone='America/Mexico_City',style:'time'|'day'|'short'='day'){
 if(!iso)return 'Por definir'
 const dayOnly=iso.length===10
 const value=new Date(dayOnly?iso+'T12:00:00Z':iso)
 if(Number.isNaN(value.getTime()))return 'Por definir'
 const format:Intl.DateTimeFormatOptions=style==='time'?{hour:'2-digit',minute:'2-digit',hourCycle:'h23'}:
   {day:'numeric',month:style==='short'?'short':'long',weekday:style==='short'?undefined:'long'}
 try {return value.toLocaleString('es-MX',{...format,timeZone:dayOnly?'UTC':zone}).replaceAll('.','')}
 catch{return value.toLocaleString('es-MX',{...format,timeZone:'UTC'})}
}
