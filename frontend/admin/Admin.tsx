import {Users,local} from './Users'
import { useEffect, useState, type FormEvent } from 'react'
import './admin.css'

type Row = Record<string, string | number | boolean | null>
type Field = [string, string, (string | string[])?, boolean?]
type Resource = { title: string, scope: 0 | 1 | 2, fields: Field[], defaults?: Row }
type Session = { user?:string, token: string, role: string, tournament: string }
const names: Field[] = [['nombre','Nombre'], ['codigo','Código','text',true]]
const member: Field[] = [['inscripcionId','ID de inscripción'], ['jugadorId','ID de jugador']]
const schedule: Field[] = [
  ['fechaHoraInicio','Inicio con zona horaria'], ['fechaHoraFin','Fin con zona horaria','text',true],
  ['sedeId','ID de sede'], ['jornada','Jornada','number']
]
const score: Field[] = [
  ['marcadorLocal','Local','number'], ['marcadorVisitante','Visitante','number'],
  ['penalesLocal','Penales local','number',true], ['penalesVisitante','Penales visitante','number',true],
  ['ganadorInscripcionId','ID de inscripción ganadora','text',true],
  ['detalleAnotacionesCompleto','Detalle de anotaciones completo','checkbox']
]
const events: Field[] = [...member, ['tipoAnotacion','Tipo',['GOL','AUTOGOL','GOL_PENAL','TIRO_LIBRE','DOBLE','TRIPLE']], ['cantidad','Cantidad','number']]
const resources: Record<string, Resource> = {
  torneos: {title:'Torneos', scope:0, fields:[...names, ['municipio','Municipio','text',true], ['estadoGeografico','Estado','text',true], ['pais','País','text',true], ['zonaHoraria','Zona horaria'],['fechaInicio','Inicio','date',true],['fechaFin','Fin','date',true]], defaults:{pais:'México',zonaHoraria:'America/Mexico_City',estadoTorneo:'CONFIGURACION',publicado:false}},
  deportes: {title:'Deportes', scope:0, fields:[...names,['tipoEstadistica','Estadística',['GOLES','PUNTOS']],['permiteEmpate','Permite empate','checkbox']]},
  anuncios: {title:'Anuncios', scope:1, fields:[]},
  categorias: {title:'Categorías', scope:0, fields:names},
  equipos: {title:'Equipos', scope:0, fields:[...names,['nombreCorto','Nombre corto','text',true]]},
  jugadores: {title:'Jugadores', scope:0, fields:[['nombre','Nombre deportivo']]},
  sedes: {title:'Sedes', scope:0, fields:[...names,['cancha','Cancha','text',true],['municipio','Municipio','text',true],['estado','Estado','text',true]]},
  divisiones: {title:'Divisiones', scope:1, fields:[...names,['deporteId','ID de deporte'],['categoriaId','ID de categoría'],
    ['rama','Rama',['MIXTA','FEMENIL','VARONIL']],['edadMinima','Edad mínima','number',true],['edadMaxima','Edad máxima','number',true],
    ['fechaCorteEdad','Fecha de corte','date',true],['formatoCompetencia','Formato de competencia'],
    ['puntosVictoria','Puntos por victoria','number'],['puntosEmpate','Puntos por empate','number'],['puntosDerrota','Puntos por derrota','number']],
    defaults:{formatoCompetencia:'TODOS_CONTRA_TODOS',puntosVictoria:3,puntosEmpate:1,puntosDerrota:0}},
  administradores: {title:'Administradores', scope:1, fields:[['rol','Rol',['ADMIN_TORNEO','CAPTURISTA','CONSULTA_ADMIN']]]},
  grupos: {title:'Grupos', scope:2, fields:names},
  inscripciones: {title:'Inscripciones', scope:2, fields:[['equipoId','ID de equipo'],['grupoId','ID de grupo','text',true]]},
  'datos-privados': {title:'Edades', scope:2, fields:[['fechaNacimiento','Fecha de nacimiento','date']]},
  plantillas: {title:'Plantillas', scope:2, fields:[...member,['dorsal','Dorsal','number',true]]},
  partidos: {title:'Partidos', scope:2, fields:[['equipoLocalInscripcionId','ID de inscripción local'],['equipoVisitanteInscripcionId','ID de inscripción visitante'],
    ...schedule,['fase','Fase'],['grupoId','ID de grupo','text',true]], defaults:{fase:'REGULAR',estadoPartido:'PROGRAMADO',resultadoConfirmado:false}},
  anotaciones: {title:'Anotaciones', scope:2, fields:[['partidoId','ID de partido'],...events]}
}

// Los datos del token solo orientan la navegación. La API autoriza cada operación.
function sessionFor(token: string): Session {
  if (!token) throw new Error('Falta el token de acceso.')
  const payload = JSON.parse(atob(token.split('.')[1].replace(/-/g,'+').replace(/_/g,'/')))
  const role = payload.zonadRole ?? (import.meta.env.DEV ? (payload.super_admin === true ? 'SUPER_ADMIN' : payload.role) : undefined)
  const tournament = payload.zonadTorneoId ?? (import.meta.env.DEV ? payload.torneoId : undefined)
  if (!['SUPER_ADMIN','ADMIN_TORNEO','CAPTURISTA','CONSULTA_ADMIN'].includes(role)
      || (role !== 'SUPER_ADMIN' && !tournament)) throw new Error()
  return {token, role, tournament:role === 'SUPER_ADMIN' ? '' : String(tournament)}
}

async function request(token:string, path:string, method='GET', body?:Row, signal?:AbortSignal) {
  const response = await fetch('/api/v1/admin/' + path, {method, signal, cache:'no-store', redirect:'error',
    headers:{Authorization:'Bearer ' + token, 'Content-Type':'application/json'},
    body:body ? JSON.stringify(body) : undefined})
  const result = await response.json()
  if (!response.ok || !result.success) throw new Error(response.status === 401 ? 'Sesión inválida o caducada. Sal e inicia sesión de nuevo.'
    : response.status === 403 ? 'Sin permiso para esta operación.' : result.message || 'No se pudo completar la solicitud.')
  return result.data
}

export default function Admin() {
  const [session,setSession] = useState<Session>()
  const [error,setError] = useState('')
  const [busy,setBusy] = useState(false)

  const [users,setUsers]=useState(false)
  async function enter(data:FormData) {
    setBusy(true)
    setError('')
    try {
      setSession(import.meta.env.DEV
        ? await local('login','',{user:String(data.get('user')).trim().toLowerCase(),password:data.get('password')})
        : sessionFor(String(data.get('token')).trim()))
    } catch(e) { setError(import.meta.env.DEV ? (e as Error).message : 'Acceso no disponible.') }
    finally { setBusy(false) }
  }
  function logout(){
    if(session?.user) void local('logout',session.token).catch(()=>{})
    setUsers(false)
    setSession(undefined)
  }
  return <div className="zd-admin min-h-screen">
    <header><div className="flex flex-wrap items-center gap-3 mx-auto max-w-7xl">
      <img src="/Logo-ZonaD-Deportes.png" className="rounded-lg bg-white w-24" alt="ZonaD Deportes"/>
      <a href="/" className="ml-auto">Portal público</a>
      {session?.user && session.role==='SUPER_ADMIN' && <button onClick={()=>setUsers(!users)}>{users?'Torneos':'Usuarios'}</button>}
      {session && <button onClick={logout}>Salir</button>}
    </div></header>
    {session?.user && users ? <Users token={session.token} user={session.user}/> : session ? <Workspace session={session}/> :
      <main className="mx-auto max-w-lg p-5">
        <form className="zd-card grid gap-5 mt-12" onSubmit={e=>{e.preventDefault(); void enter(new FormData(e.currentTarget))}} >
          <div><small>{import.meta.env.DEV?'ACCESO LOCAL':'ACCESO RESTRINGIDO'}</small><h1>Administración</h1></div>
          {import.meta.env.DEV ? <>
            <label>Usuario<input name="user" autoComplete="username" autoCapitalize="none" required/></label>
            <label>Clave<input name="password" type="password" autoComplete="current-password" required/></label>
          </> : <label>Token de Firebase<input name="token" type="password" autoComplete="off" required/></label>}
          {error && <p role="alert">{error}</p>}
          <button disabled={busy} className="zd-primary">Entrar</button>
        </form>
      </main>}
  </div>
}

function Workspace({session}:{session:Session}) {
  const {role,token} = session
  const global = role === 'SUPER_ADMIN'
  const manage = global || role === 'ADMIN_TORNEO'
  const capture = manage || role === 'CAPTURISTA'
  const [tour,setTour] = useState(session.tournament)
  const [division,setDivision] = useState('')
  const [section,setSection] = useState('torneos')
  const [revision,refresh] = useState(0)
  const [rows,setRows] = useState<Row[]>([])
  const [cursor,setCursor] = useState('')
  const [more,setMore] = useState(false)
  const [busy,setBusy] = useState(false)
  const [error,setError] = useState('')
  const [notice,setNotice] = useState('')
  const [query,setQuery] = useState('')
  const [editor,setEditor] = useState<{action:string,row:Row}>()
  const {title,scope,fields,defaults} = resources[section]
  const single = !global && section === 'torneos'
  const base = 'torneos/'+encodeURIComponent(tour)
  const path = single ? base : scope === 0 ? section : base + (scope === 2 ? '/divisiones/'+encodeURIComponent(division) : '') + '/' + section
  const ready = (!scope || tour) && (scope !== 2 || division)
  const announcements = section==='anuncios'
  const allowed = Object.entries(resources).filter(([key,r])=>!(import.meta.env.DEV && key==='administradores') && (global || (r.scope || key==='torneos') && key!=='administradores' && (manage || !['datos-privados','anuncios'].includes(key))))

  function go(key:string) {
    setSection(key); setCursor(''); setRows([]); setQuery(''); setError(''); setNotice(''); setEditor(undefined); refresh(n=>n+1)
  }
  useEffect(()=>{
    if (!ready || announcements) return
    const controller = new AbortController()
    setBusy(true)
    setError('')
    request(token,path+(cursor?'?cursor='+encodeURIComponent(cursor):''),'GET',undefined,controller.signal)
      .then(data=>{
        if (controller.signal.aborted) return
        const batch:Row[] = single ? [data] : data
        setRows(prev=>cursor ? [...prev,...batch] : batch)
        setMore(batch.length===100)
      })
      .catch(e=>{if (!controller.signal.aborted) setError(e.message)})
      .finally(()=>{if (!controller.signal.aborted) setBusy(false)})
    return ()=>controller.abort()
  },[path,token,ready,single,cursor,revision,announcements])

  async function publish(e:FormEvent<HTMLFormElement>) {
    e.preventDefault()
    if (busy || !manage || !tour || (!global && tour!==session.tournament)) return
    const form = e.currentTarget
    const data = new FormData(form)
    const titulo = String(data.get('titulo') ?? '').trim()
    const mensaje = String(data.get('mensaje') ?? '').trim()
    setNotice('')
    if (!titulo || !mensaje || titulo.length>120 || mensaje.length>2000) {
      setError('Completa el título y el mensaje dentro de los límites indicados.')
      return
    }
    setBusy(true)
    setError('')
    try {
      await request(token,base+'/anuncios','POST',{titulo,mensaje})
      form.reset()
      setNotice('Anuncio «'+titulo+'» publicado en '+tour+'. Puedes escribir otro.')
    } catch (err) {
      setError(err instanceof Error && !(err instanceof TypeError || err instanceof SyntaxError)
        ? err.message : 'No se pudo confirmar la publicación. Comprueba el portal antes de volver a enviar.')
    } finally { setBusy(false) }
  }

  function open(action:string,row:Row={}) {
    setError(''); setNotice(''); setEditor({action,row})
  }
  const action = editor?.action
  const current:Row = editor?.row ?? {}
  const creation = action==='Crear' || action==='Anotar'
  const formFields:Field[] = action==='Resultado' ? score : action==='Reprogramar' ? schedule : action==='Anotar' ? events
    : action==='Editar' && section==='anotaciones' && current.totalPuntos!=null
      ? [...fields,['valorUnitario','Valor unitario','number'],['totalPuntos','Puntos totales','number']]
    : action==='Crear' || action==='Editar' ? fields : []
  async function submit(e:FormEvent<HTMLFormElement>) {
    e.preventDefault()
    if (!action || busy) return
    const data = new FormData(e.currentTarget)
    const body:Row = action==='Crear' ? {activo:true,...defaults} : {}
    if (creation) body.id = String(data.get('id')).trim()
    else if (current.version!=null) body.version=current.version
    for (const [key,,kind] of formFields) {
      const value = String(data.get(key)??'').trim()
      if (kind==='checkbox') body[key] = data.has(key)
      else if (value) body[key] = kind==='number' ? Number(value) : value
      else if (!creation && current[key]!=null) body[key]=null
    }
    const item = single ? path : path+'/'+encodeURIComponent(String(current.id))
    const urls:Record<string,[string,string]> = {
      Crear:[path,'POST'], Editar:[item,'PATCH'], 'Dar de baja':[item,'DELETE'],
      Publicar:[item+'/publicar','PATCH'], Resultado:[item+'/resultado','PUT'],
      Anotar:[item+'/anotaciones','PUT'], Reprogramar:[item+'/reprogramar','PATCH'],
      Reabrir:[item+'/reabrir','PATCH'], Cancelar:[item+'/cancelar','PATCH']
    }
    const [url,method] = urls[action]
    setBusy(true); setError('')
    try {
      await request(token,url,method,method==='DELETE'?undefined:body)
      go(section); setNotice('Cambios guardados en '+(body.id || current.id)+'.')
    } catch (err) { setError(err instanceof Error ? err.message : 'Error al guardar.') }
    finally {setBusy(false)}
  }
  const matches = rows.filter(row=>Object.values(row).join(' ').toLowerCase().includes(query.toLowerCase()))
  return <main className="mx-auto max-w-7xl p-4 md:p-8">
    <div className="flex flex-wrap gap-3 justify-between items-center mb-6">
      <div><small>ADMINISTRACIÓN · {role.replaceAll('_',' ')}</small><h1>{title}</h1></div>
      <div className="flex flex-wrap gap-2">
        <button disabled={busy} onClick={()=>go('torneos')}>{tour || 'Elegir torneo'}</button>
        {tour && <button disabled={busy} onClick={()=>go('divisiones')}>{division || 'Elegir división'}</button>}
      </div>
    </div>
    <div className="grid md:grid-cols-[13rem_minmax(0,1fr)] gap-5">
      <nav aria-label="Administración">
        <select className="md:hidden" aria-label="Sección" disabled={busy} value={section} onChange={e=>go(e.target.value)}>
          {allowed.map(([key,r])=><option key={key} value={key}>{r.title}</option>)}
        </select>
        <div className="hidden md:grid gap-1">
          {allowed.map(([key,r])=><button key={key} disabled={busy} aria-current={section===key?'page':undefined} onClick={()=>go(key)}>{r.title}</button>)}
        </div>
      </nav>
      <section className="zd-card min-w-0">
        {announcements && manage && tour ? <form className="grid gap-5" onSubmit={publish}>
          <div>
            <small>TORNEO · {tour}</small>
            <h2>Nuevo anuncio</h2>
            <p>Cada envío agrega un aviso al portal público. Evita incluir datos personales.</p>
          </div>
          <fieldset disabled={busy} className="grid gap-4">
            <label>Título (máximo 120 caracteres)
              <input name="titulo" required maxLength={120} placeholder="Ej. Cambio de sede"/>
            </label>
            <label>Mensaje (máximo 2000 caracteres)
              <textarea name="mensaje" required maxLength={2000} rows={6} placeholder="Indica qué cambia, cuándo y dónde."/>
            </label>
          </fieldset>
          {error && <p role="alert">{error}</p>}
          <p role="status">{busy?'Publicando…':notice}</p>
          <div className="grid gap-3 sm:flex">
            <button className="zd-primary" disabled={busy}>Publicar anuncio</button>
            {global && <button type="button" disabled={busy} onClick={()=>go('torneos')}>Cambiar torneo</button>}
          </div>
        </form> :
        !ready ? <button onClick={()=>go(tour?'divisiones':'torneos')}>Selecciona {tour?'una división':'un torneo'} para continuar</button> :
        editor ? <form onSubmit={submit}>
          <h2>{action} · {current.id || title}</h2>
          {section==='administradores' && <p>Este registro no cambia el acceso. Firebase determina los permisos del usuario.</p>}
          {action==='Publicar' && <p>El torneo será visible en el portal público.</p>}
          {action==='Reprogramar' && <p>Se borrará el marcador y se retirará la confirmación del resultado.</p>}
          {action==='Resultado' && <p>Guardar confirma el resultado y finaliza el partido.</p>}
          <fieldset disabled={busy} className="grid sm:grid-cols-2 gap-4 my-5">
            {creation && <label>{section==='datos-privados'?'ID de jugador':section==='administradores'?'UID de Firebase':'Identificador único'}
              <input name="id" required pattern="[A-Za-z0-9_\-]+" title="Letras, números, guion y guion bajo" autoFocus/></label>}
            {formFields.map(([key,label,kind='text',optional])=>{
              const value = creation ? (key==='cantidad' ? 1 : defaults?.[key]) : current[key]
              return <label key={key}>{label}{optional?' (opcional)':''}
                {Array.isArray(kind) ? <select name={key} defaultValue={String(value??'')} required>
                  <option value="">Seleccionar</option>{kind.map(v=><option key={v}>{v}</option>)}
                </select> : kind==='checkbox' ? <input type="checkbox" name={key} defaultChecked={value===true}/> :
                  <input name={key} type={kind} min={kind==='number'?0:undefined} required={!optional} defaultValue={String(value??'')}
                    placeholder={key.startsWith('fechaHora')?'2026-12-20T11:00:00-06:00':undefined}/>}
              </label>
            })}
          </fieldset>
          {error && <p role="alert">{error}</p>}
          <div className="flex flex-wrap gap-2">
            <button disabled={busy} className="zd-primary">{busy?'Guardando…':formFields.length?'Guardar':'Confirmar'}</button>
            <button type="button" disabled={busy} onClick={()=>{setEditor(undefined);setError('')}}>Volver</button>
          </div>
        </form> : <>
          <div className="flex flex-wrap gap-3 items-center">
            <input className="flex-1 min-w-36" type="search" placeholder="Buscar en registros cargados" aria-label="Buscar" value={query} onChange={e=>setQuery(e.target.value)}/>
            <button disabled={busy} onClick={()=>go(section)}>Actualizar</button>
            {manage && !single && <button className="zd-primary" disabled={busy} onClick={()=>open('Crear')}>+ Crear</button>}
          </div>
          <p role="status" className="my-4">{busy?'Cargando…':notice || (matches.length ? matches.length+' registros' : query?'Sin coincidencias':'Sin registros')}</p>
          {error && <p role="alert">{error}</p>}
          {matches.map(row=>{
            const id = String(row.id)
            const game = section==='partidos'
            const active = row.activo!==false
            const button = (label:string)=> <button disabled={busy} onClick={()=>open(label,row)}>{label}</button>
            return <article key={id}>
              <div><small>{id} · {!active?'BAJA':row.publicado?'PUBLICADO':row.estadoPartido || row.estadoTorneo || 'ACTIVO'}</small>
                <h2>{game ? [row.equipoLocalInscripcionId,row.marcadorLocal??'–',':',row.marcadorVisitante??'–',row.equipoVisitanteInscripcionId].join(' ')
                  : row.nombre || row.equipoId || row.jugadorId || row.rol || id}</h2>
                <p>{game ? 'Jornada '+row.jornada+' · '+row.fechaHoraInicio+' · '+row.sedeId :
                  [row.deporteId,row.categoriaId,row.rama,row.grupoId,row.inscripcionId,row.partidoId,row.tipoAnotacion,row.cantidad,row.municipio].filter(Boolean).join(' · ')}</p>
              </div>
              {active && <div className="flex flex-wrap gap-2">
                {section==='torneos' && <button className="zd-primary" disabled={busy} onClick={()=>{setTour(id);setDivision('');go('divisiones')}}>Divisiones</button>}
                {section==='divisiones' && <button className="zd-primary" disabled={busy} onClick={()=>{setDivision(id);go('partidos')}}>Partidos</button>}
                {section==='torneos' && manage && !row.publicado && button('Publicar')}
                {section==='torneos' && manage && <button disabled={busy} onClick={()=>{setTour(id);setDivision('');go('anuncios')}}>Anuncios</button>}
                {game && capture && <>{button('Resultado')}{button('Anotar')}</>}
                {game && manage && <>{button('Reprogramar')}{row.resultadoConfirmado && button('Reabrir')}{button('Cancelar')}</>}
                {manage && <>{button('Editar')}{button('Dar de baja')}</>}
              </div>}
            </article>
          })}
          {more && rows.length>0 && <button disabled={busy} onClick={()=>setCursor(String(rows.at(-1)?.id))}>Cargar más</button>}
        </>}
      </section>
    </div>
  </main>
}
