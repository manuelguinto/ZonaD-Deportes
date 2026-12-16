import {spawn} from 'node:child_process'
import {createHash} from 'node:crypto'
import {once} from 'node:events'
import {readFileSync, accessSync} from 'node:fs'
import {seedUsers} from './users.mjs'
import {createServer as probe} from 'node:net'
import {fileURLToPath} from 'node:url'
import {startAuth, token} from '../../services/scripts/phase2-auth.mjs'
import {seed} from './seed.mjs'

const host = '127.0.0.1'
const project = 'demo-zonad-audit'
const local = path => fileURLToPath(new URL('../../' + path, import.meta.url))
const db = local('management/local-backup/firestore.jar')
const api = local('services/target/zonad-deportes-services-1.0.0.jar')
const children = new Set()
let auth

// No heredar credenciales, opciones de JVM ni configuración externa de Spring.
const env = Object.fromEntries(Object.entries(process.env).filter(([key]) =>
  /^(PATH|JAVA_HOME|SYSTEMROOT|WINDIR|TEMP|TMP|TMPDIR|LANG|LC_ALL)$/i.test(key)))
Object.assign(env, {
  GCLOUD_PROJECT: project, GOOGLE_CLOUD_PROJECT: project,
  FIRESTORE_EMULATOR_HOST: host + ':18081', FIREBASE_AUTH_EMULATOR_HOST: host + ':19099',
  ZONAD_SECURITY_EMULATOR: 'false', SPRING_PROFILES_ACTIVE: 'test', PORT: '18080'
})

function cleanup() {

  auth?.close()
  for (const child of [...children].reverse()) child.kill()
}
process.on('exit', cleanup)
for (const signal of ['SIGINT', 'SIGTERM', 'SIGHUP']) process.on(signal, () => process.exit(0))
if (process.connected) process.on('disconnect', () => process.exit(0))

function fail(message) {
  console.error('Demo local detenida. ' + message)
  process.exit(1)
}

async function launch(name, jar, args, ready) {
  const child = spawn('java', ['-jar', jar, ...args], {
    cwd: local('services/'), windowsHide: true, env, stdio: ['ignore', 'pipe', 'pipe']
  })
  children.add(child)
  child.once('error', () => fail('No se pudo iniciar ' + name))
  child.once('exit', code => {
    children.delete(child)
    fail(name + ' terminó con código ' + code)
  })
  await new Promise(resolve => {
    const timer = setTimeout(() => fail('Tiempo agotado para ' + name), 240000)
    for (const stream of [child.stdout, child.stderr]) {
      let tail = ''
      stream.setEncoding('utf8')
      stream.on('data', chunk => {
        tail += chunk
        if (tail.includes(ready)) {
          clearTimeout(timer)
          resolve()
        }
        tail = tail.slice(-ready.length)
      })
    }
  })
}

async function main() {
  accessSync(api)
  const digest = createHash('sha256').update(readFileSync(db)).digest('hex')
  if (digest !== '9b6498b7f62714d67f48f59b3818883cd682dbcd46b9f59511de81c97bb5166c')
    throw Error('SHA-256 de Firestore incorrecto')
  for (const port of [18080, 18081, 19099]) {
    const socket = probe().listen(port, host)
    await once(socket, 'listening')
    await new Promise(resolve => socket.close(resolve))
  }
  auth = await startAuth(project)
  const admin = await token('SUPER_ADMIN')
  await launch('Firestore', db, ['--host', host, '--port', '18081', '--project_id', project],
    'Dev App Server is now running')
  await launch('API', api, ['--server.address=' + host, '--server.port=18080',
    '--spring.profiles.active=test', '--zonad.security.emulator=false'],
    'Started ZonaDDeportesApplication')
  await seed(admin)

  await seedUsers()
  console.log('Demo local lista en 127.0.0.1:18080. Ctrl+C cierra la API y los emuladores.')
}

main().catch(error => fail(error.code || error.message))

