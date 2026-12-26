// The landing page scan. Without this script the page shows the finished result.
const bed = document.getElementById('bed')
const lit = document.getElementById('lit')
const again = document.getElementById('again')
const rows = [...document.querySelectorAll('#offer li')]
const blocks = [...document.querySelectorAll('.stage .meter span')]
const score = document.getElementById('score')
const still = matchMedia('(prefers-reduced-motion: reduce)').matches

const START = 3
const DURATION = 3400
let position = 100
let frame

function moveTo(next) {
  position = Math.max(0, Math.min(100, next))
  bed.style.setProperty('--y', position)
  const line = (position / 100) * lit.offsetHeight
  let found = 0
  for (const [index, row] of rows.entries()) {
    const word = lit.querySelector(`[data-skill="${row.dataset.skill}"]`)
    // A skill that isn't in the CV is only missing once the whole page is read
    const read = word ? word.offsetTop + word.offsetHeight <= line : position >= 100
    row.classList.toggle('waiting', !read)
    blocks[index].classList.toggle('waiting', !read)
    if (word && read) found += 1
  }
  score.textContent = Math.round((found / rows.length) * 100)
}

function sweep(from) {
  cancelAnimationFrame(frame)
  let start
  function step(now) {
    start ??= now
    const progress = Math.min(1, (now - start) / DURATION)
    moveTo(from + (100 - from) * (1 - (1 - progress) ** 2))
    if (progress < 1) frame = requestAnimationFrame(step)
  }
  moveTo(from)
  frame = requestAnimationFrame(step)
}

if (!still) {
  const dim = lit.cloneNode(true)
  dim.removeAttribute('id')
  dim.className = 'sheet dim'
  dim.setAttribute('aria-hidden', 'true')
  const light = document.createElement('div')
  light.className = 'light'
  bed.prepend(dim)
  bed.append(light)
  bed.classList.add('live')
  again.hidden = false
  again.addEventListener('click', () => sweep(START))

  // A mouse moves the light by hand. Touch is left alone so the page can scroll.
  bed.addEventListener('pointermove', (event) => {
    if (event.pointerType === 'touch') return
    cancelAnimationFrame(frame)
    const box = bed.getBoundingClientRect()
    moveTo(((event.clientY - box.top) / box.height) * 100)
  })
  bed.addEventListener('pointerleave', (event) => {
    if (event.pointerType !== 'touch') sweep(position)
  })

  moveTo(START)
  new IntersectionObserver(
    ([entry], observer) => {
      if (!entry.isIntersecting) return
      observer.disconnect()
      sweep(START)
    },
    { threshold: 0.35 },
  ).observe(bed)
}
