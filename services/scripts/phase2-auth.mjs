import {createRequire} from 'node:module'
import {join} from 'node:path'
import assert from 'node:assert/strict'
import {once} from 'node:events'

// Reuse the installed Firebase CLI Auth emulator without starting UI or a hub.
export async function startAuth(project) {
  assert.match(project,/^demo-/)
  const require=createRequire(import.meta.url)
  const root=process.env.FIREBASE_TOOLS_DIR || join(process.env.APPDATA,'npm/node_modules/firebase-tools')
  const {createApp}=require(join(root,'lib/emulator/auth/server.js'))
  const app=await createApp(project)
  const server=app.listen(19099,'127.0.0.1')
  await once(server,'listening')
  return server
}

export async function token(role,torneoId='audit',email=role.toLowerCase()+'@example.invalid') {
  async function account(action,body,admin=false){
    const r=await fetch('http://127.0.0.1:19099/identitytoolkit.googleapis.com/v1/accounts:'+action+'?key=demo',{
      method:'POST',redirect:'error',headers:{'Content-Type':'application/json',...(admin?{Authorization:'Bearer owner'}:{})},
      body:JSON.stringify(body)
    })
    assert.equal(r.status,200,action+' '+r.status)
    return r.json()
  }
  const login={email,password:crypto.randomUUID(),returnSecureToken:true}
  const {localId}=await account('signUp',login)
  await account('update',{localId,customAttributes:JSON.stringify({role,torneoId})},true)
  return (await account('signInWithPassword',login)).idToken
}
