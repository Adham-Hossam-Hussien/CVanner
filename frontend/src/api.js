import { forget, remember, savedCvs } from './saved.js'

const UNREACHABLE = "Couldn't reach the CVanner server. Check that it's running, then try again."

// Backend messages that need explaining to the person using the page
const MESSAGES = {
  'Resume text cannot be empty':
    "We couldn't find any text in this PDF. It may be a scan. Export your CV as a PDF from the program you wrote it in, then try again.",
  'Skill service is not available':
    "CVanner can't look for skills right now. Try again in a few minutes.",
  'Text is too long': 'This text is too long to check. Remove what you don\'t need, then try again.',
  'PDF file is empty': 'This PDF is empty. Choose another file.',
  'File is not a PDF': "This file isn't a PDF. Save your CV as a PDF, then choose it here.",
  'PDF could not be read':
    "We couldn't open this PDF. It may be damaged or have a password. Export it again, then choose the new file.",
  'PDF has too many pages': 'This PDF has more than 50 pages. Choose a file with only your CV.',
  'PDF is too complex': 'This PDF is too complex to read. Export a simpler version of your CV, then choose it here.',
  'Too many CVs uploaded': 'You uploaded a lot of CVs in a short time. Try again in an hour.',
  'Name is too long': 'This name is too long. Use up to 120 characters.',
  'Job link is not valid': "This link can't be opened. Check it, or paste the text of the offer instead.",
  'Job site refused the visit':
    "This site limits automated visits, so CVanner can't read the offer there. Open the page yourself, copy the text of the offer and paste it here.",
  'Job link could not be opened':
    "CVanner couldn't open this page. Check the link, or copy the text of the offer and paste it here instead.",
  'Too many job links opened':
    'You opened a lot of links in a short time. Wait a minute, or copy the text of the offer and paste it here.',
  'No job offer found at this link':
    "CVanner couldn't find an offer on this page. It may need a login. Copy the text of the offer and paste it here instead.",
}

async function post(path, options, failure) {
  let response
  try {
    response = await fetch(path, { method: 'POST', ...options })
  } catch {
    throw new Error(UNREACHABLE)
  }
  const body = await response.json().catch(() => null)
  if (response.ok && body) return body
  // The dev server and most proxies answer without JSON when the backend is down
  if (!body && response.status >= 500) throw new Error(UNREACHABLE)
  if (response.status === 413) {
    throw new Error('This PDF is too large. Choose one under 1 MB.')
  }
  throw new Error(MESSAGES[body?.error] ?? failure)
}

export async function readJobLink(url) {
  const offer = await post(
    '/api/jobs/read-link',
    { headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ url }) },
    "CVanner couldn't open this link. Copy the text of the offer and paste it here instead.",
  )
  return offer.text
}

// The skills a job offer names, as { name, words }. Nothing is saved.
export function findSkills(text) {
  return post(
    '/api/jobs/find-skills',
    { headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ text }) },
    "CVanner couldn't look for skills in this offer. Try again.",
  )
}

export async function checkMatch({ name, file, title, skills }) {
  const form = new FormData()
  form.append('file', file)
  form.append('name', name)
  const cv = await post(
    '/api/resumes/analyze-and-save',
    { body: form },
    "We couldn't read this CV. Check that the PDF opens on your computer, or choose another one.",
  )

  // Kept before the next steps, so the CV can be deleted even if one of them fails
  remember({ id: cv.candidateId, code: cv.cvCode })

  const job = await post(
    '/api/jobs',
    {
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ title, description: '', requiredSkillNames: skills.map((skill) => skill.name) }),
    },
    "Your CV was read, but the job couldn't be saved. Try again.",
  )

  const match = await post(
    `/api/matches/candidates/${cv.candidateId}/jobs/${job.id}`,
    { headers: { 'X-CV-Code': cv.cvCode } },
    "Your CV was read, but the score couldn't be worked out. Try again.",
  )

  return { score: match.matchScore, found: cv.skills }
}

// Deletes every CV this browser sent, with its results. A CV that is already gone counts as deleted.
export async function deleteSaved() {
  for (const { id, code } of savedCvs()) {
    let response
    try {
      response = await fetch(`/api/matches/candidates/${id}`, {
        method: 'DELETE',
        headers: { 'X-CV-Code': code },
      })
    } catch {
      throw new Error(UNREACHABLE)
    }
    const body = response.ok ? null : await response.json().catch(() => null)
    if (!response.ok && body?.error !== 'CV not found') {
      throw new Error("CVanner couldn't delete your data. Try again in a few minutes.")
    }
    forget(id)
  }
}
