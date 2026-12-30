// This site works as a project subdirectory on Pages and directly from disk.
(() => {
  'use strict'
  const $ = id => document.getElementById(id)
  const { groups, cards } = islets
  const catalog = new Map(cards.map(card => [card.id, card]))
  const promoted = [105, 101, 109, 102, 118, 26, 1, 114, 77, 117, 2, 112, 103, 113, 104, 119, 115, 120, 121, 37, 111, 7, 36, 83, 116, 110, 75, 82, 74]
  const rank = id => promoted.includes(id) ? promoted.indexOf(id) : id + promoted.length
  const nameSort = new Intl.Collator('zh-CN', { numeric: true })
  const palette = [
    ['#fff0dc', '#fbe5dc'], ['#ebe9ff', '#deeafa'], ['#dff7f2', '#d6edf3'],
    ['#deedff', '#cedff7'], ['#e4f4fd', '#cce6f8'], ['#f7f0fe', '#e6e5f5'],
    ['#fff2cc', '#f9e1c9'], ['#ffe6dd', '#f4dfed'], ['#eaf8d5', '#ceeadd']
  ]
  const tones = { 1:0, 26:7, 77:1, 101:4, 102:2, 105:6, 106:3, 107:1, 108:7 }
  const tint = card => palette[tones[card.id] ?? (card.id + card.category) % palette.length]
  const badge = edition => edition === 'legacy' ? '旧版' : edition === 'preview' ? '开发预览' : ''
  const icon = name => '<svg aria-hidden="true"><use href="#i-' + name + '"/></svg>'
  const viewPath = (card, index, dark) => './site/' + card.views[index][dark ? 2 : 1]
  const clipPath = id => './site/clips/' + id + '.mp4'
  const escapeText = text => text.replaceAll('&', '&amp;').replaceAll('<', '&lt;').replaceAll('>', '&gt;')
  const q = $('q'), cats = $('cats'), dialog = $('detail')
  const viewport = $('viewport'), actions = $('actions')
  const options = ['kind', 'format', 'edition', 'order'].map($)
  let dark = matchMedia('(prefers-color-scheme:dark)').matches
  try {
    const choice = localStorage.getItem('islets-theme')
    if (choice) dark = choice === 'dark'
  } catch { /* Private or file-only windows may disallow storage. */ }
  let category = 'all'
  let results = []
  let current, sequence, view, viewDark, cleanup, frame, sceneTimer, toastTimer
  const motion = matchMedia('(prefers-reduced-motion: no-preference)')
  let hoverTimer, hoverCard, hoverVideo

  // Play one small silent clip after a deliberate hover. Opening the dialog
  // replaces it with the live viewer. Touchscreens go straight to the viewer.
  function stopClip() {
    clearTimeout(hoverTimer)
    if (hoverVideo) {
      hoverVideo.pause()
      hoverVideo.remove()
      hoverVideo.removeAttribute('src')
      hoverVideo.load()
    }
    hoverCard = hoverVideo = null
  }
  function hover(card) {
    if (card === hoverCard) return
    stopClip()
    if (!motion.matches || navigator.connection?.saveData || !card?.querySelector('.is-scene') || dialog.open) return
    hoverCard = card
    hoverTimer = setTimeout(() => {
      const clip = document.createElement('video')
      clip.muted = clip.loop = clip.playsInline = true
      clip.setAttribute('aria-hidden', 'true')
      clip.src = clipPath(card.dataset.id)
      clip.onplaying = () => clip.classList.add('playing')
      hoverVideo = clip
      card.querySelector('.is-scene').prepend(clip)
      clip.play().catch(() => { if (hoverVideo === clip) stopClip() })
    }, 280)
  }
  $('gallery').addEventListener('pointerover', e => {
    if (e.pointerType === 'mouse') hover(e.target.closest('.tile'))
  })
  $('gallery').addEventListener('pointerout', e => {
    if (!hoverCard?.contains(e.relatedTarget)) stopClip()
  })
  document.addEventListener('visibilitychange', () => { if (document.hidden) stopClip() })
  motion.addEventListener('change', stopClip)

  function themeIcon(button, enabled) {
    button.innerHTML = icon(enabled ? 'sun' : 'moon')
    button.title = '切换' + (enabled ? '浅色' : '深色') + (button.id === 'theme' ? '外观' : '预览')
    button.setAttribute('aria-label', button.title)
  }
  function applyTheme() {
    document.documentElement.classList.toggle('dark', dark)
    document.querySelector('meta[name="theme-color"]').content = dark ? '#0c1828' : '#eef8ff'
    themeIcon($('theme'), dark)
    for (const btn of document.querySelectorAll('.float')) {
      const card = catalog.get(Number(btn.dataset.open))
      btn.firstElementChild.src = viewPath(card, card.id === 102 ? 1 : 0, dark)
    }
  }

  const normalize = text => text.normalize('NFKC').toLowerCase().trim()
  const searchIndex = new Map(cards.map(card => [card.id, normalize([
    card.title, card.desc, card.kw, groups[card.category], card.kind, badge(card.edition),
    card.kind === '电脑配合' ? 'pc windows' : '',
    card.scene ? '3d 三维 立体 互动 ' + card.scene : '平面组件',
    card.views?.map(v => v[0]).join(' ')
  ].join(' '))]))
  function matches(card, token) {
    if (/^#?\d+$/.test(token)) return card.id === Number(token.replace('#', ''))
    // Short names such as AI must not match the middle of pinyin or "rain".
    if (/^[a-z]{2}$/.test(token)) return searchIndex.get(card.id).split(/[^a-z0-9]+/).includes(token)
    return searchIndex.get(card.id).includes(token) || normalize(card.title).replaceAll(' ', '').includes(token)
  }
  function tile(card, index) {
    const { id, scene, title, desc, edition, demo } = card
    const [start, end] = tint(card)
    const label = badge(edition)
    const cls = scene ? ' is-scene' : ''
    const art = demo ? demos.thumbnail(id, dark) :
      `<img alt="" src="${viewPath(card, 0, dark)}" loading="${index < 8 ? 'eager' : 'lazy'}" decoding="async">`
    return `<button class="tile" data-id="${id}" aria-haspopup="dialog">
      <span class="poster${cls}" style="--tint:${start};--end:${end}">${art}
        ${scene ? '<span class="preview-badge">' + icon('cube') + '3D</span>' : ''}
      </span>
      <span class="tile-line"><strong>${escapeText(title)}</strong>
        ${label ? '<span class="tile-label">' + label + '</span>' : ''}<small>#${id}</small>
      </span>
      <span class="caption">${escapeText(desc)}</span></button>`
  }
  function render() {
    stopClip()
    const [kind, format, edition, order] = options.map(select => select.value)
    const query = normalize(q.value)
    const tokens = query.replace(/^#\s+/, '#').replace(/(3d)(?=[\u3400-\u9fff])/g, '$1 ')
      .split(/\s+/).map(word => word.replace(/小?组件$/, '')).filter(Boolean)
    results = cards.filter(card => {
      if (edition === 'legacy' || edition === 'preview') {
        if (card.edition !== edition) return false
      } else if (!edition && card.edition === 'legacy' && !tokens.length) return false
      if (category === '3d' ? !card.scene : category !== 'all' && card.category !== Number(category)) return false
      if (kind === 'offline' ? !['离线', '联网可选'].includes(card.kind) : kind && kind !== card.kind) return false
      if (format && format !== (card.scene || '平面组件')) return false
      return tokens.every(token => matches(card, token))
    })
    if (order === 'name') results.sort((a, b) => nameSort.compare(a.title, b.title))
    if (!order) {
      const priority = card => normalize(card.title) === query ? 0 : normalize(card.title).includes(query) ? 1 : 2
      results.sort((a, b) => priority(a) - priority(b) || rank(a.id) - rank(b.id))
    }
    for (const tab of cats.children) tab.setAttribute('aria-pressed', tab.dataset.cat === category)
    $('clear').hidden = !q.value
    $('filter-dot').hidden = !options.some(s => s.value)
    $('count').textContent = results.length
    $('gallery').innerHTML = results.map(tile).join('')
    $('empty').hidden = !!results.length
    $('archive').textContent = edition === 'legacy' ? '返回当前组件' : '查找旧版组件'
    const info = []
    if (query) info.push('“' + q.value.trim() + '”')
    if (category !== 'all') info.push(category === '3d' ? '3D 互动' : groups[+category])
    for (const select of options) if (select.value) info.push(select.selectedOptions[0].text)
    if (query && !edition && results.some(card => card.edition === 'legacy')) info.push('含旧版')
    const summary = info.join(' · ') + (info.length ? '，' : '') + '共 ' + results.length + ' 个组件'
    $('results').textContent = summary
    const bar = document.querySelector('.summary')
    bar.hidden = !info.length
    bar.firstElementChild.textContent = summary
    updateNav()
  }
  function railEdges() {
    cats.parentElement.classList.toggle('before', cats.scrollLeft > 2)
    cats.parentElement.classList.toggle('more', cats.scrollLeft + cats.clientWidth < cats.scrollWidth - 2)
  }
  function keepTabVisible() {
    const btn = cats.querySelector('[aria-pressed=true]')
    const left = btn.offsetLeft - (cats.clientWidth - btn.offsetWidth) / 2
    cats.scrollTo({ left, behavior: 'instant' })
    railEdges()
  }
  function jumpLibrary() {
    $('library').scrollIntoView({block: 'start', behavior: 'instant'})
  }
  function baseHash() {
    return category === '3d' ? '#3d' : '#library'
  }
  function refresh() {
    render()
    keepTabVisible()
    if (location.hash !== baseHash()) history.replaceState(null, '', baseHash())
    jumpLibrary()
  }
  function clearFilters(cat = 'all') {
    q.value = ''
    category = cat
    for (const select of options) select.selectedIndex = 0
    filterPanel(false)
  }
  function filterPanel(open) {
    $('filter').setAttribute('aria-expanded', open)
    $('options').hidden = !open
  }
  function menu(open) {
    $('menu').setAttribute('aria-expanded', open)
    $('menu').innerHTML = icon(open ? 'close' : 'menu')
    $('nav').classList.toggle('expanded', open)
  }
  function updateNav() {
    if (dialog.open) return
    const top = $('library').getBoundingClientRect().top
    const focused = $('install').getBoundingClientRect().top <= document.querySelector('.mast').offsetHeight + 80 ||
      (location.hash === '#install' && innerHeight + scrollY >= document.documentElement.scrollHeight - 3)
    const hash = focused ? '#install' : top > document.querySelector('.mast').offsetHeight + 60 ? '#home' : baseHash()
    for (const a of $('nav').children) {
      if (a.hash === hash) a.setAttribute('aria-current', 'page')
      else a.removeAttribute('aria-current')
    }
    $('top').hidden = top > -innerHeight
  }
  cats.innerHTML = ['全部', '3D 互动', ...groups].map((name, i) =>
    `<button data-cat="${!i ? 'all' : i === 1 ? '3d' : i - 2}">${i === 1 ? icon('cube') : ''}${name}</button>`
  ).join('')
  cats.addEventListener('click', e => {
    const tab = e.target.closest('[data-cat]')
    if (!tab) return
    category = tab.dataset.cat
    refresh()
  })
  cats.addEventListener('scroll', railEdges, { passive: true })
  cats.addEventListener('wheel', e => {
    if (e.deltaX || !e.deltaY || e.ctrlKey || cats.scrollWidth <= cats.clientWidth) return
    const before = cats.scrollLeft
    cats.scrollLeft += e.deltaY
    if (cats.scrollLeft !== before) e.preventDefault()
  }, { passive: false })
  addEventListener('resize', railEdges)
  addEventListener('scroll', updateNav, { passive: true })
  q.addEventListener('input', e => { if (!e.isComposing) refresh() })
  q.addEventListener('compositionend', refresh)
  q.addEventListener('keydown', e => { if (e.key === 'Enter' && !e.isComposing) q.blur() })
  $('clear').onclick = () => { q.value = ''; refresh(); q.focus({ preventScroll: true }) }
  $('filter').onclick = () => {
    filterPanel($('options').hidden)
    jumpLibrary()
  }
  $('options').addEventListener('change', refresh)
  for (const btn of document.querySelectorAll('[data-reset]')) {
    btn.onclick = () => { clearFilters(); refresh() }
  }
  $('archive').onclick = e => {
    e.preventDefault()
    const legacy = $('edition').value !== 'legacy'
    clearFilters()
    if (legacy) $('edition').value = 'legacy'
    refresh()
  }
  $('top').onclick = jumpLibrary
  $('menu').onclick = event => {
    event.stopPropagation()
    menu(!$('nav').classList.contains('expanded'))
  }
  $('theme').onclick = () => {
    dark = !dark
    try { localStorage.setItem('islets-theme', dark ? 'dark' : 'light') } catch {}
    applyTheme()
    render()
  }

  function clearPreview() {
    clearTimeout(sceneTimer)
    cleanup?.()
    cleanup = frame = null
    viewport.replaceChildren()
    viewport.className = ''
    viewport.setAttribute('aria-label', '组件预览')
    actions.replaceChildren()
  }
  function stillScene() {
    clearPreview()
    $('detail-kind').textContent = '3D 动态演示'
    $('disclaimer').textContent = '当前为录制的演示。启用浏览器图形加速后，可以重新加载互动预览。'
    const img = new Image()
    img.className = 'still'
    img.alt = current.title + ' 静态预览'
    img.src = viewPath(current, 0, false)
    const video = document.createElement('video')
    video.controls = video.playsInline = video.muted = video.loop = true
    video.autoplay = motion.matches
    video.poster = img.src
    video.src = clipPath(current.id)
    video.setAttribute('aria-label', current.title + ' 动态演示')
    viewport.append(video)
    const note = document.createElement('p')
    note.textContent = '暂时无法实时渲染，已切换为动态演示。'
    video.onerror = () => {
      if (!video.isConnected) return
      video.replaceWith(img)
      $('detail-kind').textContent = '3D 静态预览'
      $('disclaimer').textContent = '当前为场景截图。请检查网络和浏览器图形加速。'
      note.textContent = '暂时无法实时渲染，已切换为静态预览。'
    }
    const retry = document.createElement('button')
    retry.textContent = '重新加载 3D'
    retry.onclick = loadScene
    actions.append(note, retry)
  }
  function loadScene() {
    clearPreview()
    $('detail-kind').textContent = '3D 互动预览'
    $('disclaimer').textContent = note(current)
    viewport.className = 'live'
    frame = document.createElement('iframe')
    frame.title = current.title + ' 3D 互动预览'
    frame.allowFullscreen = true
    frame.src = './site/scene.html?id=' + current.id + '&theme=' + (dark ? 'dark' : 'light')
    const loading = document.createElement('div')
    loading.className = 'loading'
    loading.setAttribute('role', 'status')
    loading.style.backgroundImage = 'url("' + viewPath(current, 0, false) + '")'
    loading.innerHTML = '<span>正在载入 3D 场景…</span>'
    viewport.append(frame, loading)
    sceneTimer = setTimeout(stillScene, 45000)
  }
  addEventListener('message', e => {
    if (!frame || frame.contentWindow !== e.source || e.data?.channel !== 'islets-scene' || current?.id !== e.data.id) return
    const action = e.data.action
    if (action === 'ready') {
      clearTimeout(sceneTimer)
      viewport.querySelector('.loading')?.remove()
    } else if (action === 'failed') stillScene()
    else control(action)
  })
  function displayImage(index) {
    view = index
    const img = viewport.firstElementChild
    img.alt = current.title + ' · ' + current.views[index][0] + (viewDark ? ' · 深色' : ' · 浅色')
    img.src = viewPath(current, index, viewDark)
    Array.from(actions.children).forEach((btn, n) => btn.setAttribute('aria-pressed', n === view))
  }
  function showPreview() {
    clearPreview()
    themeIcon($('appearance'), viewDark)
    $('appearance').hidden = !!current.scene
    viewport.classList.toggle('night', viewDark)
    const [start, end] = tint(current)
    viewport.style.setProperty('--tint', start)
    viewport.style.setProperty('--end', end)
    if (current.scene) {
      loadScene()
    } else if (current.demo) {
      cleanup = demos.mount(current.id, viewport, actions, viewDark)
    } else {
      const image = new Image()
      image.draggable = false
      viewport.append(image)
      if (current.views.length > 1) {
        viewport.classList.add('swipe')
        let pointer
        image.onpointerdown = e => {
          pointer = [e.clientX, e.clientY]
          image.setPointerCapture(e.pointerId)
        }
        image.onpointerup = e => {
          if (!pointer) return
          const dx = e.clientX - pointer[0], dy = e.clientY - pointer[1]
          pointer = null
          if (Math.abs(dx) < Math.max(35, Math.abs(dy))) return
          const n = current.views.length
          displayImage((view + (dx < 0 ? 1 : -1) + n) % n)
        }
        image.onpointercancel = () => { pointer = null }
        current.views.forEach(([label], i) => {
          const button = document.createElement('button')
          button.textContent = label
          button.onclick = () => displayImage(i)
          actions.append(button)
        })
      }
      displayImage(0)
    }
  }
  function note(card) {
    if (card.scene) return '浏览器实时渲染。用鼠标或手指操作，视角与头显中略有不同。'
    if (card.id === 119) return '网页演示使用虚构新闻，点频道或标题可以试读。'
    if (card.id === 121) return '网页使用示例会话数，不连接电脑或读取任务内容。'
    if (card.demo) return '网页演示仅在预览期间有效。关闭后重置。'
    if ([105, 106, 107, 108].includes(card.id)) return '图表为示例快照，无实时行情。'
    return '画面为应用界面示例，页面不读取设备数据。'
  }
  function openCard(id) {
    const card = catalog.get(id)
    if (!card) return
    stopClip()
    if (!dialog.open) sequence = results.includes(card) ? results : cards.filter(c => c.edition === card.edition)
    current = card
    viewDark = dark
    $('detail-kind').textContent = card.scene ? '3D 互动预览' : card.demo ? '互动演示' : '界面预览'
    $('number').textContent = groups[card.category] + '  /  #' + id
    $('title').textContent = card.title
    $('desc').textContent = card.desc
    $('tip').textContent = card.tip
    $('disclaimer').textContent = note(card)
    $('tags').replaceChildren()
    for (const value of [card.scene || '平面组件', card.kind, badge(card.edition)].filter(Boolean)) {
      const tag = document.createElement('span')
      tag.textContent = value
      $('tags').append(tag)
    }
    $('position').textContent = (sequence.indexOf(card) + 1) + ' / ' + sequence.length
    $('prev').disabled = $('next').disabled = sequence.length < 2
    $('message').textContent = ''
    document.title = card.title + ' · 浮岛 Islets 组件库'
    if (!dialog.open) dialog.showModal()
    showPreview()
    document.querySelector('.detail-content').scrollTop = 0
  }
  function visit(id, step = false) {
    if (!catalog.has(id)) return
    const url = '#widget-' + id
    if (step) history.replaceState(history.state, '', url)
    else history.pushState({ preview: true }, '', url)
    openCard(id)
  }
  function step(delta) {
    if (sequence.length <= 1) return
    const i = (sequence.indexOf(current) + delta + sequence.length) % sequence.length
    visit(sequence[i].id, true)
  }
  function dismiss() {
    if (!dialog.open) return
    dialog.close()
    clearPreview()
    current = null
    document.title = originalTitle
    updateNav()
  }
  function closeCard() {
    if (history.state?.preview) history.back()
    else {
      dismiss()
      history.replaceState(null, '', baseHash())
      jumpLibrary()
    }
  }
  function control(key) {
    if (!dialog.open) return
    if (key === 'Escape') closeCard()
    if (key === 'ArrowLeft') step(-1)
    if (key === 'ArrowRight') step(1)
  }
  function toast(text) {
    clearTimeout(toastTimer)
    $('message').textContent = text
    toastTimer = setTimeout(() => { $('message').textContent = '' }, 2100)
  }
  $('copy').onclick = async () => {
    const url = new URL(location.protocol === 'file:' ? 'https://grzhan.github.io/islets/' : location.href)
    url.hash = 'widget-' + current.id
    try {
      await navigator.clipboard.writeText(url.href)
      toast('组件链接已复制')
    } catch {
      window.prompt('复制组件链接', url.href)
    }
  }
  $('appearance').onclick = () => {
    viewDark = !viewDark
    viewport.classList.toggle('night', viewDark)
    themeIcon($('appearance'), viewDark)
    if (current.demo) cleanup.changeTheme(viewDark)
    else displayImage(view)
  }
  $('prev').onclick = () => step(-1)
  $('next').onclick = () => step(1)
  $('close').onclick = closeCard
  dialog.addEventListener('cancel', e => { e.preventDefault(); closeCard() })
  dialog.addEventListener('click', e => {
    if (e.target !== dialog) return
    const rect = dialog.getBoundingClientRect()
    if (e.clientX < rect.left || e.clientX > rect.right || e.clientY < rect.top || e.clientY > rect.bottom) closeCard()
  })
  document.addEventListener('keydown', e => {
    if (e.isComposing || e.altKey || e.ctrlKey || e.metaKey) return
    if (dialog.open) {
      if (e.key === 'ArrowLeft' || e.key === 'ArrowRight') {
        e.preventDefault()
        control(e.key)
      }
    } else if (e.key === 'Escape') {
      menu(false)
      filterPanel(false)
    } else if (e.key === '/' && !e.target.closest('input,select,textarea')) {
      e.preventDefault()
      menu(false)
      jumpLibrary()
      q.focus({ preventScroll: true })
      q.select()
    }
  })

  const originalTitle = document.title
  function navigate(hash, scroll, behavior = 'auto') {
    const id = Number(hash.match(/^#widget-(\d+)$/)?.[1])
    if (catalog.has(id)) {
      openCard(id)
      return
    }
    if (dialog.open) {
      dismiss()
      return
    }
    if (hash === '#3d' || hash === '#library') {
      clearFilters(hash === '#3d' ? '3d' : 'all')
      render()
      keepTabVisible()
    }
    if (scroll) {
      const anchor = hash === '#3d' ? 'library' : hash.slice(1)
      const section = $(anchor || 'home')
      if (!section) return
      if (Math.abs(section.getBoundingClientRect().top) > 1.5 * innerHeight) behavior = 'instant'
      section.scrollIntoView({ behavior })
      updateNav()
    }
  }
  document.addEventListener('click', e => {
    if (!e.target.closest('#menu') && $('nav').classList.contains('expanded')) menu(false)
    const tile = e.target.closest('[data-open],.tile')
    if (tile) {
      e.preventDefault()
      visit(Number(tile.dataset.id || tile.dataset.open))
      return
    }
    const link = e.target.closest('a[href^="#"]')
    if (!link || e.defaultPrevented || e.ctrlKey || e.metaKey || e.shiftKey || e.altKey) return
    e.preventDefault()
    if (location.hash !== link.hash) history.pushState(null, '', link.hash)
    navigate(link.hash, true)
  })
  addEventListener('popstate', () => navigate(location.hash, false))
  applyTheme()
  render()
  railEdges()
  navigate(location.hash, !!location.hash, 'instant')
})()
