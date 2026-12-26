import { useEffect, useState } from 'react'
import { call } from './App.jsx'
import { Stars } from './Reviews.jsx'

export function MyReviews({ token, provider }) {
  const [list, setList] = useState([])
  const [msg, setMsg] = useState('')
  const load = () => call('/my/reviews', null, 'GET', token).then(setList).catch(e => setMsg(e.message))
  useEffect(() => { load() }, [])
  async function reply(e, id) {
    e.preventDefault()
    try { await call(`/reviews/${id}/reply`, Object.fromEntries(new FormData(e.target)), 'PUT', token); load() }
    catch (err) { setMsg(err.message) }
  }
  return <>
    {msg && <p className="error">{msg}</p>}
    {!list.length && <div className="empty">No reviews yet.</div>}
    <div className="grid">{list.map(r => <article key={r.id} className="card">
      <h3>{r.person}</h3><p>{r.service}</p><p><Stars n={r.stars} /></p><p>{r.comment}</p>
      {r.reply && <p><b>Reply:</b> {r.reply}</p>}
      {provider && !r.reply && <form onSubmit={e => reply(e, r.id)}>
        <label>Your reply<input name="reply" required maxLength="250" /></label><button>Send reply</button></form>}
    </article>)}</div>
  </>
}

export function Notifications({ token, onRead }) {
  const [list, setList] = useState([])
  useEffect(() => {
    call('/notifications', null, 'GET', token).then(d => {
      setList(d)
      return call('/notifications/read', null, 'PUT', token).then(onRead)
    }).catch(() => {})
  }, [])
  if (!list.length) return <div className="empty">No notifications yet.</div>
  return <>{list.map(n => <blockquote key={n.id}>
    {n.seen ? n.message : <b>{n.message}</b>}<br />
    <small>{new Date(n.createdAt).toLocaleString('en-IN', { dateStyle: 'medium', timeStyle: 'short' })}</small>
  </blockquote>)}</>
}

export function Earnings({ bookings }) {
  const done = bookings.filter(b => b.status === 'COMPLETED')
  const group = key => Object.entries(done.reduce((all, b) => {
    const k = key(b)
    all[k] = all[k] || { jobs: 0, value: 0 }
    all[k].jobs++; all[k].value += b.price
    return all
  }, {}))
  const rows = list => list.map(([name, x]) =>
    <p key={name}><b>{name}</b>: {x.jobs} job(s), ₹{x.value.toLocaleString('en-IN')}</p>)
  if (!done.length) return <div className="empty">No completed jobs yet.</div>
  return <>
    <p>Estimates based on the listed price of completed jobs. FixIt does not process payments.</p>
    <h3>By month</h3>
    {rows(group(b => new Date(b.scheduledAt).toLocaleString('en-IN', { month: 'long', year: 'numeric' })))}
    <h3>Most booked services</h3>
    {rows(group(b => b.service).sort((a, b) => b[1].jobs - a[1].jobs).slice(0, 5))}
  </>
}
