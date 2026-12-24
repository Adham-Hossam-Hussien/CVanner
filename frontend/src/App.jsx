import { useEffect, useRef, useState } from 'react'
import { checkMatch } from './api.js'
import FileField from './FileField.jsx'
import Result from './Result.jsx'
import { KNOWN_SKILLS, findSkills, includesSkill } from './skills.js'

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

function validate({ name, file, offer, skills }) {
  const errors = {}
  const cv = fileProblem(file)
  if (cv) errors.cv = cv
  if (!name.trim()) errors.name = 'Enter your name.'
  if (!offer.trim()) {
    errors.offer = 'Paste the job offer.'
  } else if (findSkills(offer).length === 0) {
    errors.offer = `This offer doesn't name any of the ${KNOWN_SKILLS.length} skills CVanner knows, so there's nothing to check yet.`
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
  const [removed, setRemoved] = useState([])
  const [errors, setErrors] = useState({})
  const [checking, setChecking] = useState(false)
  const [failure, setFailure] = useState(null)
  const [result, setResult] = useState(null)
  const failureRef = useRef(null)
  const offerRef = useRef(null)
  const focusNext = useRef(null)

  const skills = findSkills(offer).filter((skill) => !includesSkill(removed, skill))

  // Coming back from a result, start at the field that needs changing
  useEffect(() => {
    if (result || !focusNext.current) return
    document.getElementById(focusNext.current).focus()
    focusNext.current = null
  }, [result])

  useEffect(() => {
    if (failure) failureRef.current.focus()
  }, [failure])

  function edited(field) {
    setFailure(null)
    setErrors((current) => ({ ...current, [field]: undefined }))
  }

  function chooseFile(next) {
    edited('cv')
    setFile(next)
    setErrors((current) => ({ ...current, cv: fileProblem(next) }))
  }

  async function submit(event) {
    event.preventDefault()
    if (checking) return
    const problems = validate({ name, file, offer, skills })
    setErrors(problems)
    setFailure(null)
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
          skills,
        }),
      )
    } catch (error) {
      setFailure(error.message)
    } finally {
      setChecking(false)
    }
  }

  function startAgain(field) {
    focusNext.current = field
    // An edited PDF has to be chosen again: the browser can't send the old copy once it changes
    if (field === 'cv') setFile(null)
    if (field === 'offer') {
      setOffer('')
      setRemoved([])
    }
    setResult(null)
  }

  return (
    <>
      <header className="navbar on-brand">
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
          />
        ) : (
          <>
            <div className="band on-brand">
              <div className="wrap">
                <h1 className="display">See how your CV matches a job</h1>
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
                      Job offer
                    </label>
                    <textarea
                      id="offer"
                      ref={offerRef}
                      rows={11}
                      placeholder="Paste the whole job offer here"
                      spellCheck={false}
                      value={offer}
                      aria-invalid={Boolean(errors.offer)}
                      aria-describedby={errors.offer ? 'offer-error offer-found' : 'offer-found'}
                      onChange={(event) => {
                        edited('offer')
                        setRemoved([])
                        setOffer(event.target.value)
                      }}
                    />
                    {errors.offer && (
                      <p className="error" id="offer-error">
                        {errors.offer}
                      </p>
                    )}
                  </div>
                  <div className="found-skills">
                    <p id="offer-found" role="status">
                      {skills.length > 0
                        ? `${skills.length} ${skills.length === 1 ? 'skill' : 'skills'} to check`
                        : `CVanner picks out the ${KNOWN_SKILLS.length} skills it knows.`}
                    </p>
                    {skills.length > 0 && (
                      <ul>
                        {skills.map((skill) => (
                          <li key={skill}>
                            {skill}
                            <button
                              type="button"
                              aria-label={`Don't check ${skill}`}
                              onClick={() => {
                                edited('offer')
                                setRemoved((current) => [...current, skill])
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
                  <button type="submit" className="primary" aria-disabled={checking}>
                    {checking ? 'Checking your CV…' : 'Check my match'}
                  </button>
                  <p className="hint">
                    Each check saves your name, your CV&apos;s text and contact details, and the
                    first line and skills of the job offer in CVanner&apos;s database.
                  </p>
                </div>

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
