import { useEffect, useEffectEvent, useRef, useState } from 'react'
import { checkMatch, deleteSaved, findSkills, readJobLink } from './api.js'
import DeleteData from './DeleteData.jsx'
import FileField from './FileField.jsx'
import Result from './Result.jsx'
import { savedCvs } from './saved.js'
import { labelOf, linkIn } from './skills.js'
import { useSlow } from './slow.js'
import { WAKING } from './waiting.js'

// How long to wait after the last key before looking for skills in the offer
const PAUSE = 500

const MAX_FILE_SIZE = 1024 * 1024

// An offer pasted on the landing page is handed over once, inside this tab
const handedOver = sessionStorage.getItem('offer') ?? ''
sessionStorage.removeItem('offer')

// The backend needs a job title. The first line of the offer is the closest thing to one.
const titleOf = (offer) => offer.trim().split('\n')[0].trim().slice(0, 255)

function fileProblem(file) {
  if (!file) return 'Choose your CV.'
  if (file.type !== 'application/pdf' && !/\.pdf$/i.test(file.name)) {
    return "This file isn't a PDF. Save your CV as a PDF, then choose it here."
  }
  if (file.size > MAX_FILE_SIZE) {
    return 'This PDF is over 1 MB. Export a smaller version, then choose it here.'
  }
  return null
}

function validate({ name, file, offer, named, skills }) {
  const errors = {}
  const cv = fileProblem(file)
  if (cv) errors.cv = cv
  if (!name.trim()) errors.name = 'Enter your name.'
  if (!offer.trim()) {
    errors.offer = 'Paste the job offer or a link to it.'
  } else if (named.length === 0) {
    errors.offer = "CVanner didn't find any skills it knows in this offer, so there's nothing to check yet."
  } else if (skills.length === 0) {
    errors.offer = 'You removed every skill. Paste the offer again to bring them back.'
  }
  return errors
}

function TextField({ id, label, error, ...input }) {
  return (
    <div className="field">
      <label className="label" htmlFor={id}>
        {label}
      </label>
      <input
        id={id}
        aria-invalid={Boolean(error)}
        aria-describedby={error ? `${id}-error` : undefined}
        {...input}
      />
      {error && (
        <p className="error" id={`${id}-error`}>
          {error}
        </p>
      )}
    </div>
  )
}

export default function App() {
  const [name, setName] = useState('')
  const [file, setFile] = useState(null)
  const [offer, setOffer] = useState(handedOver)
  // The skills the backend found, and the offer it found them in
  const [named, setNamed] = useState({ offer: '', skills: [] })
  const [removed, setRemoved] = useState([])
  const [errors, setErrors] = useState({})
  const [checking, setChecking] = useState(false)
  const [opening, setOpening] = useState(false)
  const [openedLink, setOpenedLink] = useState(null)
  const [failure, setFailure] = useState(null)
  const [result, setResult] = useState(null)
  const [hasSaved, setHasSaved] = useState(() => savedCvs().length > 0)
  const [deleting, setDeleting] = useState(false)
  const [deleteProblem, setDeleteProblem] = useState(null)
  const [deleted, setDeleted] = useState(false)
  const failureRef = useRef(null)
  const deletedRef = useRef(null)
  const offerRef = useRef(null)
  const focusNext = useRef(null)
  // Only the newest link may fill the field. Editing the field drops a link that is still opening.
  const openingNow = useRef(0)

  const link = linkIn(offer)
  const reading = !link && offer.trim() !== '' && named.offer !== offer
  const withoutRemoved = (found) => found.filter((skill) => !removed.includes(skill.name))
  const skills = link || reading ? [] : withoutRemoved(named.skills)
  const slowOffer = useSlow(opening || reading, offer)
  const slowCheck = useSlow(checking)

  // Coming back from a result, start at the field that needs changing
  useEffect(() => {
    if (result || !focusNext.current) return
    document.getElementById(focusNext.current).focus()
    focusNext.current = null
  }, [result])

  useEffect(() => {
    if (failure) failureRef.current.focus()
  }, [failure])

  useEffect(() => {
    if (deleted) deletedRef.current.focus()
  }, [deleted])

  // Look for skills once the typing stops. A newer text drops the answer to an older one.
  useEffect(() => {
    if (!reading) return
    let current = true
    const start = setTimeout(async () => {
      try {
        const found = await findSkills(offer)
        if (current) setNamed({ offer, skills: found })
      } catch (error) {
        if (current) setNamed({ offer, skills: [], problem: error.message })
      }
    }, PAUSE)
    return () => {
      current = false
      clearTimeout(start)
    }
  }, [offer, reading])

  function changeOffer(text) {
    openingNow.current += 1
    setOpening(false)
    setOpenedLink(null)
    setRemoved([])
    setOffer(text)
    edited('offer')
  }

  // Puts the text of the linked offer in the field, so it can be read and corrected.
  // Returns the text, or null when there is none to use.
  async function openLink(address) {
    const turn = ++openingNow.current
    edited('offer')
    setOpening(true)
    try {
      const text = await readJobLink(address)
      if (turn !== openingNow.current) return null
      setRemoved([])
      setOffer(text)
      setOpenedLink(address)
      return text
    } catch (error) {
      if (turn === openingNow.current) {
        setErrors((current) => ({ ...current, offer: error.message }))
        offerRef.current.focus()
      }
      return null
    } finally {
      if (turn === openingNow.current) setOpening(false)
    }
  }

  // A link pasted on the landing page is opened as soon as this page shows
  const openHandedOver = useEffectEvent(() => {
    if (link) openLink(link)
  })
  useEffect(() => {
    const start = setTimeout(openHandedOver)
    return () => clearTimeout(start)
  }, [])

  function edited(field) {
    setFailure(null)
    setDeleted(false)
    setErrors((current) => ({ ...current, [field]: undefined }))
  }

  function chooseFile(next) {
    edited('cv')
    setFile(next)
    setErrors((current) => ({ ...current, cv: fileProblem(next) }))
  }

  async function submit(event) {
    event.preventDefault()
    if (checking || opening || deleting) return
    if (link) {
      openLink(link)
      return
    }
    setFailure(null)
    setDeleted(false)
    let found = named
    if (offer.trim() && (reading || named.problem)) {
      setChecking(true)
      try {
        found = { offer, skills: await findSkills(offer) }
        setNamed(found)
      } catch (error) {
        setFailure(error.message)
        return
      } finally {
        setChecking(false)
      }
    }
    const wanted = withoutRemoved(found.skills)
    const problems = validate({ name, file, offer, named: found.skills, skills: wanted })
    setErrors(problems)
    const [firstProblem] = Object.keys(problems)
    if (firstProblem) {
      document.getElementById(firstProblem).focus()
      return
    }

    setChecking(true)
    try {
      setResult(
        await checkMatch({
          name: name.trim(),
          file,
          title: titleOf(offer),
          skills: wanted,
        }),
      )
    } catch (error) {
      setFailure(error.message)
    } finally {
      setChecking(false)
      setHasSaved(savedCvs().length > 0)
    }
  }

  async function deleteData() {
    setDeleteProblem(null)
    setDeleting(true)
    try {
      await deleteSaved()
      setHasSaved(false)
      setDeleted(true)
      if (result) {
        setResult(null)
        setFile(null)
        setName('')
      }
    } catch (error) {
      setDeleteProblem(error.message)
    } finally {
      setDeleting(false)
    }
  }

  function startAgain(field) {
    if (deleting) return
    focusNext.current = field
    // An edited PDF has to be chosen again: the browser can't send the old copy once it changes
    if (field === 'cv') setFile(null)
    if (field === 'offer') changeOffer('')
    setResult(null)
  }

  let offerStatus = 'CVanner picks out the skills it knows.'
  if (opening) offerStatus = 'Opening the link…'
  else if (link && errors.offer) offerStatus = "CVanner hasn't read this offer yet."
  else if (link) offerStatus = "That's a link. CVanner has to open it to read the offer."
  else if (reading) offerStatus = 'Looking for skills…'
  else if (offer.trim() && named.problem) offerStatus = named.problem
  else if (skills.length > 0) {
    offerStatus = `${skills.length} ${skills.length === 1 ? 'skill' : 'skills'} to check`
  }

  const deleteRow = hasSaved && !checking && (
    <DeleteData
      deleting={deleting}
      error={deleteProblem}
      onDelete={deleteData}
      onCancel={() => setDeleteProblem(null)}
    />
  )

  return (
    <>
      <header className="navbar on-paper">
        <div className="wrap">
          <a className="wordmark" href="/" aria-label="CVanner home">
            <mark>CV</mark>anner
          </a>
          <a className="nav-action" href="/#steps">
            How it works
          </a>
        </div>
      </header>
      <main>
        {result ? (
          <Result
            result={result}
            skills={skills}
            offer={offer}
            onNewCv={() => startAgain('cv')}
            onNewOffer={() => startAgain('offer')}
          >
            {deleteRow}
          </Result>
        ) : (
          <>
            <div className="band on-brand">
              <div className="wrap">
                <h1 className="display">See how your CV matches a job</h1>
                {deleted && (
                  <p className="done" ref={deletedRef} tabIndex={-1}>
                    Your data is deleted.
                  </p>
                )}
              </div>
            </div>
            <form className="wrap" onSubmit={submit} noValidate aria-busy={checking}>
              <div className="sheet on-paper">
                <fieldset className="panel" disabled={checking}>
                  <legend>Your CV</legend>
                  <FileField file={file} error={errors.cv} onChange={chooseFile} />
                  <TextField
                    id="name"
                    label="Your name"
                    autoComplete="name"
                    maxLength={120}
                    value={name}
                    error={errors.name}
                    onChange={(event) => {
                      edited('name')
                      setName(event.target.value)
                    }}
                  />
                </fieldset>

                <fieldset className="panel" disabled={checking}>
                  <legend>The job offer</legend>
                  <div className="field grow">
                    <label className="visually-hidden" htmlFor="offer">
                      Job offer, or a link to it
                    </label>
                    <textarea
                      id="offer"
                      ref={offerRef}
                      rows={11}
                      placeholder="Paste the whole job offer, or a link to it"
                      spellCheck={false}
                      value={offer}
                      aria-invalid={Boolean(errors.offer)}
                      aria-describedby={errors.offer ? 'offer-error offer-found' : 'offer-found'}
                      onChange={(event) => {
                        const text = event.target.value
                        changeOffer(text)
                        const pasted = event.nativeEvent.inputType === 'insertFromPaste'
                        if (pasted && linkIn(text)) openLink(linkIn(text))
                      }}
                    />
                    {errors.offer && (
                      <p className="error" id="offer-error">
                        {errors.offer}
                      </p>
                    )}
                  </div>
                  <div className="found-skills">
                    <div id="offer-found" role="status">
                      <p>{offerStatus}</p>
                      {slowOffer && !checking && <p className="hint">{WAKING}</p>}
                    </div>
                    {openedLink && (
                      <p className="hint">
                        This is the text CVanner found at{' '}
                        <a href={openedLink} target="_blank" rel="noreferrer">
                          the link
                        </a>
                        . Remove anything that isn&apos;t part of the offer.
                      </p>
                    )}
                    {link && !opening && (
                      <div className="link-actions">
                        <button type="button" className="secondary" onClick={() => openLink(link)}>
                          {errors.offer ? 'Try again' : 'Open the link'}
                        </button>
                        {errors.offer && (
                          <a href={link} target="_blank" rel="noreferrer">
                            Open the page in a new tab
                          </a>
                        )}
                      </div>
                    )}
                    {skills.length > 0 && (
                      <ul>
                        {skills.map((skill) => (
                          <li key={skill.name}>
                            {labelOf(skill)}
                            <button
                              type="button"
                              aria-label={`Don't check ${labelOf(skill)}`}
                              onClick={() => {
                                edited('offer')
                                setRemoved((current) => [...current, skill.name])
                                offerRef.current.focus({ preventScroll: true })
                              }}
                            >
                              <svg viewBox="0 0 20 20" aria-hidden="true">
                                <path d="m6 6 8 8M14 6l-8 8" />
                              </svg>
                            </button>
                          </li>
                        ))}
                      </ul>
                    )}
                  </div>
                </fieldset>

                <div className="actions">
                  {failure && (
                    <p className="failure" ref={failureRef} tabIndex={-1} role="alert">
                      {failure}
                    </p>
                  )}
                  <button type="submit" className="primary" aria-disabled={checking || opening}>
                    {checking ? 'Checking your CV…' : 'Check my match'}
                  </button>
                  <p className="hint" role="status">
                    {slowCheck
                      ? WAKING
                      : "Each check saves your name, your CV's text and contact details, and the first line and skills of the job offer in CVanner's database."}
                  </p>
                </div>
                {deleteRow}

                {checking && (
                  <div className="scan" aria-hidden="true">
                    <div className="light" />
                  </div>
                )}
              </div>
            </form>
          </>
        )}
      </main>
    </>
  )
}
