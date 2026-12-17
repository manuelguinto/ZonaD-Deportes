import {Guide} from './Guide'
import {Users,local} from './Users'
import { useState } from 'react'
import './admin.css'

type Session = { user?:string, token: string, role: string, tournament: string }
export default function Admin() {
  const [session,setSession] = useState<Session>()
  const [error,setError] = useState('')
  const [busy,setBusy] = useState(false)

  const [temporary,setTemporary]=useState<{user:string,password:string}>()
  const [users,setUsers]=useState(false)

  async function enter(data:FormData) {
    setBusy(true)
    setError('')
    try {
      const login=temporary??{user:String(data.get('user')).trim().toLowerCase(),password:String(data.get('password'))}
      const replacement=temporary?String(data.get('replacement')):undefined
      if(temporary&&replacement!==data.get('confirm'))throw Error('Las claves no coinciden.')
      const result=await local('login','',{...login,replacement})
      if(result.changeRequired){setTemporary(login);return}
      setTemporary(undefined)
      setSession(result)
    } catch(e) { setError(e instanceof TypeError?'No se pudo conectar al servicio.':(e as Error).message) }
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
    {session?.user && users ? <Users token={session.token} user={session.user}/> : session ? <Guide session={session}/> :
      <main className="mx-auto max-w-lg p-5">
        <form className="zd-card grid gap-5 mt-12" onSubmit={e=>{e.preventDefault(); void enter(new FormData(e.currentTarget))}} >
          <div><small>{import.meta.env.DEV?'ACCESO LOCAL':'ACCESO RESTRINGIDO'}</small><h1>Administración</h1></div>
          {temporary?<div className="grid gap-4">
            <p>Hola, {temporary.user}. Cambia tu clave temporal para entrar.</p>
            <label>Nueva clave<input type="password" name="replacement" minLength={12} maxLength={128} autoComplete="new-password" required placeholder="Mínimo 12 caracteres"/></label>
            <label>Confirma la nueva clave<input type="password" name="confirm" minLength={12} maxLength={128} autoComplete="new-password" required/></label>
            <button type="button" disabled={busy} onClick={()=>{setTemporary(undefined);setError('')}}>Volver</button>
          </div>:<>
            <label>Usuario<input name="user" autoComplete="username" autoCapitalize="none" required maxLength={40}/></label>
            <label>Clave<input name="password" type="password" autoComplete="current-password" maxLength={128} required/></label>
          </>}
          {error && <p role="alert">{error}</p>}
          <button disabled={busy} className="zd-primary">{temporary?'Guardar clave y entrar':'Entrar'}</button>
        </form>
      </main>}
  </div>
}



