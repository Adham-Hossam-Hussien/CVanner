import { useEffect, useRef } from 'react'
import { labelOf, splitBySkill } from './skills.js'

const Found = () => (
  <svg viewBox="0 0 20 20" aria-hidden="true">
    <path d="m4 10.5 4 4 8-9" />
  </svg>
)

const Missing = () => (
  <svg viewBox="0 0 20 20" aria-hidden="true">
    <circle cx="10" cy="10" r="6.5" />
  </svg>
)

function summary(found, total) {
  if (total === 1) {
    return found ? 'Your CV names the one skill we checked.' : "Your CV doesn't name the one skill we checked."
  }
  if (found === total) return `Your CV names all ${total} skills we checked.`
  if (found === 0) return `Your CV names none of the ${total} skills we checked.`
  return `Your CV names ${found} of the ${total} skills we checked.`
}

export default function Result({ result, skills, offer, onNewCv, onNewOffer, children }) {
  const headingRef = useRef(null)
  const isFound = (skill) => result.found.includes(skill.name)
  const found = skills.filter(isFound)
  const missing = skills.filter((skill) => !isFound(skill))

  useEffect(() => {
    headingRef.current.focus({ preventScroll: true })
    window.scrollTo(0, 0)
  }, [])

  return (
    <>
      <div className="band on-brand">
        <div className="wrap verdict">
          <h1 className="score" ref={headingRef} tabIndex={-1}>
            {Math.round(result.score)}% <span>match</span>
          </h1>
          <div>
            <p>{summary(found.length, skills.length)}</p>
            <div className="meter" aria-hidden="true">
              {[...found, ...missing].map((skill, index) => (
                <span key={skill.name} data-found={isFound(skill)} style={{ '--i': Math.min(index, 12) }} />
              ))}
            </div>
          </div>
        </div>
      </div>

      <div className="wrap">
        <div className="sheet on-paper">
          <div className="panel">
            {missing.length > 0 ? (
              <section aria-labelledby="missing">
                <h2 id="missing">Missing from your CV</h2>
                <ul className="missing-list">
                  {missing.map((skill) => (
                    <li key={skill.name}>
                      <Missing />
                      {labelOf(skill)}
                    </li>
                  ))}
                </ul>
                <p className="advice">
                  If you have {missing.length === 1 ? 'this skill' : 'any of these'}, write the
                  name in your CV as it&apos;s shown here.
                </p>
              </section>
            ) : (
              <section aria-labelledby="missing">
                <h2 id="missing">Nothing is missing</h2>
                <p className="advice">
                  The score only covers skills. Read the offer again for experience, languages and
                  anything else it asks for.
                </p>
              </section>
            )}
            {found.length > 0 && (
              <section aria-labelledby="found">
                <h2 id="found">In your CV</h2>
                <ul className="found-list">
                  {found.map((skill) => (
                    <li key={skill.name}>
                      <Found />
                      <span className="mark match">{labelOf(skill)}</span>
                    </li>
                  ))}
                </ul>
              </section>
            )}
          </div>

          <section className="panel" aria-labelledby="marked">
            <h2 id="marked">The job offer, marked up</h2>
            <div className="marked-offer" role="region" aria-labelledby="marked" tabIndex={0}>
              {splitBySkill(offer.trim(), skills).map(({ text, skill }, index) => {
                if (!skill) return text
                return (
                  <span key={index} className={isFound(skill) ? 'mark match' : 'mark missing'}>
                    {text}
                  </span>
                )
              })}
            </div>
            <p className="hint key">
              {found.length > 0 && (
                <span>
                  <span className="mark match">Green</span> is in your CV.
                </span>
              )}
              {missing.length > 0 && (
                <span>
                  <span className="mark missing">Red</span> is missing.
                </span>
              )}
            </p>
          </section>

          <div className="actions">
            <button type="button" className="primary" onClick={onNewCv}>
              Check an updated CV
            </button>
            <button type="button" className="secondary" onClick={onNewOffer}>
              Try another job offer
            </button>
          </div>
          {children}
        </div>
      </div>
    </>
  )
}
