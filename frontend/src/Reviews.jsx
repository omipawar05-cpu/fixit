import { useEffect, useState } from 'react'
import { Modal, call } from './App.jsx'

export const Stars = ({ n }) => <span className="stars" aria-label={`${n} out of 5`}>
  {'★★★★★'.slice(0, Math.round(n))}<i>{'★★★★★'.slice(Math.round(n))}</i></span>

export function ReviewList({ p, onClose }) {
  const [items, setItems] = useState(null)
  const [error, setError] = useState('')
  useEffect(() => { call(`/providers/${p.id}/reviews`).then(setItems).catch(e => setError(e.message)) }, [])
  return <Modal side title={p.name} onClose={onClose}>
    {error && <p className="error">{error}</p>}
    {!items && !error && <p>Loading…</p>}
    {items?.length === 0 && <p>No reviews yet.</p>}
    {items?.map(r => <blockquote key={r.id}><Stars n={r.stars} /> <b>{r.author}</b><p>{r.comment}</p>{r.reply && <p><b>Reply:</b> {r.reply}</p>}</blockquote>)}
  </Modal>
}

export function ReviewForm({ id, token, onDone }) {
  const [error, setError] = useState('')
  async function submit(e) {
    e.preventDefault()
    try {
      await call(`/bookings/${id}/review`, Object.fromEntries(new FormData(e.target)), 'POST', token)
      onDone()
    } catch (err) { setError(err.message) }
  }
  return <form onSubmit={submit}>
    <label>Rating<select name="stars">{[5, 4, 3, 2, 1].map(n => <option key={n} value={n}>{n} stars</option>)}</select></label>
    <label>Comment<input name="comment" maxLength="250" /></label>
    {error && <p className="error" role="alert">{error}</p>}
    <button>Post review</button>
  </form>
}
