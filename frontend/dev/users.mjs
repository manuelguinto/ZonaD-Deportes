import {randomUUID} from 'node:crypto'

const db = 'http://127.0.0.1:18081/v1/projects/demo-zonad-audit/databases/(default)/documents/'
const auth = 'http://127.0.0.1:19099/identitytoolkit.googleapis.com/v1/accounts:'
const sessions = new Map()
const roles = ['SUPER_ADMIN','ADMIN_TORNEO','CAPTURISTA','CONSULTA_ADMIN']
class Failure extends Error {
  constructor(status,message){super(message); this.status=status}
}
async function call(url,body,method,owner=true) {
  const res=await fetch(url,{method:method || (body?'POST':'GET'),redirect:'error',
    headers:{'Content-Type':'application/json',...(owner?{Authorization:'Bearer owner'}:{})},
    body:JSON.stringify(body),signal:AbortSignal.timeout(10000)})
  if(!res.ok) {
    if(res.status===404) return null
    if(res.status===400 && !owner) throw new Failure(401,'Usuario o clave incorrectos.')
    throw Error('Emulador no disponible')
  }
  return res.json()
}
const account=(action,data,owner=true)=>call(auth+action+'?key=demo',data,'POST',owner)
const email=user=>user+'@usuarios.invalid'
const decode=doc=>Object.fromEntries(Object.entries(doc.fields).map(([k,v])=>[k,v.stringValue ?? v.booleanValue]))
async function list(collection,project){
  const rows=[]
  let page=''
  do {
    const result=await call(db+collection+'?pageSize=100&pageToken='+encodeURIComponent(page))
    for(const doc of result.documents||[]) {
      const id=doc.name.split('/').pop()
      const fields=decode(doc)
      if(project){rows.push(project(fields,id));continue}
      const {name,role,tournament,active,nombre}=fields
      rows.push(collection==='usuarios'?{user:id,name,role,tournament,active}:{id,name:nombre||id})
    }
    page=result.nextPageToken
  } while(page)
  return rows
}
const valid=user=>typeof user==='string' && /^[a-z0-9][a-z0-9._-]{2,39}$/.test(user)
async function save({user,name,password,role,tournament,active,edit},actor){
  if(!valid(user)||typeof name!=='string'||!name.trim()||name.length>80||!roles.includes(role)
    ||typeof active!=='boolean'||typeof password!=='string'||password.length>128||((!edit||password)&&password.length<8))
    throw new Failure(400,'Revisa los datos y usa una clave de 8 a 128 caracteres.')
  if(user===actor) throw new Failure(403,'Tu propia cuenta está protegida.')
  if(role==='SUPER_ADMIN') tournament=''
  else if(!(await list('torneos')).some(t=>t.id===tournament)) throw new Failure(400,'Selecciona un torneo válido.')
  const path=db+'usuarios/'+user
  const old=await call(path)
  if(!!old!==!!edit) throw new Failure(409,old?'El usuario ya existe.':'Usuario inexistente.')
  const uid=old?decode(old).uid:(await account('signUp',{email:email(user),password},false)).localId
  const profile={uid,name:name.trim(),role,tournament,active}
  const fields=Object.fromEntries(Object.entries(profile).map(([k,v])=>[k,typeof v==='boolean'?{booleanValue:v}:{stringValue:v}]))
  try {
    await account('update',{localId:uid,...(password?{password}:{}),disableUser:!active,
      customAttributes:JSON.stringify({role,torneoId:tournament})})
    await call(path,{fields},'PATCH')
  } catch(error) {
    if(!old) await account('delete',{localId:uid})
    throw error
  }
}
export async function seedUsers(){
  await save({user:'admin',name:'Administración local',password:'ZonaLocal26!',role:'SUPER_ADMIN',active:true})
}
async function login({user,password}){
  const denied=new Failure(401,'Usuario o clave incorrectos.')
  if(!valid(user)||typeof password!=='string'||!password) throw denied
  const doc=await call(db+'usuarios/'+user)
  if(!doc) throw denied
  const {uid,role,tournament,active}=decode(doc)
  if(!active) throw denied
  const result=await account('signInWithPassword',{email:email(user),password,returnSecureToken:true},false)
  if(result.localId!==uid) throw denied
  const claims=JSON.parse(Buffer.from(result.idToken.split('.')[1],'base64url'))
  if(claims.role!==role||claims.torneoId!==tournament) throw denied
  const token=randomUUID()
  sessions.set(token,{user,role,tournament,jwt:result.idToken,expires:claims.exp*1000,version:doc.updateTime})
  return {token,role,tournament,user}
}
async function current(key){
  const s=sessions.get(key)
  if(!s||s.expires<=Date.now()||(await call(db+'usuarios/'+s.user))?.updateTime!==s.version){
    sessions.delete(key)
    throw new Failure(401,'Sesión caducada. Vuelve a entrar.')
  }
  return s
}
// Solo nombres de equipos y sedes vinculados a la división de la sesión.
async function divisionLabels(actor,division){
  const validId=id=>typeof id==='string'&&id.length>0&&!/[\\/]/.test(id)&&id!=='.'&&id!=='..'
  if(!validId(actor.tournament)||!validId(division))throw new Failure(403,'División inválida.')
  const path='torneos/'+encodeURIComponent(actor.tournament)+'/divisiones/'+encodeURIComponent(division)
  const doc=await call(db+path)
  if(!doc||decode(doc).activo===false)throw new Failure(404,'Categoría no disponible.')
  async function labels(source,field,catalog){
    const references=new Set(await list(path+'/'+source,row=>row.activo!==false&&row[field]))
    const names=[]
    for(const id of references){
      if(!validId(id))continue
      const item=await call(db+catalog+'/'+encodeURIComponent(id))
      if(item)names.push({id,nombre:decode(item).nombre})
    }
    return names
  }
  return {equipos:await labels('inscripciones','equipoId','equipos'),sedes:await labels('partidos','sedeId','sedes')}
}
export function localUsers(vite){
  vite.middlewares.use(async(req,res,next)=>{
    const local=req.url.startsWith('/__local/')
    if(!local&&!req.url.startsWith('/api/v1/admin/')) return next()
    const key=req.headers.authorization?.replace(/^Bearer /,'')
    res.setHeader('Cache-Control','no-store')
    try {
      if(!local){
        req.headers.authorization='Bearer '+(await current(key)).jwt
        return next()
      }
      res.setHeader('Content-Type','application/json')
      const host=req.headers.host
      if(!['127.0.0.1:5187','localhost:5187'].includes(host)||req.headers.origin!=='http://'+host
        ||req.method!=='POST'||req.headers['content-type']!=='application/json') throw new Failure(403,'Origen inválido.')
      let raw=''
      req.setEncoding('utf8')
      for await(const part of req){raw+=part;if(raw.length>4096) throw new Failure(413,'Solicitud demasiado grande.')}
      const data=JSON.parse(raw)
      if(req.url==='/__local/login') return res.end(JSON.stringify(await login(data)))
      if(req.url==='/__local/logout'){sessions.delete(key);return res.end('{}')}
      const actor=await current(key)
      if(req.url==='/__local/labels')return res.end(JSON.stringify(await divisionLabels(actor,data.division)))
      if(actor.role!=='SUPER_ADMIN') throw new Failure(403,'Acceso restringido.')
      if(req.url==='/__local/save') await save(data,actor.user)
      else if(req.url!=='/__local/users') throw new Failure(404,'Ruta desconocida.')
      res.end(JSON.stringify({users:await list('usuarios'),tournaments:await list('torneos')}))
    } catch(e){
      res.statusCode=e.status||503
      res.end(JSON.stringify({message:e.status?e.message:'Comprueba que los emuladores estén activos.'}))
    }
  })
}
