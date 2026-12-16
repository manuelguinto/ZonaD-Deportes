import assert from 'node:assert/strict'
import {readFileSync} from 'node:fs'

const host = 'https://zonad-deportes.web.app'
for (const path of ['/', '/admin/']) {
  const response = await fetch(host + path)
  assert.equal(response.status, 200, path)
  const html = await response.text()
  const local = readFileSync(new URL('../../frontend/dist'+path+'index.html', import.meta.url),'utf8')
  assert.equal(html.trim(),local.trim())
  for (const [,asset] of html.matchAll(/(?:href|src)="(\/assets\/[^"]+)"/g)) {
    const file = await fetch(host+asset)
    assert.equal(file.status,200,asset)
    assert(!file.headers.get('content-type').includes('text/html'))
  }
  console.log(path,'OK')
}
const api = host+'/api/v1/'
const admin = await fetch(api+'admin/torneos',{redirect:'manual'})
console.log('admin',admin.status)
assert([401,403].includes(admin.status))
async function rows(path) {
  const response = await fetch(api+'public/'+path+'?limite=500')
  assert.equal(response.status,200,path)
  const json=await response.json()
  assert(json.success && Array.isArray(json.data))
  return json.data
}
const id='municipales-2026'
assert((await rows('torneos')).some(t=>t.id===id))
const base='torneos/'+id+'/divisiones'
const divisions=await rows(base)
assert.equal(divisions.length,26)
const totals={FUTBOL:0,BASQUETBOL:0}
for (const d of divisions) {
  const games=await rows(base+'/'+encodeURIComponent(d.id)+'/partidos')
  totals[d.deporteId]+=games.length
}
console.log(totals)
assert.deepEqual(totals,{FUTBOL:185,BASQUETBOL:201})
