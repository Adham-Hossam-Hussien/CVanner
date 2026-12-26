// The only skills the backend can find in a CV, grouped for display.
// Keep in step with KNOWN_SKILLS in ResumeSkillsExtractionService.java.
export const SKILL_GROUPS = {
  Languages: ['Java', 'JavaScript', 'TypeScript', 'Python'],
  'Web pages': ['HTML', 'CSS', 'React'],
  Backend: [
    'Spring Boot',
    'Spring Framework',
    'Spring Data JPA',
    'JPA',
    'Hibernate',
    'Node.js',
    'REST API',
    'Microservices',
  ],
  Databases: ['MySQL', 'PostgreSQL', 'MongoDB', 'Redis'],
  'Tools and testing': ['Git', 'Docker', 'Kubernetes', 'Maven', 'Gradle', 'JUnit', 'Mockito'],
}

export const KNOWN_SKILLS = Object.values(SKILL_GROUPS).flat()

const key = (name) => name.trim().toLowerCase()
export const includesSkill = (list, name) =>
  list.some((item) => key(item) === key(name))

// The backend's rule: the whole name, in any capitals
const pattern = (names) =>
  `(?<![a-z0-9])(${names
    .map((name) => name.replace(/[.*+?^${}()|[\]\\]/g, '\\$&'))
    .join('|')})(?![a-z0-9])`

// The address, when the text is only a link to a job offer
export function linkIn(text) {
  const link = text.trim()
  if (!/^(https?:\/\/|www\.)\S+$/i.test(link)) return null
  const address = /^www\./i.test(link) ? `https://${link}` : link
  return URL.canParse(address) ? address : null
}

// Known skills named in a text
export const findSkills = (text) =>
  KNOWN_SKILLS.filter((name) => new RegExp(pattern([name]), 'i').test(text))

// Cuts a text into plain and skill parts. Every odd part is a skill.
export function splitBySkill(text, names) {
  if (names.length === 0) return [text]
  const longestFirst = [...names].sort((a, b) => b.length - a.length)
  return text.split(new RegExp(pattern(longestFirst), 'gi'))
}
