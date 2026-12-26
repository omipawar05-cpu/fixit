import { useEffect, useState } from 'react'
import { call } from './App.jsx'

const values = f => Object.fromEntries(new FormData(f))

export function Services({ token }) {
  const [list, setList] = useState([])
  const [msg, setMsg] = useState('')
  const load = () => call('/my/services', null, 'GET', token).then(setList).catch(e => setMsg(e.message))
  useEffect(() => { load() }, [])

  async function send(path, body, method, done) {
    setMsg('')
    try { await call(path, body, method, token); setMsg(done); await load(); return true }
    catch (e) { setMsg(e.message); return false }
  }
  const save = (e, s) => { e.preventDefault(); send(`/services/${s.id}`, { ...values(e.target), active: s.active }, 'PUT', 'Changes saved.') }
  const toggle = s => send(`/services/${s.id}`, { ...s, active: !s.active }, 'PUT', s.active ? 'Service deactivated.' : 'Service activated.')
  async function add(e) {
    e.preventDefault()
    const form = e.target
    if (await send('/services', values(form), 'POST', 'Service added.')) form.reset()
  }
  const fields = s => <>
    <label>Service name<input name="name" required maxLength="100" defaultValue={s?.name} /></label>
    <label>Starting price (₹)<input name="price" type="number" min="0" step="0.01" required defaultValue={s?.price} /></label>
    <label>Duration (minutes)<input name="minutes" type="number" min="15" max="480" required defaultValue={s?.minutes || 60} /></label>
  </>

  return <>
    {msg && <p role="status">{msg}</p>}
    <div className="grid">{list.map(s =>
      <article key={s.id} className="card">
        <span className={s.active ? 'tag ok' : 'tag'}>{s.active ? 'Active' : 'Inactive'}</span>
        <form onSubmit={e => save(e, s)}>{fields(s)}<button>Save changes</button></form>
        <button className="ghost" onClick={() => toggle(s)}>{s.active ? 'Deactivate' : 'Activate'}</button>
      </article>)}</div>
    <h3>Add a service</h3>
    <form onSubmit={add}>{fields()}<button>Add service</button></form>
  </>
}

export function Profile({ token }) {
  const [place, setPlace] = useState(null)
  const [msg, setMsg] = useState('')
  useEffect(() => { call('/profile', null, 'GET', token).then(setPlace).catch(e => setMsg(e.message)) }, [])
  async function save(e) {
    e.preventDefault()
    const body = values(e.target)
    try { await call('/profile', body, 'PUT', token); setPlace(body); setMsg('Profile saved.') }
    catch (err) { setMsg(err.message) }
  }
  return <>
    {msg && <p role="status">{msg}</p>}
    {place && <form onSubmit={save}>
      <label>Area<input name="area" required maxLength="100" defaultValue={place.area} /></label>
      <label>City<input name="city" required maxLength="100" defaultValue={place.city} /></label>
      <button>Save profile</button>
    </form>}
  </>
}

const DAYS = ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun']
export const hoursText = h => `${DAYS.filter((_, i) => h.days.includes(i + 1)).join(', ')}, ${h.start.slice(0, 5)} to ${h.end.slice(0, 5)}`

export function Hours({ token }) {
  const [hours, setHours] = useState(null)
  const [msg, setMsg] = useState('')
  useEffect(() => { call('/hours', null, 'GET', token).then(setHours).catch(e => setMsg(e.message)) }, [])
  async function save(e) {
    e.preventDefault()
    const f = new FormData(e.target)
    const body = { days: f.getAll('days').map(Number), start: f.get('start'), end: f.get('end') }
    if (!body.days.length) return setMsg('Pick at least one day.')
    try { await call('/hours', body, 'PUT', token); setHours(body); setMsg('Working hours saved.') }
    catch (err) { setMsg(err.message) }
  }
  return <>
    <h3>Working hours</h3>
    {msg && <p role="status">{msg}</p>}
    {hours && <form onSubmit={save}>
      <div className="tabs">{DAYS.map((d, i) => <label key={d} className="check">
        <input type="checkbox" name="days" value={i + 1} defaultChecked={hours.days.includes(i + 1)} /> {d}</label>)}</div>
      <label>From<input type="time" name="start" required defaultValue={hours.start.slice(0, 5)} /></label>
      <label>To<input type="time" name="end" required defaultValue={hours.end.slice(0, 5)} /></label>
      <button>Save hours</button>
    </form>}
  </>
}

export const dayText = d => new Date(`${d}T00:00`).toLocaleDateString('en-IN', { dateStyle: 'medium' })

export function BlockedDates({ token }) {
  const [days, setDays] = useState([])
  const [msg, setMsg] = useState('')
  const load = () => call('/blocked-dates', null, 'GET', token).then(setDays).catch(e => setMsg(e.message))
  useEffect(() => { load() }, [])
  const today = new Date(Date.now() - new Date().getTimezoneOffset() * 60000).toISOString().slice(0, 10)

  async function send(path, body, method) {
    setMsg('')
    try { await call(path, body, method, token); load() }
    catch (e) { setMsg(e.message) }
  }
  function add(e) {
    e.preventDefault()
    send('/blocked-dates', values(e.target), 'POST')
    e.target.reset()
  }

  return <>
    <h3>Days off</h3>
    <p>Customers cannot send new requests for these dates. Existing bookings stay.</p>
    {msg && <p className="error" role="alert">{msg}</p>}
    <form onSubmit={add}>
      <label>Date<input type="date" name="date" min={today} required /></label>
      <button>Block this date</button>
    </form>
    <div className="tabs">{days.map(d =>
      <button key={d} className="ghost" onClick={() => send(`/blocked-dates/${d}`, null, 'DELETE')}>{dayText(d)} (remove)</button>)}</div>
  </>
}
