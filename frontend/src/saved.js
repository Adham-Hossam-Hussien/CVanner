// The secret code of every CV this browser sent, so its visitor can delete them later.
// There are no accounts, so without the code nobody can find a CV again.
const KEY = 'saved-cvs'

// Used when the browser doesn't let the page store anything
let kept = []

export function savedCvs() {
  try {
    const list = JSON.parse(localStorage.getItem(KEY))
    return Array.isArray(list) ? list : kept
  } catch {
    return kept
  }
}

function store(list) {
  kept = list
  try {
    if (list.length > 0) localStorage.setItem(KEY, JSON.stringify(list))
    else localStorage.removeItem(KEY)
  } catch {
    // `kept` still has them until the page closes
  }
}

export const remember = (cv) => store([...savedCvs(), cv])

export const forget = (id) => store(savedCvs().filter((cv) => cv.id !== id))
