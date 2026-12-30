// Browser regression check for the GitHub Pages site. The optional argument
// is the deployed project root (including the trailing slash).
const assert = require('node:assert/strict')
const path = require('node:path')
const { pathToFileURL } = require('node:url')
const { chromium } = require('playwright')
const url = process.argv[2] || pathToFileURL(path.join(__dirname, '../../docs/index.html')).href

async function check() {
  const browser = await chromium.launch({
    channel: process.env.BROWSER_CHANNEL || undefined,
    args: ['--enable-unsafe-swiftshader', '--use-angle=swiftshader']
  })
  try {
    const errors = []
    const page = await browser.newPage({ viewport: { width: 1336, height: 918 } })
    const click = selector => page.locator(selector).click()
    const count = () => page.locator('.tile').count()
    const search = value => page.fill('#q', value)
    const isClosed = () => page.waitForSelector('dialog[open]', { state: 'detached' })
    const bodyFits = () => page.evaluate(() => document.documentElement.scrollWidth <= document.documentElement.clientWidth)
    const parts = new Set()
    page.on('pageerror', e => errors.push(e.message))
    page.on('response', r => { if (r.status() >= 400) errors.push(r.status() + ' ' + r.url().slice(0, 160)) })
    page.on('request', r => { if (r.url().includes('/site/3d/')) parts.add(path.basename(r.url())) })
    await page.goto(url)
    const cards = await page.evaluate(() => islets.cards)
    const active = cards.filter(c => c.edition !== 'legacy')
    assert.equal(await count(), active.length)
    assert.equal(parts.size, 0, 'The home page must not preload 3D bundles')
    assert(await bodyFits())
    const invalid = await page.evaluate(async () => {
      const issues = []
      const q = document.getElementById('q')
      function find(value) {
        q.value = value
        q.dispatchEvent(new Event('input'))
      }
      // Always go through the same search input that a visitor uses.
      for (const item of islets.cards) {
        for (const query of [item.title, '#' + item.id]) {
          find(query)
          const results = document.querySelectorAll('.tile')
          if (results[0]?.dataset.id !== String(item.id)) issues.push('Search ' + query)
          if (query.startsWith('#') && results.length !== 1) issues.push('Duplicate ' + query)
        }
      }
      find('')
      const assets = new Set(islets.cards.flatMap(c => c.views?.flatMap(v => v.slice(1)) || []))
      const load = async src => {
        const image = new Image()
        image.src = './site/' + src
        try { await image.decode() } catch { issues.push(src) }
        if (image.naturalWidth < 100 || image.naturalHeight < 100) issues.push('Size ' + src)
      }
      const batch = Array.from(assets)
      while (batch.length) await Promise.all(batch.splice(0, 8).map(load))
      return { issues, total: assets.size }
    })
    assert.deepEqual(invalid.issues, [])
    console.log(cards.length, 'names and IDs searchable,', invalid.total, 'images decoded')

    await search('黄金价格')
    assert.equal(await count(), 1)
    await click('[data-id="105"]')
    await click('#actions button:last-child')
    await click('#appearance')
    assert.match(await page.locator('#viewport img').getAttribute('src'), /105-3-dark.webp$/)
    await page.keyboard.press('Escape')
    await isClosed()
    assert.equal(await count(), 1)
    assert.equal(await page.inputValue('#q'), '黄金价格')
    await click('#clear')
    for (const term of ['3D', '3d组件', '三维']) {
      await search(term)
      assert.equal(await count(), cards.filter(c => c.scene).length, term)
    }
    await search('AI')
    assert.equal(await count(), cards.filter(c => c.title.startsWith('AI')).length)
    await search('天气组件')
    assert.equal(await page.locator('.tile').first().getAttribute('data-id'), '101')
    await search('没有匹配的组件名称')
    assert(await page.isVisible('#empty'))
    await click('#empty [data-reset]')
    await click('#filter')
    await page.selectOption('#edition', 'all')
    assert.equal(await count(), cards.length)
    await page.selectOption('#edition', 'legacy')
    assert.equal(await count(), cards.length - active.length)
    await page.selectOption('#edition', 'preview')
    assert.equal(await count(), cards.filter(c => c.edition === 'preview').length)
    await page.selectOption('#edition', '')
    await page.selectOption('#format', '3D 卡片')
    assert.equal(await count(), 7)
    await page.selectOption('#format', '空间摆件')
    assert.equal(await count(), 8)
    await page.selectOption('#format', '')
    await page.selectOption('#order', 'id')
    assert.equal(await page.locator('.tile').first().getAttribute('data-id'), '1')
    await page.selectOption('#kind', 'offline')
    assert.equal(await count(), active.filter(c => ['离线', '联网可选'].includes(c.kind)).length)
    await click('#options [data-reset]')
    await click('#theme')
    assert(await page.isVisible('html.dark #gallery'))
    await click('#theme')
    for (const category of new Set(cards.map(c => c.category))) {
      await click('#cats [data-cat="' + category + '"]')
      assert.equal(await count(), active.filter(c => c.category === category).length)
    }
    await click('#cats [data-cat=all]')
    console.log('Filters, ordering, themes and search restoration OK')

    const previews = await page.evaluate(async () => {
      const problems = []
      const all = document.querySelector('#edition')
      all.value = 'all'
      all.dispatchEvent(new Event('change', { bubbles: true }))
      const format = document.querySelector('#format')
      format.value = '平面组件'
      format.dispatchEvent(new Event('change', { bubbles: true }))
      const detail = document.querySelector('#detail')
      const flat = Array.from(document.querySelectorAll('.tile'))
      flat[0].click()
      for (const btn of flat) {
        const item = islets.cards.find(c => c.id === Number(btn.dataset.id))
        if (!detail.open || document.getElementById('title').textContent !== item.title) problems.push(item.title)
        if (item.demo) {
          if (!detail.querySelector('.demo-art')) problems.push('No demo for ' + item.id)
        } else {
          const img = detail.querySelector('#viewport img')
          if (!img || img.getAttribute('src') !== './site/' + item.views[0][1]) problems.push('Preview ' + item.id)
          if (item.views.length > 1) {
            for (const [i, btn] of detail.querySelectorAll('#actions button').entries()) {
              btn.click()
              if (img.getAttribute('src') !== './site/' + item.views[i][1]) problems.push('Variant ' + item.id)
            }
          }
        }
        document.getElementById('next').click()
      }
      return problems
    })
    assert.deepEqual(previews, [])
    console.log('Every flat card and sample variant opens')

    await click('#close')
    await isClosed()
    await click('.summary [data-reset]')
    await click('[data-id="103"]')
    const month = await page.getAttribute('#viewport', 'aria-label')
    await click('#actions [data-act=month2]')
    assert.notEqual(await page.getAttribute('#viewport', 'aria-label'), month)
    await click('#actions [data-act=month1]')
    assert.equal(await page.getAttribute('#viewport', 'aria-label'), month)
    await click('#close')
    await isClosed()
    await click('[data-id="104"]')
    await click('#actions [data-act=min5]')
    await click('#actions [data-act=toggle]')
    await page.waitForFunction(() => document.getElementById('viewport').ariaLabel?.includes('04:'))
    await click('#actions [data-act=toggle]')
    assert.match(await page.getAttribute('#viewport', 'aria-label'), /暂停/)
    await click('#close')
    await isClosed()
    await click('[data-id="119"]')
    await click('#actions [data-act=channel3]')
    await click('#actions [data-act=story0]')
    assert.match(await page.innerText('#viewport'), /不同角度/)
    await click('#close')
    await isClosed()
    await click('[data-id="121"]')
    await click('#actions [data-act=complete]')
    assert.match(await page.getAttribute('#viewport', 'aria-label'), /进行中 2，今日完成 8/)
    await page.goBack()
    await isClosed()
    console.log('All four local interactions OK')

    await page.goto(url + '#3d')
    await page.waitForFunction(() => document.querySelectorAll('.tile').length === 15)
    const ids = await page.locator('.tile').evaluateAll(nodes => nodes.map(n => Number(n.dataset.id)))
    const samples = await page.evaluate(async numbers => {
      const video = document.createElement('video')
      if (!video.canPlayType('video/mp4')) return []
      const broken = []
      for (const id of numbers) {
        const valid = await new Promise(resolve => {
          video.onloadeddata = () => resolve(video.videoWidth === 480 && video.videoHeight === 360 && video.duration === 4)
          video.onerror = () => resolve(false)
          video.src = './site/clips/' + id + '.mp4'
        })
        if (!valid) broken.push(id)
      }
      return broken
    }, ids)
    assert.deepEqual(samples, [])
    assert.equal(parts.size, 0)
    await click('.tile:first-child')
    for (const id of ids) {
      assert.equal(page.url().split('#')[1], 'widget-' + id)
      await page.waitForFunction(() => !document.querySelector('.loading'))
      assert(await page.isVisible('#viewport iframe'), 'No live frame for ' + id)
      const frame = page.frames().find(frame => frame.url() === 'about:srcdoc')
      const before = await frame.evaluate(() => window.renderState)
      assert(before.ok && !before.errors.length && before.frames > 0, 'No 3D frame for ' + id)
      const viewer = await frame.locator('canvas').boundingBox()
      await page.mouse.move(viewer.x + viewer.width * .45, viewer.y + viewer.height * .52)
      await page.mouse.down()
      await page.mouse.move(viewer.x + viewer.width * .61, viewer.y + viewer.height * .43, { steps: 3 })
      await page.mouse.up()
      const after = await frame.evaluate(() => window.renderState)
      assert(after.touches > 0, 'No pointer events for ' + id)
      assert.deepEqual(after.errors, [])
      console.log(id, before.backend, before.size.join('×'), 'interaction OK')
      if (id !== ids.at(-1)) {
        if (id === ids[0]) {
          await page.keyboard.press('ArrowRight')
          await page.waitForFunction(n => location.hash === '#widget-' + n, ids[1])
        } else await click('#next')
      }
    }
    await click('#close')
    await isClosed()
    assert.equal(await page.locator('iframe').count(), 0)
    assert.equal(await count(), 15)
    for (const width of [320, 390, 768, 960, 1280, 1920]) {
      await page.setViewportSize({ width, height: 810 })
      assert(await bodyFits(), 'Horizontal overflow at ' + width)
    }
    await page.setViewportSize({ width: 390, height: 844 })
    await page.goto(url + '#widget-101')
    await page.reload()
    await page.waitForSelector('#detail[open]')
    assert.equal(await page.textContent('#title'), '天气')
    assert(await bodyFits())
    await click('#close')
    await isClosed()
    await click('#menu')
    await click('#nav [data-library]')
    await search('发财树')
    await click('[data-id="109"]')
    await page.waitForFunction(() => !document.querySelector('.loading'))
    assert(await page.isVisible('#viewport iframe'))
    assert(await bodyFits())
    await click('#close')
    await isClosed()
    assert.equal(await count(), 1)
    assert.deepEqual(errors, [])
    console.log('Deep links, navigation and responsive checks OK')
  } finally {
    await browser.close()
  }
}
check().catch(e => { console.error(e); process.exitCode = 1 })
