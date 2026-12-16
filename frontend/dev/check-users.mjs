import assert from 'node:assert/strict'
const base='http://127.0.0.1:5187'
async function run(path,key,data,status=200){
 const r=await fetch(base+path,{method:data?'POST':'GET',headers:{Origin:base,Authorization:'Bearer '+key,'Content-Type':'application/json'},body:JSON.stringify(data)})
 console.log(path,r.status)
 assert.equal(r.status,status)
 return r.json()
}
const login='/__local/login',save='/__local/save',users='/__local/users',api='/api/v1/admin/torneos'
const admin=(await run(login,'',{user:'admin',password:'ZonaLocal26!'})).token
const dir=await run(users,admin,{})
console.log(dir.tournaments.length)
await run(api,admin)
const u={user:'prueba'+Date.now(),name:'Prueba local',password:crypto.randomUUID(),role:'CONSULTA_ADMIN',tournament:'cimientos-2026',active:true}
await run(save,admin,u)
await run(login,'',{...u,password:'incorrecta'},401)
const k=(await run(login,'',u)).token
await run(users,k,{},403)
await run(api+'/cimientos-2026',k)
await run(api+'/otro',k,undefined,403)
await run(save,admin,{...u,edit:true,password:'',active:false})
await run(api+'/cimientos-2026',k,undefined,401)
await run(login,'',u,401)
const password=crypto.randomUUID()
await run(save,admin,{...u,edit:true,password,role:'CAPTURISTA'})
const changed=await run(login,'',{user:u.user,password})
assert.equal(changed.role,'CAPTURISTA')
await run(login,'',u,401)
await run(save,admin,{...u,edit:true,password:'',active:false})
await run('/__local/logout',admin,{})
await run(users,admin,{},401)
