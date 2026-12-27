// A skill found by the backend is { name, words }. `words` are the ways the text wrote it,
// so "work in teams" may have the words "Teamwork" and "team player".

// What to call a skill on the page: the offer's own word for it
export const labelOf = (skill) => skill.words[0] ?? skill.name

// The address, when the text is only a link to a job offer
export function linkIn(text) {
  const link = text.trim()
  if (!/^(https?:\/\/|www\.)\S+$/i.test(link)) return null
  const address = /^www\./i.test(link) ? `https://${link}` : link
  return URL.canParse(address) ? address : null
}

// Cuts a text into parts: { text, skill }, where plain text has no skill
export function splitBySkill(text, skills) {
  const owner = new Map(skills.flatMap((skill) => skill.words.map((word) => [word, skill])))
  if (owner.size === 0) return [{ text }]
  const words = [...owner.keys()]
    .sort((a, b) => b.length - a.length)
    .map((word) => word.replace(/[.*+?^${}()|[\]\\]/g, '\\$&'))
  return text
    .split(new RegExp(`(?<![\\p{L}\\p{N}])(${words.join('|')})(?![\\p{L}\\p{N}])`, 'u'))
    .map((part) => ({ text: part, skill: owner.get(part) }))
}
