import type {Standing} from './api'

export function rankStandings(rows:Standing[],group:string,basket:boolean,criteria?:string[]){
 const selected=rows.filter(row=>!group||row.grupoId===group)
 // La posición de la API se reinicia en cada grupo.
 const combined=new Set(selected.map(row=>row.grupoId)).size>1
 const difference=basket?'diferenciaPuntos':'diferenciaGoles'
 const favor=basket?'puntosFavor':'golesFavor'
 const aliases:Record<string,string>={
  DG:difference,DP:difference,DIFERENCIA_GOLES:difference,DIFERENCIA_PUNTOS:difference,
  GF:favor,PF:favor,GOLES_FAVOR:favor,PUNTOS_FAVOR:favor,
  PG:'partidosGanados',VICTORIAS:'partidosGanados',PARTIDOS_GANADOS:'partidosGanados',
  DIFERENCIA_CANASTAS:'diferenciaCanastas',CANASTAS_FAVOR:'canastasFavor'
 }
 const fields=(criteria??[difference,favor]).map(key=>aliases[key]??key)
 return selected.sort((a,b)=>{
  const points=b.puntosClasificacion-a.puntosClasificacion
  if(points)return points
  if(!combined)return a.posicion-b.posicion
  for(const field of fields){
   const key=field as keyof Standing
   const delta=Number(b[key]??0)-Number(a[key]??0)
   if(delta)return field.endsWith('Contra')||field==='partidosPerdidos'?-delta:delta
  }
  return a.inscripcionId.localeCompare(b.inscripcionId)
 }).map((row,index)=>({...row,posicion:index+1}))
}
