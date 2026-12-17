import {localVisits} from './dev/visits.mjs'
import {defineConfig} from 'vite'
import react from '@vitejs/plugin-react'
import {localUsers} from './dev/users.mjs'
import {fileURLToPath} from 'node:url'
const entry = path => fileURLToPath(new URL(path,import.meta.url))
const apiPort=process.env.ZONAD_LOCAL_API_PORT==='18084'?18084:18080
const proxy={'/api/v1':{target:'http://127.0.0.1:'+apiPort,changeOrigin:true,
 configure(server){server.on('proxyReq', req=>req.removeHeader('origin'))}}}
export default defineConfig({
 publicDir:'assets',
 plugins:[react(),{name:'contador-local',apply:'serve',configureServer:localVisits},{
  name:'usuarios-locales',apply:'serve',configureServer:localUsers
 }],
 server:{host:'127.0.0.1',port:5187,strictPort:true,proxy,cors:false},
 preview:{host:'127.0.0.1',proxy},
 build:{rollupOptions:{input:{public:entry('./index.html'),admin:entry('./admin/index.html')}}}
})


