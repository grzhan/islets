// Optional. Re-render the 3D catalog covers from the running browser viewer.
// Requires Playwright and Chromium. Run build-pages.cjs before this script.
const assert = require('node:assert/strict')
const fs = require('node:fs')
const path = require('node:path')
const { pathToFileURL } = require('node:url')
const { chromium } = require('playwright')
const { library } = require('../showcase.cjs')

async function main() {
  const site = path.join(__dirname, '../../docs/site')
  const selected = process.argv.slice(2).map(Number)
  const browser = await chromium.launch({
    channel: process.env.BROWSER_CHANNEL || undefined,
    args: ['--enable-unsafe-swiftshader', '--use-angle=swiftshader']
  })
  try {
    const page = await browser.newPage({ viewport: { width: 720, height: 540 } })
    const client = await page.context().newCDPSession(page)
    for (const { id, title } of library.list) {
      if (selected.length && !selected.includes(id)) continue
      const url = pathToFileURL(path.join(site, 'scene.html'))
      url.searchParams.set('id', id)
      await page.goto(url.href)
      await page.addStyleTag({ content: `
        #stage {position:fixed;inset:0;height:100%;border-radius:0;z-index:10}
        #stage iframe {transition:none}
        #stage .tools,#backend {display:none}
      ` })
      await page.waitForSelector('#stage[aria-busy=false] iframe')
      await page.waitForFunction(() => {
        const state = document.querySelector('#stage iframe').contentWindow.renderState
        return state?.ok && state.size[0] === 720 && state.size[1] === 540
      })
      const errors = await page.frames()[1].evaluate(() => window.renderState.errors)
      assert.deepEqual(errors, [], title)
      const { data } = await client.send('Page.captureScreenshot', { format: 'webp', quality: 91 })
      const bytes = Buffer.from(data, 'base64')
      assert(bytes.length > 2000, 'Empty frame for ' + title)
      fs.writeFileSync(path.join(site, 'cards', id + '.webp'), bytes)
      console.log(id, title, bytes.length)
    }
  } finally {
    await browser.close()
  }
}
main().catch(e => { console.error(e); process.exitCode = 1 })
