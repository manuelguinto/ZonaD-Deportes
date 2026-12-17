import {ChartNoAxesColumn,ArrowRight,ChevronRight,Medal} from 'lucide-react'
import {type Match,type Standing,type Leader,label,date} from './api'
import Crest from './Crest'
export const pending=(m:Match)=>!m.resultadoConfirmado&&!['CANCELADO','SUSPENDIDO','FINALIZADO'].includes(m.estadoPartido)
export const finished=(m:Match)=>m.resultadoConfirmado&&m.estadoPartido==='FINALIZADO'
export const status=(m:Match)=>finished(m)?'Finalizado':label(m.estadoPartido)
export function Fixtures({list,zone,teamFor,open,category,previousDay}:{category?:string;previousDay?:string;list:Match[];zone?:string;teamFor:(id:string)=>string;open:(m:Match)=>void}){
 if(!list.length)return <p className="empty">No hay partidos para esta selección.</p>
 return list.map((m,i)=>{
  const home=teamFor(m.equipoLocalInscripcionId),away=teamFor(m.equipoVisitanteInscripcionId)
  const day=date(m.fechaHoraInicio,zone)
  return <div key={m.id}>
   {((i?date(list[i-1].fechaHoraInicio,zone):previousDay)!==day)&&<div className="day">{day}</div>}
   <button className="fixture" onClick={()=>open(m)}>
    <span className="home">{label(home)}<Crest id={home}/></span>
    <span className="versus">{finished(m)?<strong>{m.marcadorLocal} – {m.marcadorVisitante}</strong>:pending(m)?date(m.fechaHoraInicio,zone,'time'):status(m)}</span>
    <span className="away"><Crest id={away}/>{label(away)}</span>
    {(category||m.sedeId)&&<small className="place">{[category,m.nombreSede||(m.sedeId&&label(m.sedeId))].filter(Boolean).join(' · ')}{m.grupoId&&' · Grupo '+m.grupoId}</small>}
    <ChevronRight className="chev" size={17}/>
   </button>
  </div>
 })
}
type Options={basket:boolean;teamDetail:(id:string)=>void}
export function Standings({basket,teamDetail,table,expand}:Options&{table:Standing[];expand?:()=>void}){
 return <section className="panel standings">
  <div className="heading"><h2><ChartNoAxesColumn/>Tabla de posiciones</h2>{expand&&<button className="link" onClick={expand}>Ver tabla <ArrowRight/></button>}</div>
  {!table.length?<p className="empty">Aún no se ha publicado la clasificación.</p>:<>
   <div className="overflow-x-auto"><table><thead><tr><th>#</th><th>Equipo</th><th>PJ</th>{!expand&&<><th>G</th><th>E</th><th>P</th><th>Favor</th><th>Contra</th></>}<th>{basket?'DP':'DG'}</th><th>Pts</th></tr></thead>
   <tbody>{table.map(r=>{
    const diff=(basket?r.diferenciaPuntos:r.diferenciaGoles)??0
    return <tr key={r.inscripcionId}><td><span className={r.clasificado?'qualified':''}>{r.posicion}</span></td>
     <td><button onClick={()=>teamDetail(r.equipoId)}><Crest id={r.equipoId} size={25}/>{label(r.equipoId)}</button></td>
     <td>{r.partidosJugados}</td>{!expand&&<><td>{r.partidosGanados}</td><td>{r.partidosEmpatados??0}</td><td>{r.partidosPerdidos}</td><td>{r.golesFavor??r.puntosFavor}</td><td>{r.golesContra??r.puntosContra}</td></>}
     <td>{diff>0?'+':''}{diff}</td><td>{r.puntosClasificacion}</td></tr>
   })}</tbody></table></div>
   <div className="legend">{table.some(r=>r.clasificado)&&<span><i/>Clasificación</span>}<span>PJ · Partidos jugados</span><span>{basket?'DP · Dif. de puntos':'DG · Dif. de goles'}</span></div>
  </>}
 </section>
}
export function Leaders({players,basket,teamDetail}:Options&{players:Leader[]}){
 return <section className="panel"><div className="heading"><h2><Medal/>{basket?'Líderes de anotación':'Goleadores'}</h2></div>
  {!players.length?<p className="empty">Sin estadísticas individuales publicadas.</p>:<><div className="overflow-x-auto"><table><thead><tr><th>#</th><th>Jugador y equipo</th>{basket&&<><th>Libres</th><th>Dobles</th><th>Triples</th><th>Canastas</th></>}<th>{basket?'Puntos':'Goles'}</th></tr></thead>
   <tbody>{players.map((p,i)=><tr key={i}><td>{p.posicionRanking}</td><td><button onClick={()=>teamDetail(p.equipoId)}><Crest id={p.equipoId} size={27}/>
    <span className="scorer">{p.nombreJugador||(p.dorsal!=null?'N.º '+p.dorsal:'Jugador sin nombre público')}
     <small>{p.nombreEquipo||label(p.equipoId)}</small></span></button></td>
   {basket&&<><td>{p.tirosLibres}</td><td>{p.dobles}</td><td>{p.triples}</td><td>{p.totalCanastas}</td></>}<td>{basket?p.totalPuntos:p.goles}</td></tr>)}</tbody></table></div>
</>}
 </section>
}
