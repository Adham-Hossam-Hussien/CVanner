import { useState } from 'react'

const fileSize = (bytes) =>
  bytes < 1024 * 1024
    ? `${Math.max(1, Math.round(bytes / 1024))} KB`
    : `${(bytes / 1024 / 1024).toFixed(1)} MB`

export default function FileField({ file, error, onChange }) {
  const [dragging, setDragging] = useState(false)

  function drop(event) {
    event.preventDefault()
    setDragging(false)
    if (event.dataTransfer.files[0]) onChange(event.dataTransfer.files[0])
  }

  return (
    <div className="field grow">
      <label
        className="file"
        data-dragging={dragging}
        data-chosen={Boolean(file)}
        data-invalid={Boolean(error)}
        onDragOver={(event) => {
          event.preventDefault()
          setDragging(true)
        }}
        onDragLeave={() => setDragging(false)}
        onDrop={drop}
      >
        <span className="visually-hidden" id="cv-label">Your CV</span>
        <span className="pdf-lines" aria-hidden="true" />
        <input
          id="cv"
          className="visually-hidden"
          type="file"
          accept="application/pdf,.pdf"
          aria-labelledby="cv-label cv-name"
          aria-invalid={Boolean(error)}
          aria-describedby={error ? 'cv-error cv-hint' : 'cv-hint'}
          onChange={(event) => {
            if (event.target.files[0]) onChange(event.target.files[0])
          }}
        />
        <span className="file-name" id="cv-name">
          {file ? file.name : 'Drop your PDF here'}
        </span>
        <span className="file-action">
          {file ? 'Choose another' : 'Choose a file'}
        </span>
        <span className="hint" id="cv-hint">
          {file ? fileSize(file.size) : 'PDF, up to 1 MB'}
        </span>
      </label>
      {error && (
        <p className="error" id="cv-error">
          {error}
        </p>
      )}
    </div>
  )
}
