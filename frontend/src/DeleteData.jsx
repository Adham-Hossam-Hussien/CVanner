import { useEffect, useRef, useState } from 'react'
import { useSlow } from './slow.js'
import { WAKING } from './waiting.js'

export default function DeleteData({ deleting, error, onDelete, onCancel }) {
  const [asking, setAsking] = useState(false)
  const questionRef = useRef(null)
  const startRef = useRef(null)
  const cancelled = useRef(false)
  const slow = useSlow(deleting)

  useEffect(() => {
    if (asking) questionRef.current.focus()
    else if (cancelled.current) startRef.current.focus()
    cancelled.current = false
  }, [asking])

  if (!asking) {
    return (
      <div className="actions">
        <p className="hint">
          CVanner saved your name, contact details and the text of your CV. You can delete them here,
          in this browser, at any time.
        </p>
        <button type="button" className="quiet" ref={startRef} onClick={() => setAsking(true)}>
          Delete my data
        </button>
      </div>
    )
  }

  return (
    <div className="actions" role="group" aria-labelledby="delete-question">
      <p className="question" id="delete-question" ref={questionRef} tabIndex={-1}>
        Delete every CV and result you saved from this browser? You can&apos;t undo this.
      </p>
      {error && (
        <p className="failure" role="alert">
          {error}
        </p>
      )}
      <button
        type="button"
        className="primary danger"
        aria-disabled={deleting}
        onClick={() => !deleting && onDelete()}
      >
        {deleting ? 'Deleting…' : 'Delete my data'}
      </button>
      <button
        type="button"
        className="secondary"
        disabled={deleting}
        onClick={() => {
          cancelled.current = true
          setAsking(false)
          onCancel()
        }}
      >
        Keep my data
      </button>
      <p className="hint" role="status">
        {slow && WAKING}
      </p>
    </div>
  )
}
