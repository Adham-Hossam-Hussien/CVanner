const UNREACHABLE = "Couldn't reach the CVanner server. Check that it's running, then try again."

// Backend messages that need explaining to the person using the page
const MESSAGES = {
  'Resume text cannot be empty':
    "We couldn't find any text in this PDF. It may be a scan. Export your CV as a PDF from the program you wrote it in, then try again.",
  'PDF file is empty': 'This PDF is empty. Choose another file.',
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

export async function checkMatch({ name, file, title, skills }) {
  const form = new FormData()
  form.append('file', file)
  form.append('name', name)
  const cv = await post(
    '/api/resumes/analyze-and-save',
    { body: form },
    "We couldn't read this CV. Check that the PDF opens on your computer, or choose another one.",
  )

  const job = await post(
    '/api/jobs',
    {
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ title, description: '', requiredSkillNames: skills }),
    },
    "Your CV was read, but the job couldn't be saved. Try again.",
  )

  const match = await post(
    `/api/matches/candidates/${cv.candidateId}/jobs/${job.id}`,
    {},
    "Your CV was read, but the score couldn't be worked out. Try again.",
  )

  return { score: match.matchScore, found: cv.skills }
}
