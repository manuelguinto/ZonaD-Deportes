import {DatabaseSync} from 'node:sqlite'
import {fileURLToPath} from 'node:url'
import {createHash} from 'node:crypto'

const uuid=/^[a-f0-9]{8}-(?:[a-f0-9]{4}-){3}[a-f0-9]{12}$/
const digest=id=>createHash('sha256').update(id).digest('hex')

export function localVisits(server){
  const db=new DatabaseSync(fileURLToPath(new URL('../../management/local-backup/visitas.sqlite',import.meta.url)))
  server.httpServer?.once('close',()=>db.close())
  db.exec('CREATE TABLE IF NOT EXISTS visitors (number INTEGER PRIMARY KEY, key TEXT UNIQUE NOT NULL); CREATE TABLE IF NOT EXISTS visits (key TEXT PRIMARY KEY)')
  const add=db.prepare('INSERT OR IGNORE INTO visitors(key) VALUES(?)')
  const visit=db.prepare('INSERT OR IGNORE INTO visits(key) VALUES(?)')
  const totals=db.prepare('SELECT number, (SELECT count(*) FROM visitors) AS visitors, (SELECT count(*) FROM visits) AS visits FROM visitors WHERE key=?')
  server.middlewares.use('/__visits',(req,res)=>{
    const host=req.headers.host
    if(!['127.0.0.1:5187','localhost:5187'].includes(host)||req.method!=='POST'||req.headers.origin!=='http://'+host)
      return res.writeHead(403).end()
    const browser=req.headers['x-browser'],session=req.headers['x-visit']
    if(!uuid.test(browser)||!uuid.test(session))return res.writeHead(400).end()
    const key=digest(browser)
    add.run(key)
    visit.run(digest(browser+session))
    res.writeHead(200,{'Content-Type':'application/json','Cache-Control':'no-store'}).end(JSON.stringify(totals.get(key)))
  })
}
