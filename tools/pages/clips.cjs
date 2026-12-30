// Optional. Capture actual scene frames for hover previews and devices without
// WebGL. Run after build-pages.cjs. Needs Playwright, Chromium and FFmpeg/x264.
const fs = require('node:fs')
const path = require('node:path')
const assert = require('node:assert/strict')
const { pathToFileURL } = require('node:url')
const { execFileSync } = require('node:child_process')
const { chromium } = require('playwright')
const { library } = require('../showcase.cjs')

const out = path.join(__dirname, '../../docs/site')
const fps = 24, duration = 4, count = fps * duration

// Use a fixed timestep in the isolated WebGL frame. Read back the real canvas
// immediately after render, before the browser exchanges the drawing buffer.
async function prepare() {
  if (renderState.backend !== 'webgl2') throw Error('Capture requires WebGL 2')
  updateState({ active: false })
  await new Promise(resolve => requestAnimationFrame(() => requestAnimationFrame(resolve)))
  let pending
  window.requestAnimationFrame = render => { pending = render; return 1 }
  updateState({ active: true, frozen: false })
  const canvas = document.querySelector('canvas')
  const start = renderState.ms
  let last = 0
  window.capture = (i, n, fps) => {
    const id = window.CONFIG.id
    const arc = Math.sin(i / n * Math.PI * 2)
    const turn = arc - last
    const amplitude = {
      37: .044, 74: .038, 75: .026, 82: .12, 109: .17, 110: .027,
      111: .10, 112: .079, 113: .11, 114: .14, 115: .095, 116: .13, 117: .12, 118: .088
    }
    if (id === 36) updateState({ fraction: .68 + .30 * arc })
    else interact(1, turn * amplitude[id], 0)
    if (i === 13 && [74, 75, 82, 109, 110, 111, 112, 113, 117].includes(id)) {
      interact(0, .5, .43)
      if (id === 109) updateState({ growth: 4, water: 100 })
    }
    last = arc
    const before = renderState.frames
    window.redrawScene()
    pending(start + (i + 1) * 1000 / fps)
    if (renderState.frames !== before + 1) throw Error(JSON.stringify(renderState))
    return canvas.toDataURL('image/jpeg', .96).split(',')[1]
  }
}

async function main() {
  const selected = process.argv.slice(2).map(Number)
  const browser = await chromium.launch({
    channel: process.env.BROWSER_CHANNEL || undefined,
    args: ['--enable-unsafe-swiftshader', '--use-angle=swiftshader', '--disable-features=WebGPU']
  })
  try {
    const page = await browser.newPage({ viewport: { width: 480, height: 360 } })
    fs.mkdirSync(path.join(out, 'clips'), { recursive: true })
    for (const { id, title } of library.list) {
      if (selected.length && !selected.includes(id)) continue
      const url = pathToFileURL(path.join(out, 'scene.html'))
      url.searchParams.set('id', id)
      await page.goto(url.href)
      await page.addStyleTag({ content: 'main #stage, #stage.wide {position:fixed;inset:0;height:100%;z-index:10}' })
      await page.waitForSelector('#stage[aria-busy=false] iframe')
      const frame = page.frames()[1]
      await frame.evaluate(prepare)
      assert.deepEqual(await frame.evaluate(() => renderState.size), [480, 360])
      const frames = []
      for (let i = 0; i < count; i++) {
        const jpg = await frame.evaluate(args => window.capture(...args), [i, count, fps])
        frames.push(Buffer.from(jpg, 'base64'))
      }
      assert(!frames[0].equals(frames[count / 4]), 'Stationary clip ' + title)
      const file = path.join(out, 'clips', id + '.mp4')
      execFileSync(process.env.FFMPEG || 'ffmpeg', [
        '-loglevel', 'error', '-f', 'image2pipe', '-framerate', String(fps), '-c:v', 'mjpeg', '-i', '-',
        '-an', '-c:v', 'libx264', '-crf', '21', '-preset', 'medium', '-pix_fmt', 'yuv420p',
        '-movflags', '+faststart', '-y', file
      ], { input: Buffer.concat(frames) })
      console.log(id, title, fs.statSync(file).size)
    }
  } finally {
    await browser.close()
  }
}

main().catch(e => { console.error(e); process.exitCode = 1 })
