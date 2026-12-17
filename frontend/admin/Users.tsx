import {useEffect,useState} from 'react'

export async function local(action:string,token='',data:unknown={}) {
  const res=await fetch((import.meta.env.DEV?'/__local/':'/api/v1/cuentas/')+action,{method:'POST',redirect:'error',
    headers:{'Content-Type':'application/json',...(token?{Authorization:'Bearer '+token}:{})},body:JSON.stringify(data)})
  const body=await res.json()
  if(!res.ok) throw new Error(body.message||'No se pudo completar la operación.')
  return body
}
const roles:Record<string,string>={CONSULTA_ADMIN:'Solo consulta',CAPTURISTA:'Capturista',ADMIN_TORNEO:'Administrador de torneo',SUPER_ADMIN:'Administrador general'}
type User={user:string,name:string,role:string,tournament:string,active:boolean}
type Directory={users:User[],tournaments:{id:string,name:string}[]}
const empty:User={user:'',name:'',role:'CONSULTA_ADMIN',tournament:'',active:true}

export function Users({token,user}:{token:string,user:string}){
  const [directory,setDirectory]=useState<Directory>({users:[],tournaments:[]})
  const [editing,setEditing]=useState(empty)
  const [role,setRole]=useState(empty.role)
  const [busy,setBusy]=useState(true)
  const [error,setError]=useState('')
  const [notice,setNotice]=useState('')
  function select(row:User){
    setEditing(row)
    setRole(row.role)
    setNotice('')
    setError('')
  }
  useEffect(()=>{
    local('users',token).then(setDirectory).catch(e=>setError(e.message)).finally(()=>setBusy(false))
  },[token])
  return <main className="max-w-6xl mx-auto p-5 grid gap-5">
    <div><small>{import.meta.env.DEV?'ADMINISTRACIÓN LOCAL':'ADMINISTRACIÓN'}</small><h1>Usuarios</h1>
      <p>{import.meta.env.DEV?'Usa solo cuentas ficticias. Al cerrar los emuladores se pierden los cambios.':'Las claves nuevas son temporales. Cada usuario deberá cambiarlas al entrar.'}</p></div>
    <div className="grid md:grid-cols-2 gap-5 items-start">
      <section className="zd-card grid gap-4">
        <div className="flex justify-between items-center"><h2>Cuentas ({directory.users.length})</h2>
          <button disabled={busy} onClick={()=>select(empty)}>Nuevo usuario</button></div>
        {directory.users.map(row=><div className="border-t pt-4 flex gap-3 justify-between items-center" key={row.user}>
          <div><strong>{row.name}</strong> · {row.user}
            <p>{roles[row.role]} · {row.active?'Activo':'Inactivo'}</p>
            {row.tournament && <p>{directory.tournaments.find(t=>t.id===row.tournament)?.name}</p>}</div>
          {row.user===user?<small>TÚ</small>:<button disabled={busy} onClick={()=>select(row)}>Editar</button>}
        </div>)}
      </section>
      <form className="zd-card" key={editing.user} onSubmit={async e=>{
        e.preventDefault()
        const form=e.currentTarget
        const data=Object.fromEntries(new FormData(form))
        setBusy(true);setError('');setNotice('')
        try {
          setDirectory(await local('save',token,{...data,user:String(data.user).trim().toLowerCase(),edit:!!editing.user,active:data.active==='on'}))
          form.reset()
          select(empty)
          setNotice('Se guardó la cuenta de '+data.user+'.')
        }catch(e){setError((e as Error).message)}
        finally{setBusy(false)}
      }}>
        <fieldset disabled={busy} className="grid gap-4">
          <h2>{editing.user?'Editar usuario':'Nuevo usuario'}</h2>
          <label>Nombre completo<input required name="name" maxLength={80} defaultValue={editing.name}/></label>
          <label>Usuario<input required name="user" autoComplete="off" pattern="[a-zA-Z0-9][a-zA-Z0-9._\-]{2,39}" placeholder="Ej. ana.lopez" readOnly={!!editing.user} defaultValue={editing.user}/></label>
          <label>{editing.user?'Nueva clave (dejar vacía para conservar)':'Clave'}<input name="password" type="password" autoComplete="new-password" minLength={import.meta.env.DEV?8:12} maxLength={128} placeholder={import.meta.env.DEV?'Mínimo 8 caracteres':'Mínimo 12 caracteres'} required={!editing.user}/></label>
          <label>Perfil<select name="role" value={role} onChange={e=>setRole(e.target.value)}>
            {Object.entries(roles).map(([id,title])=><option key={id} value={id}>{title}</option>)}</select></label>
          {role==='SUPER_ADMIN'?<p>Puede gestionar todas las cuentas y torneos.</p>:
            <label>Torneo<select required name="tournament" defaultValue={editing.tournament}>
              <option value="">Selecciona un torneo</option>
              {directory.tournaments.map(t=><option key={t.id} value={t.id}>{t.name}</option>)}</select></label>}
          <label style={{display:'flex',alignItems:'center'}}><input name="active" type="checkbox" defaultChecked={editing.active}/>Cuenta activa</label>
          {error && <p role="alert">{error}</p>}
          {notice && <p role="status">{notice}</p>}
          <button className="zd-primary">{editing.user?'Guardar cambios':'Crear usuario'}</button>
          {editing.user && <button type="button" onClick={()=>select(empty)}>Cancelar</button>}
        </fieldset>
      </form>
    </div>
  </main>
}
