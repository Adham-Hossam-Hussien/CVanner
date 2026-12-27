// Shows the skills named in a pasted job offer. The backend finds them and saves nothing.
// A link is opened by the backend, once the matching page asks for it.
import { findSkills } from './api.js'
import { labelOf, linkIn } from './skills.js'
import { SLOW_AFTER, WAKING } from './waiting.js'

const PAUSE = 500

const text = document.getElementById('offer-text')
const count = document.getElementById('offer-count')
const list = document.getElementById('offer-skills')
const next = document.getElementById('offer-next')
let waiting
// Only the answer to the newest text is shown
let turn = 0

function show(message, skills = []) {
  count.textContent = message
  next.textContent =
    skills.length > 0
      ? `Check my CV for ${skills.length} ${skills.length === 1 ? 'skill' : 'skills'}`
      : 'Check my CV'
  list.replaceChildren(
    ...skills.map((skill) => {
      const item = document.createElement('li')
      item.textContent = labelOf(skill)
      return item
    }),
  )
}

async function look() {
  const mine = ++turn
  const slow = setTimeout(() => {
    if (mine === turn) count.textContent = WAKING
  }, SLOW_AFTER)
  try {
    const skills = await findSkills(text.value)
    if (mine !== turn) return
    const total = `${skills.length} ${skills.length === 1 ? 'skill' : 'skills'}`
    if (skills.length > 0) show(`This offer names ${total} CVanner can check.`, skills)
    else show("CVanner didn't find any skills it knows in this text.")
  } catch (error) {
    if (mine === turn) show(error.message)
  } finally {
    clearTimeout(slow)
  }
}

function update() {
  turn += 1
  clearTimeout(waiting)
  if (!text.value.trim()) show('Paste an offer to see its skills.')
  else if (linkIn(text.value)) show("That's a link. CVanner opens it on the next page.")
  else {
    count.textContent = 'Looking for skills…'
    waiting = setTimeout(look, PAUSE)
  }
}

text.addEventListener('input', update)
// Hands the whole offer to the matching page, inside this tab
next.addEventListener('click', () => sessionStorage.setItem('offer', text.value))
document.getElementById('offer-clear').addEventListener('click', () => {
  text.value = ''
  update()
  text.focus()
})

// Look at the example only when someone scrolls to it
new IntersectionObserver((entries, observer) => {
  if (!entries[0].isIntersecting) return
  observer.disconnect()
  if (turn === 0) update()
}).observe(text)
