import {useEffect,useState} from 'react'
import {CalendarDays,ChevronDown,ChevronLeft,ChevronRight} from 'lucide-react'
import {date,part,type Division,type Entry,type Match} from './api'
import {Fixtures} from './Panels'

type Schedule={division:string;matches:Match[];entries:Entry[]}

async function read<T>(base:string,signal:AbortSignal):Promise<T[]>{
 const response=await fetch('/api/v1/public/'+base+'?limite=500',{signal,cache:'no-store'})
 if(!response.ok)throw Error()
 const result=await response.json()
 if(!result.success||!Array.isArray(result.data))throw Error()
 return result.data
}

export function useDaily(tournament:string,options:Division[],version:number){
 const key=tournament?JSON.stringify([tournament,options.map(d=>d.id),version]):''
 const [state,set]=useState<{key:string;rows:Schedule[];error?:boolean}>()
 useEffect(()=>{
  if(!key)return
  const [id,ids]:[string,string[]]=JSON.parse(key)
  const controller=new AbortController()
  const signal=controller.signal
  const rows:Schedule[]=[]
  async function load(){
   while(ids.length){
    const division=ids.shift()!
    const base='torneos/'+part(id)+'/divisiones/'+part(division)+'/'
    const [matches,entries]=await Promise.all([read<Match>(base+'partidos',signal),read<Entry>(base+'inscripciones',signal)])
    rows.push({division,matches,entries})
   }
  }
  Promise.all(Array.from({length:4},load)).then(()=>{
   if(!signal.aborted)set({key,rows})
  }).catch(()=>{
   if(!signal.aborted){set({key,rows:[],error:true});controller.abort()}
  })
  return ()=>controller.abort()
 },[key])
 return {rows:state?.key===key?state.rows:[],error:!!key&&state?.key===key&&state.error,loading:!!key&&state?.key!==key}
}

export function Daily({rows,options,zone,group,open}:{rows:Schedule[];options:Division[];zone?:string;group:string;open:(m:Match,division:string)=>void}){
 const [selected,pick]=useState('')
 let fmt:Intl.DateTimeFormat
 try{fmt=new Intl.DateTimeFormat('sv-SE',{timeZone:zone||'America/Mexico_City'})}
 catch{fmt=new Intl.DateTimeFormat('sv-SE',{timeZone:'UTC'})}
 const day=(m:Match)=>m.fechaHoraInicio?fmt.format(new Date(m.fechaHoraInicio)):''
 const today=fmt.format(new Date())
 const days=[...new Set(rows.flatMap(r=>r.matches.map(day)).filter(Boolean))].sort()
 const active=days.includes(selected)?selected:days.find(d=>d>=today)??days.at(-1)
 const index=days.indexOf(active||'')
 const sections=options.flatMap(d=>{
  const row=rows.find(r=>r.division===d.id)
  if(!row)return []
  const list=row.matches.filter(m=>day(m)===active&&(!group||group===m.grupoId))
   .sort((a,b)=>Date.parse(a.fechaHoraInicio!)-Date.parse(b.fechaHoraInicio!))
  return list.length?[{d,list,entries:row.entries}]:[]
 })
 return <section className="panel daily">
  <div className="heading"><h2><CalendarDays/>Partidos del día</h2>
   {active&&<div className="pager">
    <button aria-label="Fecha anterior" disabled={index<=0} onClick={()=>pick(days[index-1])}><ChevronLeft/></button>
    <select aria-label="Fecha" value={active} onChange={e=>pick(e.target.value)}>
     {days.map(d=><option key={d} value={d}>{date(d,zone,'short')} {d.slice(0,4)}</option>)}
    </select><ChevronDown size={14}/>
    <button aria-label="Fecha siguiente" disabled={index===days.length-1} onClick={()=>pick(days[index+1])}><ChevronRight/></button>
   </div>}
  </div>
  {!sections.length&&<p className="empty">No hay partidos para esta fecha y grupo.</p>}
  {sections.map(({d,list,entries})=><section key={d.id}>
   <h3>{d.nombre}<small>{list.length} {list.length===1?'partido':'partidos'}</small></h3>
   <Fixtures list={list} zone={zone} teamFor={id=>entries.find(e=>e.id===id)?.equipoId||id} open={m=>open(m,d.id)}/>
  </section>)}
 </section>
}
