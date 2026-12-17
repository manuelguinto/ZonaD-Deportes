import {BulkImport} from './BulkImport'
import {Notices} from './Notices'
import {local} from './Users'
import {useEffect,useState,type FormEvent} from 'react'
import {MapPin, FileUp, Megaphone, CalendarDays, Trophy, UsersRound, Shirt, Medal, ListChecks} from 'lucide-react'
import './guide.css'

type Item={autorizadoPublicacionNombre?:boolean,rama?:string,zonaHoraria?:string,fechaHoraFin?:string,fechaInicio?:string,fechaFin?:string,id:string,nombre?:string,activo?:boolean,version?:number,deporteId?:string,categoriaId?:string,
  edadMaxima?:number,edadMinima?:number,fechaCorteEdad?:string,equipoId?:string,jugadorId?:string,
  inscripcionId?:string,dorsal?:number,sedeId?:string,equipoLocalInscripcionId?:string,equipoVisitanteInscripcionId?:string,
  fechaHoraInicio?:string,estadoPartido?:string,marcadorLocal?:number,marcadorVisitante?:number,jornada?:number,
  tipoAnotacion?:string,cantidad?:number,partidoId?:string,codigo?:string,publicado?:boolean}
type Session={token:string,role:string,tournament:string}
const steps=['Torneos','Deporte y categorías','Equipos','Jugadores','Calendario','Resultados','Avisos','Carga masiva','Sedes']
const icons=[Trophy,Medal,UsersRound,Shirt,CalendarDays,ListChecks,Megaphone,FileUp,MapPin]
const headings=['Nuevo torneo','Nueva categoría','Inscribir equipo','Registrar jugador','Programar partido','Resultado del partido']
const defaults=[{id:'FUTBOL',nombre:'Fútbol'},{id:'BASQUETBOL',nombre:'Básquetbol'}]
const showName=(member?:Item)=>member?.autorizadoPublicacionNombre??import.meta.env.DEV
const encode=encodeURIComponent
const label=(items:Item[],id?:string)=>items.find(i=>i.id===id)?.nombre
const norm=(s:string)=>s.trim().toLocaleLowerCase('es-MX')
const emptyFilters={text:'',club:'',day:'',round:''}
const searchable=(value:string)=>norm(value).normalize('NFD').replace(/[\u0300-\u036f]/g,'')
function localTime(iso:string,zone:string){
  const fmt=new Intl.DateTimeFormat('sv-SE',{timeZone:zone,dateStyle:'short',timeStyle:'short',hourCycle:'h23'})
  return fmt.format(new Date(iso)).replace(' ','T')
}
function instant(value:string,zone:string){
  const target=Date.parse(value+':00Z')
  let ms=target
  for(let i=0;i<3;i++){
    const iso=new Date(ms).toISOString()
    const shown=localTime(iso,zone)
    if(shown===value){
      const offset=(target-ms)/60000
      const pad=(n:number)=>String(Math.abs(n)).padStart(2,'0')
      return value+':00'+(offset<0?'-':'+')+pad(Math.trunc(offset/60))+':'+pad(offset%60)
    }
    ms+=target-Date.parse(shown+':00Z')
  }
  throw Error('Hora no válida para la zona del torneo.')
}
const date=(g:Item,zone:string)=>g.fechaHoraInicio?new Date(g.fechaHoraInicio).toLocaleString('es-MX',{timeZone:zone,dateStyle:'medium',timeStyle:'short'}):'Sin fecha'
function Options({items}:{items:Item[]}){
  return <>{items.map(x=><option key={x.id} value={x.id}>{x.nombre}</option>)}</>
}
function Catalog({title,items,allowNew=true,initial=''}:{initial?:string,title:string,items:Item[],allowNew?:boolean}){
  const [value,pick]=useState(initial)
  return <><label>{title}<select name="existing" value={value} onChange={e=>pick(e.target.value)} required={!allowNew}>
    <option value="">{allowNew?'Crear nuevo registro':'Selecciona una opción'}</option><Options items={items}/>
  </select></label>
  {!value && allowNew && <label>Nombre<input name="name" required maxLength={100}/></label>}</>
}

export function Guide({session}:{session:Session}){
  const global=session.role==='SUPER_ADMIN'
  const manage=global||session.role==='ADMIN_TORNEO'
  const capture=manage||session.role==='CAPTURISTA'
  const [step,go]=useState(0)
  const [tour,setTour]=useState(session.tournament)
  const [sport,setSport]=useState('FUTBOL')
  const [division,setDivision]=useState('')
  const [filters,setFilters]=useState(emptyFilters)
  const [team,setTeam]=useState('')
  const [home,setHome]=useState('')
  const [game,setGame]=useState('')
  const [eventId,setEventId]=useState('')
  const [edit,setEdit]=useState<Item>()
  const [sportEdit,setSportEdit]=useState(false)
  const [age,setAge]=useState('')
  const [data,setData]=useState<Record<string,Item[]>>({})
  const [error,setError]=useState('')
  const [notice,setNotice]=useState('')
  const [loading,setLoading]=useState(true)
  const [saving,setSaving]=useState(false)
  const [revision,reload]=useState(0)
  const busy=loading||saving
  const base='torneos/'+encode(tour)+'/divisiones'
  const root=base+'/'+encode(division)+'/'
  async function api(path:string,method='GET',body?:object,signal?:AbortSignal,optional=false){
    const res=await fetch('/api/v1/admin/'+path,{method,signal,redirect:'error',cache:'no-store',
      headers:{Authorization:'Bearer '+session.token,'Content-Type':'application/json'},body:JSON.stringify(body)})
    if(optional&&res.status===404)return null
    const result=await res.json()
    if(!res.ok||!result.success) throw Error(res.status===401?'Sesión vencida. Vuelve a entrar.':result.message||'No se pudo guardar.')
    return result.data
  }
  useEffect(()=>{
    const controller=new AbortController()
    const {signal}=controller
    async function all(path:string){
      const rows:Item[]=[]
      let page:Item[]
      do {
        page=await api(path+(rows.length?'?cursor='+encode(rows.at(-1)!.id):''),'GET',undefined,signal)
        rows.push(...page)
      } while(page.length===100)
      return rows.filter(x=>x.activo!==false||path==='sedes'||step===4&&path===root+'partidos')
    }
    async function load(){
      const next:Record<string,Item[]>={}
      const paths:Record<string,string>={}
      if(step===8){
        const venues=await all('sedes')
        if(!signal.aborted)setData({sedes:venues})
        return
      }
      if(global&&step>0&&step<6) paths.deportes='deportes'
      if(global) paths.torneos='torneos'
      else next.torneos=[await api('torneos/'+encode(tour),'GET',undefined,signal)]
      if(tour&&step!==7) paths.divisiones=base
      if(global&&step===1) paths.categorias='categorias'
      if(division&&step>=2&&step<6){
        paths.inscripciones=root+'inscripciones'
        if(global) paths.equipos='equipos'
        else if(import.meta.env.DEV) Object.assign(next,await local('labels',session.token,{division}))
        if(step===3||step===5){
          paths.plantillas=root+'plantillas'
          if(global) paths.jugadores='jugadores'
        }
        if(step>=4){
          paths.partidos=root+'partidos'
          if(capture) paths.sedes='sedes'
        }
        if(step===5) paths.anotaciones=root+'anotaciones'
      }
      await Promise.all(Object.entries(paths).map(async ([key,path])=>{next[key]=await all(path)}))
      if(!signal.aborted) setData(next)
    }
    setLoading(true)
    load().catch(e=>{if(!signal.aborted){setData({});setError(e.message)}}).finally(()=>{if(!signal.aborted)setLoading(false)})
    return ()=>controller.abort()
  },[step,tour,division,revision,session.token])
  const {torneos=[],divisiones=[],equipos=[],jugadores=[],inscripciones=[],plantillas=[],partidos=[],sedes=[],categorias=[],anotaciones=[]}=data
  const zone=torneos.find(t=>t.id===tour)?.zonaHoraria||'America/Mexico_City'
  const sports=defaults.map(d=>data.deportes?.find(x=>x.id===d.id)??d)
  const venues=sedes.slice().sort((a,b)=>Number(a.activo===false)-Number(b.activo===false)||(a.nombre||'').localeCompare(b.nombre||'','es'))
  const available=venues.filter(v=>v.activo!==false)
  const former=venues.find(v=>v.id===edit?.sedeId&&v.activo===false)
  const divisions=divisiones.filter(d=>d.deporteId===sport)
  const category=divisions.find(d=>d.id===division)
  const teams=inscripciones.map((i,n)=>({...i,nombre:label(equipos,i.equipoId)||i.nombre||'Equipo '+(n+1)}))
  const people=plantillas.map(p=>({...p,nombre:[p.dorsal!=null?'N.º '+p.dorsal:'',label(jugadores,p.jugadorId)||p.nombre].filter(Boolean).join(' · ')||'Jugador sin número'}))
  const games=partidos.slice().sort((a,b)=>(a.fechaHoraInicio?Date.parse(a.fechaHoraInicio):Infinity)-(b.fechaHoraInicio?Date.parse(b.fechaHoraInicio):Infinity)).map(g=>({...g,
    nombre:(label(teams,g.equipoLocalInscripcionId)||'Local')+' vs. '+(label(teams,g.equipoVisitanteInscripcionId)||'Visitante')}))
  const match=games.find(g=>g.id===game)
  const events=anotaciones.filter(a=>a.partidoId===game)
  const eventEdit=events.find(a=>a.id===eventId)
  function selectEvent(a?:Item){
    setEventId(a?.id??'');setTeam(a?.inscripcionId??'');setError('');setNotice('')
    if(a)requestAnimationFrame(()=>document.getElementById('event-form')?.scrollIntoView({block:'center'}))
  }
  const sides=teams.filter(t=>match&&[match.equipoLocalInscripcionId,match.equipoVisitanteInscripcionId].includes(t.id))
  const football=sport==='FUTBOL'
  const ageRequired=category?.edadMaxima!=null||category?.edadMinima!=null
  function move(n:number,resetFilters=n!==step){
    if(resetFilters)setFilters(emptyFilters)
    go(n);setEventId('');setSportEdit(false);setEdit(undefined);setTeam('');setHome('');setGame('');setAge('');setError('');setNotice('')
  }
  function begin(row:Item,isSport=false){
    setEdit(row);setSportEdit(isSport);setError('');setNotice('')
    setAge(row.edadMaxima?.toString()??'')
    setHome(row.equipoLocalInscripcionId??'')
    if(step===3)setTeam(row.inscripcionId??'')
    requestAnimationFrame(()=>document.getElementById('guide-editor')?.scrollIntoView({block:'center'}))
  }
  const record=step===2?equipos.find(x=>x.id===edit?.equipoId):step===3?jugadores.find(x=>x.id===edit?.jugadorId):edit
  function choose(id:string){
    setTour(id);setDivision('');move(1)
  }
  async function run(action:()=>Promise<void>){
    if(busy)return
    setSaving(true);setError('');setNotice('')
    try {await action();reload(n=>n+1)}
    catch(e){setError((e as Error).message)}
    finally{setSaving(false)}
  }
  function submit(e:FormEvent<HTMLFormElement>){
    e.preventDefault()
    const form=e.currentTarget
    const f=new FormData(form)
    const field=(key:string)=>String(f.get(key)??'').trim()
    const name=field('name')
    const existing=field('existing')
    const create=(path:string,body:object)=>api(path,'POST',{activo:true,...body})
    async function catalog(path:string,items:Item[]){
      if(existing)return existing
      if(!name)throw Error('Escribe un nombre.')
      if(items.some(r=>norm(r.nombre||'')===norm(name)))throw Error('Ese nombre ya existe. Selecciónalo en la lista.')
      return (await create(path,{nombre:name})).id
    }
    const patch=(path:string,row:Item,changes:object)=>api(path+'/'+encode(row.id),'PATCH',{version:row.version,...changes})
    void run(async()=>{
      if(step===8){
        if(!name)throw Error('Escribe el nombre de la sede.')
        if(available.some(v=>v.id!==edit?.id&&norm(v.nombre||'')===norm(name)))throw Error('Ya existe una sede con ese nombre.')
        if(edit)await patch('sedes',edit,{nombre:name})
        else await create('sedes',{nombre:name})
        setEdit(undefined);setNotice(edit?'Sede actualizada.':'Sede registrada.')
        return
      }
      if(edit&&step===4&&!manage){
        await api(root+'partidos/'+encode(edit.id)+'/sede','PATCH',{sedeId:existing,version:edit.version})
        move(step);setNotice('Sede del partido actualizada.')
        return
      }
      if(edit&&step<4){
        const others=[torneos,sportEdit?sports:divisions,equipos,jugadores][step]
        if(global||step!==3){
          if(!name)throw Error('Escribe un nombre.')
          if(step!==3&&others.some(x=>x.id!==record?.id&&norm(x.nombre||'')===norm(name)))throw Error('Ese nombre ya existe.')
        }
        if(step===0){
          const fechaInicio=field('from'),fechaFin=field('to')
          if(fechaInicio&&fechaFin&&fechaInicio>fechaFin)throw Error('Revisa las fechas del torneo.')
          await patch('torneos',edit,{nombre:name,...(fechaInicio||edit.fechaInicio?{fechaInicio:fechaInicio||null}:{}),
            ...(fechaFin||edit.fechaFin?{fechaFin:fechaFin||null}:{})})
        }else if(sportEdit){
          if(data.deportes?.some(d=>d.id===sport))await patch('deportes',edit,{nombre:name})
          else await create('deportes',{id:sport,codigo:sport,nombre:name})
        }else if(step===1){
          await patch(base,edit,{nombre:name,rama:field('rama'),edadMaxima:age?Number(age):null,fechaCorteEdad:field('cutoff')||null})
        }else if(step===2&&record){
          await patch('equipos',record,{nombre:name})
        }else if(step===3){
          const dorsal=Number(field('number'))
          if(people.some(p=>p.id!==edit.id&&p.inscripcionId===team&&p.dorsal===dorsal))throw Error('Ese número ya está ocupado en este equipo.')
          const autorizadoPublicacionNombre=f.has('publishName')
          const visibilityChanged=autorizadoPublicacionNombre!==showName(edit)
          const changed=dorsal!==edit.dorsal||visibilityChanged
          if(changed)await patch(root+'plantillas',edit,{dorsal,...(visibilityChanged?{autorizadoPublicacionNombre}:{})})
          if(global&&record&&name!==record.nombre){
            try{await patch('jugadores',record,{nombre:name})}
            catch(e){
              if(!changed)throw e
              move(step);reload(n=>n+1)
              throw Error('Se actualizó la plantilla, pero falta corregir el nombre. '+(e as Error).message)
            }
          }
        }
        move(step);setNotice('Cambios guardados.')
        return
      }
      if(step===0){
        if(!name||torneos.some(t=>norm(t.nombre||'')===norm(name)))throw Error('Usa un nombre de torneo único.')
        const t=await create('torneos',{nombre:name,zonaHoraria:'America/Mexico_City',estadoTorneo:'CONFIGURACION',publicado:false})
        choose(t.id)
      }else if(step===1){
        const nombre=label(categorias,existing)||name
        if(divisions.some(d=>norm(d.nombre||'')===norm(nombre)))throw Error('Ya existe esa categoría en este deporte.')
        const categoriaId=await catalog('categorias',categorias)
        const d=await create(base,{nombre,categoriaId,deporteId:sport,rama:field('rama'),formatoCompetencia:'LIGA',
          permiteEmpate:true,puntosVictoria:football?3:2,puntosEmpate:football?1:0,puntosDerrota:football?0:1,
          ...(age?{edadMaxima:Number(age),fechaCorteEdad:field('cutoff')}:{})})
        setDivision(d.id);move(2)
      }else if(step===2){
        const equipoId=await catalog('equipos',equipos)
        await create(root+'inscripciones',{equipoId})
      }else if(step===3){
        const dorsal=Number(field('number'))
        if(people.some(p=>p.inscripcionId===team&&p.dorsal===dorsal))throw Error('Ese número ya está ocupado en este equipo.')
        if(ageRequired){
          const birth=field('birth'),cut=category!.fechaCorteEdad!
          const years=Number(cut.slice(0,4))-Number(birth.slice(0,4))-Number(cut.slice(5)<birth.slice(5))
          if(years<(category?.edadMinima??0)||years>(category?.edadMaxima??Infinity))throw Error('La edad no corresponde a esta categoría.')
        }
        if(!global){
          if(!name)throw Error('Escribe el nombre del jugador.')
          await create(root+'plantillas',{nombre:name,inscripcionId:team,dorsal,
            ...(ageRequired?{fechaNacimiento:field('birth')}:{}),
            ...(import.meta.env.DEV&&f.has('publishName')?{}:{autorizadoPublicacionNombre:f.has('publishName')})})
          form.reset();setNotice('Jugador registrado.')
          return
        }
        const jugadorId=await catalog('jugadores',jugadores)
        if(ageRequired){
          const privatePath=root+'datos-privados'
          const record=existing?await api(privatePath+'/'+encode(jugadorId),'GET',undefined,undefined,true):null
          if(record&&record.fechaNacimiento!==field('birth'))throw Error('La fecha no coincide con el registro privado. Revisa la fecha de nacimiento.')
          if(!record)await create(privatePath,{id:jugadorId,fechaNacimiento:field('birth')})
        }
        await create(root+'plantillas',{inscripcionId:team,jugadorId,dorsal,...(import.meta.env.DEV&&f.has('publishName')?{}:{autorizadoPublicacionNombre:f.has('publishName')})})
      }else if(step===4){
        const old=edit?.fechaHoraInicio
        const fechaHoraInicio=old&&localTime(old,zone)===field('start')?old:instant(field('start'),zone)
        const sedeId=existing||await catalog('sedes',available)
        const details={equipoLocalInscripcionId:home,equipoVisitanteInscripcionId:field('away'),
          fechaHoraInicio,sedeId,jornada:Number(field('round')),activo:f.has('active')}
        if(edit){
          const end=edit.fechaHoraFin
          const duration=end&&old?Date.parse(end)-Date.parse(old):0
          await patch(root+'partidos',edit,{...details,...(duration?{fechaHoraFin:new Date(Date.parse(fechaHoraInicio)+duration).toISOString()}:{}),
            ...(edit.estadoPartido==='PENDIENTE'?{estadoPartido:'PROGRAMADO'}:{})})
          move(step);setNotice('Partido actualizado.')
          return
        }
        await create(root+'partidos',{...details,fase:'REGULAR',estadoPartido:'PROGRAMADO',resultadoConfirmado:false})
        setHome('')
      }else{
        const path=root+'partidos/'+encode(game)
        if(field('player')){
          const tipoAnotacion=field('kind'),cantidad=Number(field('quantity'))
          const valorUnitario=tipoAnotacion==='TRIPLE'?3:tipoAnotacion==='DOBLE'?2:1
          const body={jugadorId:field('player'),inscripcionId:team,tipoAnotacion,cantidad,valorUnitario,totalPuntos:valorUnitario*cantidad}
          if(eventEdit){
            await patch(root+'anotaciones',eventEdit,body)
            selectEvent();setNotice('Anotación actualizada. Se conservó el marcador final.')
            return
          }
          await api(path+'/anotaciones','PUT',body)
          selectEvent()
        }else{
          await api(path+'/resultado','PUT',{marcadorLocal:Number(field('local')),marcadorVisitante:Number(field('visitor')),version:match?.version})
        }
      }
      form.reset()
      setNotice(['Torneo guardado.','Categoría lista. Ya puedes inscribir equipos.','Equipo inscrito.','Jugador registrado.',f.has('active')?'Partido programado.':'Partido guardado como inactivo.',field('player')?'Anotación guardada.':'Marcador guardado.'][step])
    })
  }
  const missing=!tour?0:!category?1:teams.length<2?2:!games.length?4:6
  const required=step===3?teams.length===0:step===4?teams.length<2:step===5?!games.length:false
  const blocked=step>0&&step!==8&&(!tour||step<6&&step>=2&&!category||required)
  const showForm=step===5?capture:global||!!edit||step===3&&manage||step===4&&manage
  const rows:Item[]=[torneos,divisions,teams,people,games,games,[],[],venues][step]
  const term=searchable(filters.text)
  const filtering=!!(term||filters.club||filters.day||filters.round)
  const list=filtering?rows.filter(row=>{
    if(filters.club&&row.inscripcionId!==filters.club)return false
    if(term&&!searchable(row.nombre||'').includes(term))return false
    if(filters.round&&String(row.jornada)!==filters.round)return false
    if(filters.day&&(!row.fechaHoraInicio||localTime(row.fechaHoraInicio,zone).slice(0,10)!==filters.day))return false
    return true
  }):rows
  const searchLabel=step===1?'Buscar categoría':step===3?'Buscar jugador':step===8?'Buscar sede':'Buscar equipo'
  const rounds=step===4?[...new Set(games.flatMap(g=>g.jornada==null?[]:[g.jornada]))].sort((a,b)=>a-b):[]
  const searchPanel=step!==0&&<div className="catalog-filters" role="search" aria-label={'Filtros de '+steps[step]}>
    {step===3&&<label>Filtrar por equipo<select value={filters.club} onChange={e=>setFilters({...filters,club:e.target.value})}>
      <option value="">Todos los equipos</option><Options items={teams}/></select></label>}
    <label>{searchLabel}<input type="search" value={filters.text} onChange={e=>setFilters({...filters,text:e.target.value})}
      placeholder={step===4||step===5?'Local o visitante':step===3?'Nombre o dorsal':'Escribe un nombre'}/></label>
    {step===4&&<>
      <label>Filtrar por fecha<input type="date" value={filters.day} onChange={e=>setFilters({...filters,day:e.target.value})}/></label>
      <label>Filtrar por jornada<select value={filters.round} onChange={e=>setFilters({...filters,round:e.target.value})}>
        <option value="">Todas las jornadas</option>{rounds.map(n=><option key={n} value={n}>Jornada {n}</option>)}
      </select></label>
    </>}
    {filtering&&<button type="button" onClick={()=>setFilters(emptyFilters)}>Limpiar filtros</button>}
  </div>
  const count=filtering?list.length+' de '+rows.length:list.length
  const noMatches=filtering&&!list.length&&<p role="status" className="mt-4">No hay coincidencias con estos filtros.</p>
  return <main className="guide max-w-7xl mx-auto p-4 md:p-7">
    <small>ADMINISTRACIÓN DEPORTIVA</small>
    <h1>{steps[step]}</h1>
    <nav aria-label="Gestión deportiva">{[0,1,2,3,8,4,5,6,7].map(i=>{
      const title=steps[i]
      if(i===8?!capture:i>=6&&!manage)return null
      const Icon=icons[i]
      return <button key={title} disabled={busy} aria-current={i===step?'page':undefined} onClick={()=>move(i)}><Icon size={19}/>{title}</button>
    })}</nav>
    {step>0&&step!==8&&<fieldset disabled={busy} className="guide-context">
      <label>Torneo<select disabled={!global} value={tour} onChange={e=>{setTour(e.target.value);setDivision('');move(step,true)}}>
        <option value="">Selecciona un torneo</option><Options items={torneos}/></select></label>
      {step<6&&<label>Deporte<select value={sport} onChange={e=>{setSport(e.target.value);setDivision('');move(step,true)}}>
        <Options items={sports}/><option disabled>Voleibol · próximamente</option></select></label>}
      {global&&tour&&step===1&&<button type="button" onClick={()=>begin(sports.find(x=>x.id===sport)!,true)}>Editar deporte</button>}
      {step>=2&&step<6&&<label>Categoría<select value={division} onChange={e=>{setDivision(e.target.value);move(step,true)}}>
        <option value="">Selecciona una categoría</option><Options items={divisions}/></select></label>}
    </fieldset>}
    {loading&&<p role="status">Cargando opciones…</p>}
    {error&&<p role="alert">{error}</p>}
    {notice&&<p className="guide-success" role="status">{notice}</p>}
    {!loading&&blocked&&<section className="zd-card grid gap-3"><h2>{!tour?'Elige un torneo':!category?'Elige una categoría':step===5?'Programa un partido primero':step===4?'Necesitas dos equipos distintos':'Inscribe un equipo primero'}</h2>
      <p>{!tour?'Puedes seleccionar uno existente arriba o crear uno en Torneos.':!category?'Las categorías dependen del torneo y el deporte seleccionados.':'Al guardar, las listas se actualizan automáticamente.'}</p>
      <button onClick={()=>move(missing)}>Ir a {steps[missing]}</button></section>}
    {!loading&&step===8&&capture&&<div className="guide-layout">
      <section className="zd-card grid gap-4" id="guide-editor">
        <h2>{edit?'Editar sede':'Nueva sede'}</h2>
        <p>Las sedes se comparten entre torneos. La baja conserva los partidos registrados.</p>
        <form key={edit?.id||'new'} onSubmit={submit}><fieldset disabled={busy} className="grid gap-4">
          <label>Nombre de la sede<input required name="name" maxLength={100} defaultValue={edit?.nombre} placeholder="Ej. Campo 1 Cimientos"/></label>
          <button className="zd-primary">{edit?'Guardar cambios':'Registrar sede'}</button>
          {edit&&<button type="button" onClick={()=>move(8)}>Cancelar edición</button>}
        </fieldset></form>
      </section>
      <section className="zd-card">
        <div className="flex flex-wrap items-center justify-between gap-2"><h2>Sedes ({count})</h2>
          <button disabled={busy} onClick={()=>move(4)}>Ir a Calendario →</button></div>
        {searchPanel}{noMatches}
        {!filtering&&!venues.length&&<p>Aún no hay sedes registradas.</p>}
        {list.map(v=><article key={v.id}>
          <div><strong>{v.nombre}</strong>{v.activo===false&&<p>Inactiva</p>}</div>
          <div className="flex flex-wrap gap-2">
            <button disabled={busy} onClick={()=>begin(v)}>Editar</button>
            <button disabled={busy} onClick={()=>{
              const activate=v.activo===false
              if(!activate&&!confirm('¿Dar de baja '+v.nombre+' para todos los torneos? Los partidos existentes conservarán su sede.'))return
              void run(async()=>{
                await api('sedes/'+encode(v.id),'PATCH',{activo:activate,version:v.version})
                setEdit(undefined);setNotice(activate?'Sede reactivada.':'Sede dada de baja.')
              })
            }}>{v.activo===false?'Reactivar':'Dar de baja'}</button>
          </div>
        </article>)}
      </section>
    </div>}
    {!loading&&!blocked&&manage&&step===6&&<Notices key={tour} name={label(torneos,tour)||'Torneo'}
      sports={divisiones.map(d=>d.deporteId)} published={!!torneos.find(t=>t.id===tour)?.publicado}
      tour={tour} token={session.token} api={api}/>}
    {!loading&&!blocked&&manage&&step===7&&<BulkImport key={tour} tour={tour} token={session.token} onBusy={setSaving}/> }
    {!loading&&!blocked&&step<6&&<div className={'guide-layout '+(showForm?'':'guide-wide')}>
      {showForm&&<section id="guide-editor" className="zd-card grid gap-4">
        <h2>{step===4&&!manage?'Cambiar sede':edit?'Editar '+(sportEdit?'deporte':['torneo','categoría','equipo','jugador','partido'][step]):headings[step]}</h2>
        {edit&&(sportEdit||global&&(step===2||step===3))&&<p>El cambio de nombre se reflejará en todos los torneos que usan este registro.</p>}
        {step===1&&!sportEdit&&<p>Al guardar, la categoría quedará asociada al deporte y al torneo seleccionados.</p>}
        {step===5&&<label>Partido<select value={game} onChange={e=>{setGame(e.target.value);selectEvent()}}>
          <option value="">Elige un partido</option>{games.filter(g=>g.estadoPartido!=='CANCELADO'&&(!term||searchable(g.nombre).includes(term)||g.id===game)).map(g=><option key={g.id} value={g.id}>{g.nombre} · {date(g,zone)}</option>)}</select></label>}
        {(step!==5||match)&&<form key={edit?(sportEdit?'sport:':'edit:')+edit.id:'new:'+(game||division||sport)} onSubmit={submit}>
          <fieldset className="grid gap-4" disabled={busy}>
            {step===0&&<label>Nombre del torneo<input required name="name" placeholder="Ej. Cimientos 2026" defaultValue={edit?.nombre} maxLength={100}/></label>}
            {step===0&&edit&&<>
              <label>Fecha de inicio<input type="date" name="from" defaultValue={edit.fechaInicio}/></label>
              <label>Fecha de fin<input type="date" name="to" defaultValue={edit.fechaFin}/></label>
            </>}
            {edit&&step>=1&&step<=3&&(global||step!==3)&&<label>Nombre
              <input required name="name" maxLength={100} defaultValue={record?.nombre}/></label>}
            {step===1&&!sportEdit&&<>
              {!edit&&<Catalog title="Categoría" items={categorias}/>}
              <label>Rama<select name="rama" defaultValue={edit?.rama}><option value="MIXTA">Mixta</option><option value="FEMENIL">Femenil</option><option value="VARONIL">Varonil</option></select></label>
              <label>Edad límite en años (opcional)<input type="number" min="0" max="120" value={age} onChange={e=>setAge(e.target.value)} placeholder="Sin límite"/></label>
              {(age||edit?.edadMinima!=null)&&<label>Fecha de corte para calcular la edad<input name="cutoff" defaultValue={edit?.fechaCorteEdad} type="date" required/></label>}
            </>}
            {step===2&&!edit&&<Catalog title="Equipo" items={equipos.filter(e=>!teams.some(t=>t.equipoId===e.id))}/>}
            {step===3&&<>
              <label>Equipo<select disabled={!!edit} required value={team} onChange={e=>setTeam(e.target.value)}><option value="">Selecciona un equipo</option><Options items={teams}/></select></label>
              {!edit&&!global&&<label>Nombre del jugador<input name="name" required maxLength={100}/></label>}
              {!edit&&global&&<Catalog title="Jugador" items={jugadores.filter(j=>!people.some(p=>p.jugadorId===j.id))}/>}
              <label>Número de camiseta<input required name="number" defaultValue={edit?.dorsal} type="number" min="0" max="999"/></label>
              <label className="guide-check"><input type="checkbox" name="publishName" defaultChecked={showName(edit)}/> {import.meta.env.DEV?'Mostrar el nombre en las estadísticas locales':'Tengo autorización para publicar el nombre en los líderes de esta categoría'}</label>
              {!edit&&ageRequired&&<label>Fecha de nacimiento · privada<input name="birth" type="date" required max={category?.fechaCorteEdad}/></label>}
            </>}
            {step===4&&!manage&&edit&&<>
              <strong>{edit.nombre}</strong><p>{date(edit,zone)} · {label(sedes,edit.sedeId)||'Sede por confirmar'}</p>
              <Catalog title="Sede" items={available} allowNew={false} initial={former?'':edit.sedeId}/>
              {!available.length&&<button type="button" onClick={()=>move(8)}>Registrar sede</button>}
            </>}
            {step===4&&manage&&<>
              <label>Equipo local<select required value={home} onChange={e=>setHome(e.target.value)}><option value="">Selecciona el local</option><Options items={teams}/></select></label>
              <label>Equipo visitante<select key={home} defaultValue={edit?.equipoVisitanteInscripcionId===home?"":edit?.equipoVisitanteInscripcionId} name="away" required><option value="">Selecciona el visitante</option><Options items={teams.filter(t=>t.id!==home)}/></select></label>
              <label>Fecha y hora del torneo ({zone})<input defaultValue={edit?.fechaHoraInicio?localTime(edit.fechaHoraInicio,zone):""} type="datetime-local" name="start" required/></label>
              <label>Jornada<input type="number" min="1" name="round" defaultValue={edit?.jornada??1} required/></label>
              <Catalog title="Sede" items={former?[{...former,nombre:former.nombre+' (inactiva, conservar)'},...available]:available}
                initial={edit?.sedeId||''} allowNew={!available.length&&!former}/>
              <label className="guide-check"><input type="checkbox" name="active" defaultChecked={edit?.activo!==false}/> Partido activo</label>
            </>}
            {step===5&&match&&<div className="grid grid-cols-2 gap-3">
              <label>{label(teams,match.equipoLocalInscripcionId)}<input required name="local" type="number" min="0" defaultValue={match.marcadorLocal}/></label>
              <label>{label(teams,match.equipoVisitanteInscripcionId)}<input required name="visitor" type="number" min="0" defaultValue={match.marcadorVisitante}/></label>
            </div>}
            <button className="zd-primary">{saving?'Guardando…':step===5?'Guardar marcador final':edit?'Guardar cambios':headings[step].replace('Nuevo torneo','Crear torneo').replace('Nueva categoría','Guardar categoría')}</button>
            {edit&&<button type="button" onClick={()=>move(step)}>Cancelar edición</button>}
          </fieldset>
        </form>}
        {step===5&&match&&<>
          <h2>Anotaciones por jugador</h2>
          <p>El detalle individual se registra por separado del marcador final.</p>
          <form id="event-form" key={game+'-'+eventId} onSubmit={submit}><fieldset disabled={busy} className="grid gap-3">
            <label>Equipo<select required value={team} onChange={e=>setTeam(e.target.value)}><option value="">Selecciona el equipo</option><Options items={sides}/></select></label>
            <label>Jugador<select defaultValue={eventEdit?.inscripcionId===team?eventEdit.jugadorId:''} key={team} name="player" required><option value="">Número y nombre</option>
              {people.filter(p=>p.inscripcionId===team).map(p=><option key={p.id} value={p.jugadorId}>{p.nombre}</option>)}</select></label>
            {team&&!people.some(p=>p.inscripcionId===team)&&<p>Este equipo todavía no tiene jugadores registrados.</p>}
            <label>Tipo<select name="kind" defaultValue={eventEdit?.tipoAnotacion}>{football?<><option value="GOL">Gol</option><option value="GOL_PENAL">Gol de penal</option><option value="AUTOGOL">Autogol</option></>:<><option value="TIRO_LIBRE">Tiro libre</option><option value="DOBLE">Doble</option><option value="TRIPLE">Triple</option></>}</select></label>
            <label>Cantidad<input required type="number" name="quantity" min="1" defaultValue={eventEdit?.cantidad??1}/></label>
            <button className="zd-primary">{eventEdit?'Guardar anotación':'Agregar anotación'}</button>
            {eventEdit&&<button type="button" onClick={()=>selectEvent()}>Cancelar edición</button>}
          </fieldset></form>
          {events.map(a=>{
            const person=people.find(p=>p.jugadorId===a.jugadorId&&p.inscripcionId===a.inscripcionId)
            const description=(person?.nombre||'Jugador sin ficha')+' · '+a.tipoAnotacion?.replaceAll('_',' ')+' × '+a.cantidad
            return <div key={a.id} className="grid gap-2 border-t pt-3">
              <strong>{description}</strong>
              <p>{label(teams,a.inscripcionId)}</p>
              {manage&&<div className="flex flex-wrap gap-2">
                <button disabled={busy} onClick={()=>selectEvent(a)}>Editar anotación</button>
                <button disabled={busy} onClick={()=>{
                  if(confirm('¿Eliminar '+description+'? Se conservará el marcador final.'))void run(async()=>{
                    await api(root+'anotaciones/'+encode(a.id),'PATCH',{activo:false,version:a.version})
                    selectEvent();setNotice('Anotación eliminada. Se conservó el marcador final.')
                  })
                }}>Eliminar</button>
                {person&&<button disabled={busy} onClick={()=>{
                  const publish=!showName(person)
                  if(publish&&!confirm('¿Confirmas que tienes autorización para publicar el nombre de '+person.nombre+' en esta categoría?'))return
                  void run(async()=>{
                    await api(root+'plantillas/'+encode(person.id),'PATCH',{version:person.version,autorizadoPublicacionNombre:publish})
                    setNotice(publish?'Nombre visible en las estadísticas.':'Se mostrará solo el dorsal.')
                  })
                }}>{showName(person)?'Ocultar nombre':'Publicar nombre'}</button>}
              </div>}
            </div>
          })}
        </>}
      </section>}
      <section className="zd-card">
        <div className="flex flex-wrap justify-between gap-2 items-center">
          <h2>{['Torneos disponibles','Categorías del deporte','Equipos inscritos','Plantilla','Partidos','Marcadores'][step]} ({count})</h2>
          {step>0&&step<5&&<button disabled={busy} onClick={()=>move(step+1)}>Ir a {steps[step+1]} →</button>}
        </div>
        {searchPanel}{noMatches}
        {!filtering&&!list.length&&<p className="mt-4">Todavía no hay registros para esta selección.</p>}
        {list.map(row=><article key={row.id}>
          <div><strong>{row.nombre}</strong>
            {step===0&&<p>{row.publicado?'Publicado':'Borrador'}</p>}
            {step===1&&<p>{row.edadMaxima!=null?'Hasta '+row.edadMaxima+' años':'Sin edad máxima'}</p>}
            {step===3&&<p>{label(teams,row.inscripcionId)}</p>}
            {step>=4&&<p>{row.jornada?'Jornada '+row.jornada:'Sin jornada'} · {date(row,zone)} · {label(sedes,row.sedeId)||'Sede por confirmar'}</p>}
          </div>
          <div className="flex flex-wrap items-center gap-2">
            {step===0&&<>
              <button className="zd-primary" disabled={busy} onClick={()=>choose(row.id)}>Abrir</button>
              {manage&&<><button disabled={busy} onClick={()=>begin(row)}>Editar</button>
              {global&&<button disabled={busy} onClick={()=>{
                if(confirm('¿Dar de baja el torneo '+row.nombre+'?'))void run(async()=>{
                  await api('torneos/'+encode(row.id),'DELETE')
                  if(tour===row.id){setTour('');setDivision('')}
                  setEdit(undefined);setNotice('Torneo dado de baja.')
                })
              }}>Dar de baja</button>}</>}
            </>}
            {manage&&(step===1||step===2&&global&&equipos.some(x=>x.id===row.equipoId)
              ||step===3&&(!global||jugadores.some(x=>x.id===row.jugadorId))
              ||step===4&&['PROGRAMADO','REPROGRAMADO','PENDIENTE'].includes(row.estadoPartido||''))&&
              <button disabled={busy} onClick={()=>begin(row)}>Editar</button>}
            {step===1&&<button onClick={()=>{setDivision(row.id);move(2)}}>Ver equipos</button>}
            {step===2&&<button onClick={()=>{move(3);setTeam(row.id);setFilters({...emptyFilters,club:row.id})}}>Ver jugadores</button>}
            {step===4&&capture&&!manage&&['PROGRAMADO','REPROGRAMADO','PENDIENTE'].includes(row.estadoPartido||'')&&
              <button disabled={busy} onClick={()=>begin(row)}>Cambiar sede</button>}
            {step===4&&!edit&&manage&&row.estadoPartido==='PROGRAMADO'&&<button disabled={busy} onClick={()=>void run(async()=>{await api(root+'partidos/'+encode(row.id),'PATCH',{version:row.version,activo:row.activo===false});setNotice('Estado actualizado.')})}>{row.activo===false?'Activar':'Desactivar'}</button>}
            {step>=4&&<><strong>{row.activo===false?'Inactivo · ':''}{row.marcadorLocal!=null?row.marcadorLocal+' – '+row.marcadorVisitante:row.estadoPartido}</strong>
              {capture&&row.activo!==false&&row.estadoPartido!=='CANCELADO'&&<button onClick={()=>{move(5);setGame(row.id)}}>Resultado</button>}</>}
          </div>
        </article>)}
      </section>
    </div>}
  </main>
}




