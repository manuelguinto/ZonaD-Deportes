import {createRequire} from 'node:module'
import {homedir} from 'node:os'
import assert from 'node:assert/strict'

const require=createRequire(import.meta.url)
const {chromium}=require(process.env.PLAYWRIGHT_PATH ||
  homedir()+'/.cache/codex-runtimes/codex-primary-runtime/dependencies/node/node_modules/playwright')
const origin='http://127.0.0.1:5187'
const src='/api/v1/public/torneos/demo/anuncios/imagenes/00000000-0000-4000-8000-000000000001'
const browser=await chromium.launch({channel:'msedge',headless:true})
try {
  const page=await browser.newPage({viewport:{width:320,height:800},serviceWorkers:'block'})
  page.setDefaultTimeout(4000)
  const poster=await page.screenshot({clip:{x:0,y:0,width:320,height:100}})
  const unexpected=[]
  page.on('pageerror',e=>unexpected.push(e.message))
  await page.route('**/*',route=>{
    const url=new URL(route.request().url())
    if(url.origin===origin){
      if(url.pathname==='/qa')return route.fulfill({contentType:'text/html',body:'<!doctype html><meta charset="utf-8"><main></main>'})
      if(url.pathname===src)return route.fulfill({contentType:'image/png',body:poster})
      if(!url.pathname.startsWith('/api/'))return route.continue()
    }
    unexpected.push(url.pathname)
    return route.abort()
  })
  await page.goto(origin+'/qa')
  const results=await page.evaluate(async src=>{
    window.$RefreshReg$=()=>{}
    window.$RefreshSig$=()=>x=>x
    const main=await (await fetch('/public/main.tsx')).text()
    const dep=async name=>(await import(main.split('"').find(x=>x.includes('/deps/'+name+'.js?')))).default
    const {createElement:h,useState}=await dep('react')
    const root=(await dep('react-dom_client')).createRoot(document.querySelector('main'))
    await import('/shared.css')
    await import('/public/portal.css')
    const {cleanNotice,editableMessage,NoticeBody,maxLength}=await import('/NoticeBody.tsx')
    const {noticeTemplates}=await import('/admin/noticeTemplates.ts')
    const {NoticeEditor}=await import('/admin/NoticeEditor.tsx')
    const checks={}
    const clean=x=>cleanNotice(x,'demo')
    const legacy='Jornada <final> & equipos\nSegunda línea'
    const draw=async message=>{
      const body=h(NoticeBody,{message,tour:'demo'})
      root.render(h('div',{},body,h('section',{className:'panel news'},h('article',{},body))))
      await new Promise(resolve=>requestAnimationFrame(()=>requestAnimationFrame(resolve)))
      return [...document.querySelectorAll('.notice-body')]
    }
    const [plain]=await draw(legacy)
    checks.legacy=plain.innerText===legacy&&!plain.children.length&&clean(editableMessage(legacy)).html.includes('<br>')
    const bad=clean('<script>void 0</script><iframe></iframe><object></object><embed><svg></svg><a href="javascript:void(0)" onclick="void 0">x</a><img src="https://example.invalid/a" alt="x"><img src="'+src+'"><img src="'+src.replace('/demo/','/otra/')+'" alt="x"><p style="position:fixed;display:none;margin:-4px;opacity:0;background:url(https://example.invalid/a);color:red">bien</p>')
    checks.filter=bad.removed&&bad.html==='<a>x</a><p style="color:red">bien</p>'
    const css='color:red;background-color:#fff;font-family:Arial;font-size:20px;font-weight:700;font-style:italic;text-align:center;text-decoration:underline;letter-spacing:1px;line-height:1.2;padding:8px;margin:2px;border:1px solid red;border-radius:6px;width:90%;max-width:100%;box-shadow:0 2px 6px black;display:flex;flex-direction:column;justify-content:center;align-items:center;gap:6px'
    checks.css=clean('<div style="'+css+'">x</div>').out.firstChild.getAttribute('style')===css
    checks.templates=new Set(noticeTemplates.map(t=>t.name)).size===8
    const example=noticeTemplates.find(t=>t.title==='Gran inauguración - Cimientos 2026')
    checks.event=['LXVI Juegos Municipales Deportivos y Culturales','18 de diciembre de 2026','4:30 p. m.','Cancha de básquetbol'].every(x=>example.html.includes(x))
    for(const {name,html} of noticeTemplates){
      const item=clean(html)
      const boxes=await draw(item.message)
      const heights=boxes.map(b=>b.offsetHeight)
      const heading=boxes.map(b=>getComputedStyle(b.querySelector('h2')))
      checks[name]=!item.removed&&clean(editableMessage(item.message)).html===item.html&&
        boxes[0].innerHTML===boxes[1].innerHTML&&heading.every(s=>s.color==='rgb(255, 255, 255)'&&s.fontSize==='26px')&&
        boxes.every(b=>b.scrollWidth<=b.clientWidth&&getComputedStyle(b.querySelector('section')).borderRadius==='16px'&&
          getComputedStyle(b.querySelector('div')).backgroundImage.includes('linear-gradient'))
      const compact=await draw(clean(html.replace(/>\s*\n\s*</g,'><')).message)
      checks['indent '+name]=compact.every((b,i)=>b.offsetHeight===heights[i])
    }
    const images=await draw(clean('<img src="'+src+'" alt="Cartel"><table><tbody><tr><td>'+'A'.repeat(100)+'</td></tr></tbody></table>').message)
    await Promise.all(images.map(b=>b.querySelector('img').decode()))
    checks.mobile=images.every(b=>b.scrollWidth<=b.clientWidth&&b.querySelector('img').width<=b.clientWidth)
    const previews=new Map()
    function Edit(){
      const [value,change]=useState('')
      return h(NoticeEditor,{tour:"demo",value,change,busy:false,upload:async()=>({src,blob:src}),onUploading:()=>{},onTitle:()=>{},maxLength,images:previews})
    }
    root.render(h(Edit))
    return checks
  },src)
  console.log(results)
  const button=name=>page.getByRole('button',{name,exact:true})
  await button('HTML').click()
  const code=page.getByLabel('Código HTML')
  await code.fill('<p style="color:red">Torneo</p>')
  await button('Editor visual').click()
  const editor=page.getByLabel('Mensaje',{exact:true})
  await editor.press('Control+End')
  await page.keyboard.type(' local')
  await button('HTML').click()
  assert.match(await code.inputValue(),/color: ?red.*Torneo local/)
  await button('Editor visual').click()
  await editor.press('Control+End')
  await button('Insertar imagen').click()
  const insert=page.locator('fieldset').getByRole('button',{name:'Insertar imagen'})
  await insert.click()
  await page.getByText('Añade un texto alternativo.').waitFor()
  await page.getByLabel('Texto alternativo').fill('Cartel')
  const file=page.locator('input[type=file]')
  await file.setInputFiles({name:'grande.png',mimeType:'image/png',buffer:Buffer.alloc(5*1024*1024+1)})
  await insert.click()
  await page.getByText(/hasta 5 MiB/).first().waitFor()
  await file.setInputFiles({name:'cartel.png',mimeType:'image/png',buffer:poster})
  await insert.click()
  await editor.locator('img[alt="Cartel"]').waitFor()
  await button('HTML').click()
  assert.ok((await code.inputValue()).includes(src))
  await page.setViewportSize({width:1280,height:800})
  await button('Editor visual').click()
  await editor.locator('img[alt="Cartel"]').waitFor()
  await button('Deshacer').click()
  await editor.locator('img').waitFor({state:'detached'})
  await button('Rehacer').click()
  await editor.locator('img[alt="Cartel"]').waitFor()
  assert.deepEqual(unexpected,[])
  assert.deepEqual(Object.keys(results).filter(k=>!results[k]),[])
  console.log('Edición HTML → visual → HTML correcta')
} finally {
  await browser.close()
}
