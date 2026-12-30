// Lightweight local versions of DailyPanels, NewsCard and TaskMonitor.
// No device, news feed, calendar permission or desktop companion is involved.
const demos = (() => {
  const durations = [5, 15, 25, 45]
  const channels = ['焦点', '最新', '财经', '科技', '社会', '文化', '体育']
  const stories = [
    ['科技', '新一代海洋观测卫星升空，全球海洋有了立体地图', '卫星将从不同角度观测海面高度、海温与洋流。科研团队将用这些数据追踪海洋环境变化，为海上航行和沿海防灾提供参考。'],
    ['财经', '上海港新增两条直航航线，连接东南亚港口'],
    ['社会', '多国研究团队公布深海珊瑚礁保护计划'],
    ['文化', '北京城市博物馆开启周末夜游季'],
    ['体育', '广州马拉松公布新赛道，沿江路段首次开放'],
    ['社会', '长三角铁路增开多趟周末夜间列车']
  ]
  const stateFor = () => ({ month: 0, min: 25, remaining: 1500, end: 0, channel: 0, page: 0, story: -1, completed: 0 })
  const two = n => String(n).padStart(2, '0')

  function paint(id, dark, state = stateFor()) {
    const [width, height] = id === 103 ? [420, 406] : id === 104 ? [408, 414] : [480, 360]
    const ink = dark ? '#f1f6ff' : '#132238'
    const sub = dark ? '#b5c4d8' : '#54687f'
    const quiet = dark ? '#778ba6' : '#8da0b5'
    const blue = dark ? '#88bdff' : '#185ed4'
    const warm = dark ? '#ffac69' : '#bb541e'
    const green = dark ? '#80e3ba' : '#177553'
    const accent = dark ? '#508deb' : '#216ed9'
    const surface = dark ? '#162337' : '#fcfdff'
    const button = dark ? '#283951' : '#edf2f9'
    const rule = dark ? '#30445c' : '#dee6ef'
    let svg = '<svg xmlns="http://www.w3.org/2000/svg" class="demo-art" aria-hidden="true" viewBox="0 0 ' + width + ' ' + height + '">'
    const actions = []
    let label = ''
    const action = (key, text, selected, disabled = false) => actions.push({ key, text, selected, disabled })
    function rect(x, y, w, h, fill, r = 12, opacity = 1) {
      svg += `<rect x="${x}" y="${y}" width="${w}" height="${h}" rx="${r}" fill="${fill}" opacity="${opacity}"/>`
    }
    function text(value, x, y, size, fill = ink, weight = 550, anchor = 'start') {
      svg += `<text x="${x}" y="${y}" fill="${fill}" font-size="${size}" font-weight="${weight}" text-anchor="${anchor}">${value}</text>`
    }
    const middle = (value, x, y, size, fill, weight) => text(value, x, y, size, fill, weight, 'middle')
    function dot(x, y, r, color) { svg += `<circle cx="${x}" cy="${y}" r="${r}" fill="${color}"/>` }
    function hit(key, x, y, w, h) {
      svg += `<rect data-act="${key}" x="${x}" y="${y}" width="${w}" height="${h}" fill="transparent"/>`
    }
    function grid(x, y) {
      for (let i = 0; i < 4; i++) rect(x - 10 + i % 2 * 12, y - 10 + (i >> 1) * 12, 8, 8, sub, 2)
    }

    rect(0, 0, width, height, surface, 28)
    if (id === 103) {
      const today = new Date()
      const first = new Date(today.getFullYear(), today.getMonth() + state.month, 1)
      const start = (first.getDay() + 6) % 7
      const month = first.getMonth() + 1
      label = first.getFullYear() + ' 年 ' + month + ' 月'
      text(month + '月', 25, 55, 32, warm, 750)
      text(first.getFullYear(), month >= 10 ? 117 : 98, 53, 19, sub, 630)
      svg += `<path d="M209 34l-9 9 9 9M315 34l9 9-9 9" stroke="${ink}" stroke-width="3" fill="none"/>`
      rect(229, 23, 66, 40, button, 19)
      middle('今天', 262, 49, 17, blue)
      grid(380, 42)
      for (let i = 0; i < 7; i++) middle('一二三四五六日'[i], 48 + i * 54, 100, 16, i >= 5 ? warm : sub)
      rect(23, 115, 374, 1.5, rule)
      for (let i = 0; i < 42; i++) {
        const date = new Date(first.getFullYear(), month - 1, i + 1 - start)
        const x = 48 + i % 7 * 54, y = 142 + Math.floor(i / 7) * 46
        const now = date.toDateString() === today.toDateString()
        if (now) dot(x, y, 20.5, '#ff984d')
        const color = now ? '#391900' : date.getMonth() !== month - 1 ? quiet : i % 7 >= 5 ? warm : ink
        middle(date.getDate(), x, y + 7, 21, color, now ? 720 : 550)
      }
      ;['上个月', '今天', '下个月'].forEach((name, i) => {
        action('month' + i, name)
        hit('month' + i, 178 + i * 56, 12, 56, 60)
      })
    } else if (id === 104) {
      const { remaining, min, end } = state
      const running = !!end, done = remaining === 0, paused = remaining < min * 60
      const status = done ? '时间到' : running ? '专注中' : paused ? '已暂停' : '专注计时'
      const toggle = done ? '再来一次' : running ? '暂停' : paused ? '继续' : '开始'
      const time = two(Math.floor(remaining / 60)) + ':' + two(remaining % 60)
      label = status + ' ' + time
      grid(371, 37)
      const ratio = remaining / (min * 60)
      svg += `<circle cx="204" cy="142" r="114" fill="#fe8a39" fill-opacity=".055" stroke="${rule}" stroke-width="10"/>
        <circle cx="204" cy="142" r="114" fill="none" stroke="#ff994f" stroke-width="10" transform="rotate(-90 204 142)" pathLength="1" stroke-dasharray="${ratio} 1"/>`
      middle(status, 204, 119, 18, done ? blue : warm, 610)
      middle(time, 204, 174, 53, ink, 630)
      durations.forEach((v, i) => {
        const x = 26 + 90 * i
        if (v === min) rect(x, 277, 86, 43, '#ff995d', 18, .18)
        middle(v + ' 分', x + 43, 305, 17, v === min ? warm : running ? quiet : sub)
        action('min' + v, v + ' 分', v === min, running)
        if (!running) hit('min' + v, x, 273, 86, 52)
      })
      rect(26, 337, 235, 55, accent, 26)
      middle(toggle, 144, 373, 21, '#fff', 700)
      rect(273, 337, 109, 55, button, 26)
      middle('重置', 328, 372, 19)
      hit('toggle', 26, 337, 235, 55)
      hit('reset', 273, 337, 109, 55)
      action('toggle', toggle)
      action('reset', '重置')
    } else if (id === 121) {
      const { completed } = state
      const codex = Math.min(2, completed)
      const other = completed - codex
      label = '进行中 ' + (3 - completed) + '，今日完成 ' + (7 + completed)
      svg += `<path d="M34 17v28M20 31h28M24 21l20 20M24 41l20-20" stroke="${blue}" stroke-width="3"/>`
      text('AI 任务', 59, 39, 22, ink, 700)
      middle('☆', 388, 39, 25, sub)
      grid(443, 31)
      ;[blue, green].forEach((color, i) => {
        const x = 20 + i * 223
        rect(x, 65, 217, 69, color, 15, .1)
        text(i ? '今日完成' : '进行中', x + 17, 106, 18, color, 620)
        middle(i ? 7 + completed : 3 - completed, x + 162, 112, 34, color, 720)
      })
      const rows = [['Codex', 2 - codex, 4 + codex], ['Antigravity', 1 - other, 2 + other], ['Claude Code', 0, 1], ['DSH', 0, 0]]
      rows.forEach(([name, active, done], i) => {
        const y = 163 + i * 35
        dot(32, y - 6, 4, active ? blue : quiet)
        text(name, 48, y, 18, ink, 590)
        middle(active + ' 进行中', 267, y, 17, active ? blue : sub)
        middle(done + ' 完成', 401, y, 17, done ? green : sub)
      })
      rect(20, 293, 214, 48, button, 22)
      middle('统计说明', 127, 324, 18)
      rect(246, 293, 214, 48, accent, 22)
      middle('提示音开', 353, 324, 18, '#fff')
      action('complete', '模拟完成一次任务', undefined, completed === 3)
      action('reset', '重置')
    } else if (id === 119) {
      const { channel, story, page } = state
      const focus = channel === 0
      if (story >= 0) {
        const [section, headline, body = '这是用于展示阅读效果的示例内容。'] = stories[story]
        label = headline
        text('‹   返回', 22, 38, 19, blue)
        grid(443, 30)
        text('示例快讯  ·  ' + section, 22, 80, 15, blue)
        headline.match(/.{1,20}/g).forEach((line, i) => text(line, 22, 115 + 27 * i, 21, ink, 750))
        body.match(/.{1,24}/g).forEach((line, i) => text(line, 22, 180 + 26 * i, 17, sub))
        text('演示文章', 22, 333, 15, quiet)
        hit('back', 10, 8, 100, 50)
        action('back', '返回列表')
      } else {
        label = '今日要闻 · ' + channels[channel] + '，第 ' + (page + 1) + ' 页'
        svg += '<path d="M21 22l20-6v19L21 41Z" fill="#148ed7"/><path d="M21 22l9 3v19l-9-3Z" fill="#68def4"/><path d="M30 25l19-6v19l-19 6Z" fill="#216ed9"/><path d="M35 29l9-3M35 34l6-2" stroke="#fff"/>'
        text('今日要闻', 57, 38, 22, ink, 800)
        text('近24小时 ﹀', 166, 36, 15, sub)
        middle('↻', 284, 38, 25, sub)
        svg += `<path d="M328 39V20h14v19l-7-5Z" fill="none" stroke="${sub}"/>`
        middle('☆', 386, 39, 25, sub)
        grid(443, 30)
        rect(20, 96, 440, 1.3, rule)
        channels.forEach((name, i) => {
          const active = channel === i
          middle(name, 37 + i * 50, 82, 17, active ? blue : sub, active ? 750 : 540)
          if (active) rect(22 + i * 50, 93, 30, 4, blue, 2)
          hit('channel' + i, 12 + i * 50, 56, 50, 40)
        })
        rect(370, 60, 91, 31, button)
        middle('地区 ﹀', 415, 81, 15, sub)
        const list = stories.filter(([section]) => channel <= 1 || section === channels[channel])
        const entries = list.slice(page * 4, page * 4 + 4)
        entries.forEach((entry, i) => {
          const [section, headline] = entry
          const n = stories.indexOf(entry)
          const y = focus ? (i ? 189 + (i - 1) * 41 : 97) : 97 + i * 54
          if (focus && i === 0) {
            const lines = headline.match(/.{1,14}/g)
            lines.forEach((line, j) => text(line, 22, 123 + j * 24, 19, ink, 750))
            text(section, 22, 175, 14, blue)
            text('示例快讯  ·  ' + (n * 27 + 3) + ' 分钟前', 65, 175, 14, sub)
            svg += `<svg x="332" y="106" width="126" height="74">
              <rect width="126" height="74" rx="6" fill="#164886"/>
              <circle cx="76" cy="79" r="71" fill="#1389d9" stroke="#cefaff"/>
              <path d="M15 41l18 6 6-14 32 4 10-12 33 5-4 11-12-2-8 12-5-6-8 5-15 15-8-19-23 11Z" fill="#a1e1f4"/>
              <g stroke="#e9f7ff" stroke-width=".6" fill="none" opacity=".6">
                <ellipse cx="76" cy="79" rx="26" ry="71"/><ellipse cx="76" cy="79" rx="52" ry="71"/>
                <ellipse cx="76" cy="79" rx="71" ry="39"/><ellipse cx="76" cy="79" rx="71" ry="58"/>
              </g>
              <path d="M3 63Q64 13 131 31M9 18Q60 4 115 74" fill="none" stroke="white" stroke-width="1.2"/>
              <g fill="white"><circle cx="26" cy="47" r="3"/><circle cx="74" cy="29" r="3"/><circle cx="98" cy="55" r="3"/></g>
            </svg>`
          } else {
            if (i > 0) rect(22, y, 436, 1.2, rule)
            text(focus ? section : two(12 - Math.floor((n * 27 + 3) / 60)) + ':' + two(57 - n * 27 % 60), 22, y + (focus ? 26 : 22), 15, blue)
            if (!focus) text('示例', 22, y + 42, 14, sub)
            text(headline, focus ? 68 : 92, y + (focus ? 26 : 33), 16, ink, 570)
          }
          hit('story' + n, 12, y, 456, focus ? (i === 0 ? 92 : 41) : 54)
        })
        rect(22, 312, 436, 1.2, rule)
        text('示例  ·  ' + list.length + ' 条', 22, 341, 15, sub)
        middle('‹     ' + (page + 1) + ' / ' + Math.ceil(list.length / 4) + '     ›', 375, 341, 17, blue)
        if (list.length > 4) hit('page', 303, 314, 152, 42)
        for (const i of [0, 1, 2, 3]) action('channel' + i, channels[i], channel === i)
        action('story' + stories.indexOf(entries[0]), '读首条摘要')
        if (list.length > 4) action('page', page ? '上一页' : '下一页')
      }
    }
    return { svg: svg + '</svg>', actions, label }
  }

  function mount(id, viewport, controls, dark) {
    const state = stateFor()
    let ticker
    function render(refreshActions = true) {
      const { svg, actions, label } = paint(id, dark, state)
      viewport.innerHTML = svg
      viewport.setAttribute('aria-label', label)
      if (!refreshActions) return
      const focused = document.activeElement?.dataset.act
      controls.replaceChildren()
      for (const { key, text, selected, disabled } of actions) {
        const btn = document.createElement('button')
        btn.dataset.act = key
        btn.textContent = text
        btn.disabled = disabled
        if (selected !== undefined) btn.setAttribute('aria-pressed', selected)
        else if (key !== 'reset') btn.className = 'action'
        controls.append(btn)
        if (focused === key && !disabled) btn.focus({ preventScroll: true })
      }
    }
    function tick() {
      const left = Math.max(0, Math.ceil((state.end - Date.now()) / 1000))
      if (left === state.remaining) return
      state.remaining = left
      if (!left) {
        clearInterval(ticker)
        state.end = 0
      }
      render(!left)
    }
    function act(e) {
      const key = e.target.closest('[data-act]')?.dataset.act
      if (!key) return
      const n = Number(key.match(/\d+/)?.[0])
      if (key.startsWith('month')) state.month = n === 1 ? 0 : state.month + n - 1
      if (key === 'reset') {
        clearInterval(ticker)
        state.remaining = state.min * 60
        state.end = state.completed = 0
      }
      if (key.startsWith('min') && !state.end) {
        state.min = n
        state.remaining = n * 60
      }
      if (key === 'toggle') {
        if (state.end) {
          clearInterval(ticker)
          tick()
          state.end = 0
        } else {
          if (!state.remaining) state.remaining = state.min * 60
          state.end = Date.now() + state.remaining * 1000
          ticker = setInterval(tick, 250)
        }
      }
      if (key === 'complete') state.completed = Math.min(3, state.completed + 1)
      if (key.startsWith('channel')) {
        state.channel = n
        state.page = 0
      }
      if (key === 'page') state.page = 1 - state.page
      if (key.startsWith('story')) state.story = n
      if (key === 'back') state.story = -1
      render()
    }
    viewport.addEventListener('click', act)
    controls.addEventListener('click', act)
    render()
    const dispose = () => {
      clearInterval(ticker)
      viewport.removeEventListener('click', act)
      controls.removeEventListener('click', act)
      viewport.removeAttribute('aria-label')
    }
    dispose.changeTheme = value => { dark = value; render() }
    return dispose
  }
  return { thumbnail: (id, dark) => paint(id, dark).svg, mount }
})()
