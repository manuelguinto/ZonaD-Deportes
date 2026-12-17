import {Visits} from './Visits'
import {useEffect,useRef,useState} from 'react'
import {createRoot} from 'react-dom/client'
import {ArrowUpRight,CalendarDays,ChevronDown,ChevronLeft,ChevronRight,Star,Trophy,MapPin,Users,Shield,ArrowRight,X,RefreshCw,Search,Check,Clock3} from 'lucide-react'
import '@fontsource-variable/inter'
import '@fontsource/barlow-condensed/700-italic.css'
import '@fontsource/barlow-condensed/700.css'
import '../shared.css'
import './portal.css'
import {rankStandings} from './standings'
import Arena from './Arena'
import Crest,{TeamSport} from './Crest'
import News from './News'
import {Daily,useDaily} from './Daily'
import {Fixtures,Standings,Leaders,pending,finished,status} from './Panels'
import {date,label,part,useRows,type Named,type Division,type Entry,type Match,type Leader,type Standing,type Tournament} from './api'

const pages=['Resumen','Partidos','Resultados','Estadísticas','Equipos'] as const
type Page=typeof pages[number]
const titles:Record<string,string>={FUTBOL:'Fútbol',BASQUETBOL:'Básquetbol',EN_CURSO:'En curso'}

const normalizeTeam=(name:string)=>name.trim().toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g,'')

function Portal(){
 const [version,reload]=useState(0)
 const [tid,choose]=useState(()=>new URLSearchParams(location.search).get('torneo')||'municipales-2026')
 const [did,select]=useState('')
 const [all,setAll]=useState(false)
 const [detailDivision,setDetailDivision]=useState('')
 const [page,show]=useState<Page>('Resumen')
 const [group,filter]=useState('')
 const [round,pick]=useState(0)
 const [query,search]=useState('')
 const [team,club]=useState('')
 const [match,open]=useState<Match>()
 const [overlay,popup]=useState<'torneos'|'favoritos'|'partido'|'equipo'|''>('')
 const [fav,save]=useState<string[]>(()=>{try{const a=JSON.parse(localStorage.getItem('zd:fav')||'[]');return Array.isArray(a)?a:[]}catch{return []}})
 const modal=useRef<HTMLDialogElement>(null)
 const tournaments=useRows<Tournament>('torneos',version)
 const sports=useRows<Named>('deportes',version)
 const categories=useRows<Named>('categorias',version)
 const t=tournaments.rows.find(x=>x.id===tid)??tournaments.rows[0]
 const divisions=useRows<Division>(t?'torneos/'+part(t.id)+'/divisiones':'',version)
 const d=divisions.rows.find(x=>x.id===did)??divisions.rows.find(x=>x.deporteId==='FUTBOL')??divisions.rows[0]
 const sportsInTournament=[...new Set(divisions.rows.map(v=>v.deporteId))].sort().reverse()
 const options=divisions.rows.filter(v=>v.deporteId===d?.deporteId)
 const municipal=t?.id==='municipales-2026'
 const daily=useDaily(all&&t&&d?t.id:'',options,version)
 const detail=daily.rows.find(row=>row.division===detailDivision)
 const base=!all&&t&&d?'torneos/'+part(t.id)+'/divisiones/'+part(d.id)+'/':''
 const matches=useRows<Match>(base&&base+'partidos',version)
 const positions=useRows<Standing>(base&&base+'posiciones',version)
 const entries=useRows<Entry>(base&&base+'inscripciones',version)
 const groups=useRows<Named>(base&&base+'grupos',version)
 const leaders=useRows<Leader>(base&&base+'lideres',version)
 const basket=d?.deporteId==='BASQUETBOL'
 const category=categories.rows.find(c=>c.id===d?.categoriaId)?.nombre||label(d?.categoriaId)
 const zone=t?.zonaHoraria
 const matchDivision=all?detailDivision:d?.id
 const scorers=useRows<{inscripcionId:string;nombreJugador?:string;dorsal?:number;tipoAnotacion:string;totalPuntos:number}>(
  overlay==='partido'&&match&&finished(match)&&t&&matchDivision?
   'torneos/'+part(t.id)+'/divisiones/'+part(matchDivision)+'/partidos/'+part(match.id)+'/anotadores':'',version)
 function matchScorers(id:string){
  const rows=scorers.rows.filter(s=>s.inscripcionId===id)
  if(!rows.length)return null
  return <ul className="match-scorers" aria-label={'Anotadores de '+label(teamFor(id))}>
   {rows.map((s,index)=>{
    const count=s.totalPuntos
    const unit=s.tipoAnotacion==='AUTOGOL'?(count===1?'autogol':'autogoles'):basket?(count===1?'punto':'puntos'):(count===1?'gol':'goles')
    return <li key={index}>
     <span>{s.nombreJugador||(s.dorsal!=null?'N.º '+s.dorsal:'Jugador sin nombre público')}</span>
     <b>{count} {unit}</b>
    </li>
   })}
  </ul>
 }
 const groupOptions=all?[...new Set(daily.rows.flatMap(r=>r.matches.map(m=>m.grupoId)).filter((id):id is string=>!!id))].sort().map(id=>({id,nombre:'Grupo '+id})):groups.rows
 const teamFor=(id:string)=>(detail?.entries??entries.rows).find(e=>e.id===id)?.equipoId||id
 const games=(detail?.matches??matches.rows).filter(m=>!group||m.grupoId===group).sort((a,b)=>(a.fechaHoraInicio||'~').localeCompare(b.fechaHoraInicio||'~'))
 const table=rankStandings(positions.rows,group,basket,d?.criteriosDesempate)
 const players=leaders.rows.filter(p=>!group||entries.rows.some(e=>e.id===p.inscripcionId&&e.grupoId===group)).sort((a,b)=>a.posicionRanking-b.posicionRanking)
 const upcoming=games.filter(pending)
 const latest=games.filter(finished).reverse()
 const rounds=[...new Set(games.map(g=>g.jornada).filter(Boolean))].sort((a,b)=>a-b)
 if(games.some(g=>!g.jornada))rounds.push(-1)
 const active=rounds.includes(round)?round:upcoming.length?(upcoming[0].jornada||-1):(rounds.filter(r=>r>0).at(-1)??rounds.at(-1)??0)
 const inRound=games.filter(g=>active===-1?!g.jornada:!active||g.jornada===active)
 const selectedTeams=entries.rows.filter(e=>!group||e.grupoId===group)
 const sources=[tournaments,divisions,entries,groups,positions,leaders,matches,daily]
 const error=sources.some(r=>r.error)
 const loading=sources.some(r=>r.loading)
 const refresh=()=>reload(v=>v+1)
 useEffect(()=>{
  const listener=()=>{if(!document.hidden)refresh()}
  document.addEventListener('visibilitychange',listener)
  return ()=>document.removeEventListener('visibilitychange',listener)
 },[])
 useEffect(()=>{
  if(overlay)modal.current?.showModal()
  else modal.current?.close()
 },[overlay])
 useEffect(()=>{try{localStorage.setItem('zd:fav',JSON.stringify(fav))}catch{}},[fav])
 const toggle=(id:string)=>save(list=>list.includes(id)?list.filter(i=>i!==id):[...list,id])
 function go(next:Page){
  if(all&&next!=='Resumen'&&next!=='Partidos'&&next!=='Resultados'){setAll(false);filter('')}
  popup('');show(next);search('');pick(0);window.scrollTo(0,0)
 }
 function reset(){filter('');go('Resumen')}
 function change(id:string){
  choose(id);select('');setAll(false);reset()
  history.replaceState(null,'','?torneo='+part(id))
 }
 function teamDetail(id:string){club(id);popup('equipo')}
 const fixtures=(list:Match[])=><Fixtures {...{list,zone,teamFor}} open={m=>{open(m);popup('partido')}}/>
 const standings=(full=false)=><Standings {...{table,basket,teamDetail}} expand={full?undefined:()=>go('Estadísticas')}/>
 const teamSearch=<label className="search"><Search size={17}/><input type="search" placeholder="Buscar equipo" aria-label="Buscar equipo" value={query} onChange={e=>search(e.target.value)}/></label>
 const term=normalizeTeam(query)
 const matchesTeam=(id:string)=>normalizeTeam(label(id)).includes(term)
 const results=page!=='Resultados'?[]:(all?daily.rows:[{division:d?.id,entries:entries.rows,matches:matches.rows}]).flatMap(row=>{
  const teams=new Map(row.entries.map(e=>[e.id,e.equipoId]))
  const resolve=(id:string)=>teams.get(id)??id
  const categoryName=options.find(v=>v.id===row.division)?.nombre
  return row.matches.filter(m=>finished(m)&&(!group||m.grupoId===group)&&
   (!term||matchesTeam(resolve(m.equipoLocalInscripcionId))||matchesTeam(resolve(m.equipoVisitanteInscripcionId))))
   .map(m=>({m,resolve,categoryName,division:row.division,time:m.fechaHoraInicio?Date.parse(m.fechaHoraInicio):0}))
 }).sort((a,b)=>b.time-a.time)
 const leadersPanel=<Leaders {...{players,basket,teamDetail}}/>
 const overlayTitle=overlay==='torneos'?'Torneos disponibles':overlay==='favoritos'?'Mis favoritos':overlay==='partido'?'Detalle del partido':'Ficha del equipo'
 return <TeamSport.Provider value={{basket,municipal}}>
  <header><div className="wrap top flex items-center">
   <a className="brand" href="/"><img src="/Logo-ZonaD-Deportes.png" alt="ZonaD Deportes"/></a>
   <div className="sportButtons" role="group" aria-label="Deporte">
    {sportsInTournament.map(id=>{
     const active=d?.deporteId===id
     return <button type="button" key={id} aria-pressed={active} onClick={()=>{
      const next=divisions.rows.find(v=>v.deporteId===id)
      if(next&&!active){select(next.id);filter('');go(page)}
     }}>
      <span aria-hidden="true">{id==='BASQUETBOL'?'🏀':'⚽'}</span>
      {sports.rows.find(s=>s.id===id)?.nombre||titles[id]||label(id)}
     </button>
    })}
   </div>
   <button className="minor" onClick={()=>go('Partidos')}><CalendarDays/>Calendario</button>
   <button className="minor" onClick={()=>popup('favoritos')}><Star/>Favoritos</button>
   <a className="admin" href="/admin/"><Shield/>Administración<ArrowUpRight size={15}/></a>
  </div></header>
  <main className="wrap">
   {error?<section className="panel feedback" role="alert"><h2>No pudimos cargar la información</h2><button onClick={refresh}><RefreshCw/>Reintentar</button></section>:
   !t?<div className="panel feedback" role="status">{loading?'Cargando torneos…':'Aún no hay torneos publicados.'}</div>:<>
    <section className="hero">
     <Arena basket={basket}/>
     <div className="copy">
      <div className="overline"><span><i/>{titles[t.estadoTorneo]||label(t.estadoTorneo)}</span>
       <button className="switchCup" onClick={()=>popup('torneos')}><Trophy size={15}/>Torneos<ChevronDown size={14}/></button>
      </div>
      <h1>{t.nombre}</h1>
      <div className="info">{t.fechaInicio&&<span><CalendarDays/>{date(t.fechaInicio,zone,'short')}{t.fechaFin&&' – '+date(t.fechaFin,zone,'short')} {t.fechaFin?.slice(0,4)||t.fechaInicio.slice(0,4)}</span>}
      {d&&<span><Users/>{all?options.length+' categorías':entries.rows.length+' equipos'}</span>}{t.municipio&&<span><MapPin/>{t.municipio}</span>}</div>
     </div>
     <button className="star" aria-label="Guardar torneo en favoritos" aria-pressed={fav.includes(t.id)} onClick={()=>toggle(t.id)}><Star fill={fav.includes(t.id)?'currentColor':'none'}/></button>
    </section>
    <nav aria-label="Secciones del torneo">{pages.map(p=><button key={p} aria-current={page===p?'page':undefined} onClick={()=>go(p)}>{p}</button>)}</nav>
    {page==='Resumen'&&<News sport={d?.deporteId} key={t.id} tournament={t.id} zone={zone} version={version}/>}
    {!d?<section className="panel feedback">{loading?'Cargando…':'Aún no hay divisiones publicadas.'}</section>:<>
    <div className="filters">
     <label><Users/><select aria-label="Categoría" value={all?'':d.id} onChange={e=>{
       const id=e.target.value
       setAll(!id);if(id)select(id)
       filter('');go(!id&&page!=='Resumen'&&page!=='Resultados'?'Partidos':page)
     }}>
      <option value="">Todas las categorías</option>
      {options.map(v=><option key={v.id} value={v.id}>{v.id===d.id&&v.rama&&!municipal?category+' · '+label(v.rama):v.nombre}</option>)}
     </select><ChevronDown/></label>
     {(all||!!groupOptions.length)&&<label><select aria-label="Grupo" value={group} onChange={e=>{filter(e.target.value);pick(0)}}>
      <option value="">Todos los grupos</option>{groupOptions.map(g=><option key={g.id} value={g.id}>{g.nombre}</option>)}
     </select><ChevronDown/></label>}
     <button className="refresh" onClick={refresh} aria-label="Actualizar datos"><RefreshCw size={17}/></button>
    </div>
    {loading?<div role="status" className="panel feedback">Cargando información…</div>:page==='Resultados'?
     <section className="panel results">
      <div className="heading"><h2><Clock3/>Resultados ({results.length})</h2>{teamSearch}</div>
      {!results.length&&<p className="empty" role="status">{term?'No hay resultados para ese equipo con los filtros seleccionados.':'Aún no hay resultados confirmados para esta selección.'}</p>}
      {results.map(({m,resolve,division,categoryName},i)=><Fixtures key={division+'/'+m.id}
       list={[m]} zone={zone} teamFor={resolve} category={all?categoryName:undefined}
       previousDay={i?date(results[i-1].m.fechaHoraInicio,zone):undefined}
       open={game=>{setDetailDivision(division);open(game);popup('partido')}}/>)}
     </section>:all?
     <Daily rows={daily.rows} options={options} zone={zone} group={group} open={(m,id)=>{setDetailDivision(id);open(m);popup('partido')}}/>:<>
     {page==='Resumen'&&<div className="panels">
      <div className="stack">
       <section className="panel"><div className="heading"><h2><CalendarDays/>Próximos partidos</h2><button className="link" onClick={()=>go('Partidos')}>Ver todos <ArrowRight/></button></div>
        {fixtures(upcoming.slice(0,4))}
       </section>
       <section className="panel"><div className="heading"><h2><Clock3/>Últimos resultados</h2>{latest.length>0&&<button className="link" onClick={()=>go('Resultados')}>Ver todos <ArrowRight/></button>}</div>{fixtures(latest.slice(0,4))}</section>
      </div>
      <div className="stack">{standings()}{leadersPanel}</div>
     </div>}
     {page==='Estadísticas'&&<div className="stack">{standings(true)}{leadersPanel}</div>}
     {page==='Partidos'&&<section className="panel">
      <div className="heading"><h2><CalendarDays/>Calendario</h2>
      {!!rounds.length&&<div className="pager"><button aria-label="Anterior" disabled={active===rounds[0]} onClick={()=>pick(rounds[rounds.indexOf(active)-1])}><ChevronLeft/></button>
      <select aria-label="Jornada" value={active} onChange={e=>pick(Number(e.target.value))}>{rounds.map(r=><option key={r} value={r}>{r===-1?'Sin jornada':municipal?date(games.find(g=>g.jornada===r)?.fechaHoraInicio,zone,'short'):'Jornada '+r}</option>)}</select>
      <button aria-label="Siguiente" disabled={active===rounds.at(-1)} onClick={()=>pick(rounds[rounds.indexOf(active)+1])}><ChevronRight/></button></div>}
      </div>{fixtures(inRound)}
     </section>}
     {page==='Equipos'&&<section className="panel"><div className="heading"><h2><Users/>Equipos</h2>
      {teamSearch}</div>
      <div className="clubs">{selectedTeams.filter(e=>matchesTeam(e.equipoId)).map(e=>
       <button key={e.id} onClick={()=>teamDetail(e.equipoId)}><Crest id={e.equipoId} size={52}/>{label(e.equipoId)}<ChevronRight/></button>)}</div></section>}
    </>}
    </>}
   </>}
  </main>
  <Visits/>
  <dialog ref={modal} aria-label={overlayTitle} onClose={()=>popup('')} onClick={e=>{if(e.target===modal.current)popup('')}}>
   <div className="modalBody"><div className="heading"><h2>{overlayTitle}</h2><button aria-label="Cerrar" onClick={()=>popup('')}><X/></button></div>
    {(overlay==='torneos'||overlay==='favoritos')&&<>
     {tournaments.rows.filter(x=>overlay==='torneos'||fav.includes(x.id)).map(x=>
      <button key={x.id} className="choice" onClick={()=>change(x.id)}><Trophy/>{x.nombre}{x.id===t?.id?<Check/>:<ChevronRight/>}</button>)}
     {overlay==='favoritos'&&!tournaments.rows.some(x=>fav.includes(x.id))&&<p className="empty">Pulsa la estrella del torneo para guardarlo aquí.</p>}
    </>}
    {overlay==='partido'&&match&&<div className="detail">
     {detail&&<p>{options.find(v=>v.id===detail.division)?.nombre}</p>}
     <p>{match.jornada?'Jornada '+match.jornada:'Sin jornada'} · {status(match)}</p>
     <div className="duel">{[match.equipoLocalInscripcionId,match.equipoVisitanteInscripcionId].map((id,i)=><div key={id}>
      {i===1&&<strong>{finished(match)?match.marcadorLocal+' – '+match.marcadorVisitante:'VS'}</strong>}
      <button onClick={()=>teamDetail(teamFor(id))}><Crest id={teamFor(id)} size={64}/>{label(teamFor(id))}</button>
      {finished(match)&&matchScorers(id)}
     </div>)}</div>
     {finished(match)&&(scorers.loading||scorers.error||!scorers.rows.length)&&<p role="status">
      {scorers.loading?'Cargando anotadores…':scorers.error?'No se pudieron consultar los anotadores.':'Sin anotadores registrados.'}
     </p>}
     <p className="capitalize">{date(match.fechaHoraInicio,zone)} · {date(match.fechaHoraInicio,zone,'time')}</p>
     <p><MapPin size={16}/>{match.nombreSede||label(match.sedeId)}</p></div>}
    {overlay==='equipo'&&<><div className="detail"><Crest id={team} size={66}/><h2>{label(team)}</h2>
     {table.filter(r=>r.equipoId===team).map(r=><p key={r.inscripcionId}>{r.posicion}º lugar · {r.puntosClasificacion} puntos · {r.partidosGanados} victorias</p>)}</div>
     {fixtures(games.filter(m=>[m.equipoLocalInscripcionId,m.equipoVisitanteInscripcionId].some(id=>teamFor(id)===team)))}</>}
   </div>
  </dialog>
 </TeamSport.Provider>
}
createRoot(document.getElementById('root')!).render(<Portal/>)




