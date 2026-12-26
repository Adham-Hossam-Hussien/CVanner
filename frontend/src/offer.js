// Finds the skills named in a pasted job offer. Nothing is sent from this page.
// A link is opened by the backend, once the matching page asks for it.
import { findSkills, linkIn } from './skills.js'

const text = document.getElementById('offer-text')
const count = document.getElementById('offer-count')
const next = document.getElementById('offer-next')
const items = [...document.querySelectorAll('#known-skills li')]

function update() {
  const link = linkIn(text.value)
  const found = link ? [] : findSkills(text.value)
  for (const item of items) item.classList.toggle('named', found.includes(item.dataset.skill))

  const skills = `${found.length} ${found.length === 1 ? 'skill' : 'skills'}`
  if (link) count.textContent = "That's a link. CVanner opens it on the next page."
  else if (found.length > 0) count.textContent = `This offer names ${skills} CVanner can check.`
  else if (text.value.trim()) count.textContent = "CVanner can't check any skills in this text yet."
  else count.textContent = 'Paste an offer to see its skills.'

  next.textContent = found.length > 0 ? `Check my CV for ${skills}` : 'Check my CV'
}

text.addEventListener('input', update)
// Hands the whole offer to the matching page, inside this tab
next.addEventListener('click', () => sessionStorage.setItem('offer', text.value))
document.getElementById('offer-clear').addEventListener('click', () => {
  text.value = ''
  update()
  text.focus()
})
update()
