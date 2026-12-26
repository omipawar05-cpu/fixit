import { useEffect, useState } from 'react'
import { call } from './App.jsx'

const FAQ = [
  ['How do I book?', 'Sign up as a customer, pick a verified provider and send a request. They accept or decline it.'],
  ['Does FixIt take payments?', 'No. Agree the price and pay the provider directly.'],
  ['When do I see the phone number?', 'While a job is accepted or in progress.'],
  ['How do I report a problem?', 'Open Dashboard, then Help, and choose the booking.']
]
export const Faq = () => <section id="help"><h2>Help</h2>
  {FAQ.map(([q, a]) => <details key={q}><summary><b>{q}</b></summary><p>{a}</p></details>)}</section>

export function Complaints({ token, bookings, admin }) {
  const [list, setList] = useState([])
  const [msg, setMsg] = useState('')
  const load = () => call(admin ? '/admin/complaints' : '/complaints', null, 'GET', token).then(setList).catch(e => setMsg(e.message))
  useEffect(() => { load() }, [])
  async function send(e, path, method) {
    e.preventDefault()
    const form = e.target
    try { await call(path, Object.fromEntries(new FormData(form)), method, token); form.reset(); setMsg('Sent.'); load() }
    catch (err) { setMsg(err.message) }
  }
  return <>
    <h3>{admin ? 'Complaints' : 'Report a problem'}</h3>
    {msg && <p role="status">{msg}</p>}
    {!admin && <form onSubmit={e => send(e, '/complaints', 'POST')}>
      <label>Booking<select name="bookingId" required>{bookings.map(b =>
        <option key={b.id} value={b.id}>#{b.id} {b.service} with {b.person}</option>)}</select></label>
      <label>What happened?<textarea name="message" required maxLength="500" rows="3" /></label>
      <button disabled={!bookings.length}>Send complaint</button>
    </form>}
    {!list.length && <p>No complaints.</p>}
    {list.map(c => <blockquote key={c.id}><b>Booking #{c.bookingId}</b><p>{c.message}</p>
      {c.response ? <p><b>Admin:</b> {c.response}</p> : admin
        ? <form onSubmit={e => send(e, `/admin/complaints/${c.id}`, 'PUT')}>
            <label>Response<input name="response" required maxLength="500" /></label><button>Reply</button></form>
        : <p><small>Waiting for a reply</small></p>}
    </blockquote>)}
  </>
}
