import { useEffect, useState } from 'react'
import { Modal, call } from './App.jsx'
import { hoursText, dayText } from './ProviderTools.jsx'

const values = f => Object.fromEntries(new FormData(f))
export function Book({ p, token, onClose, onDone }) {
  const [services, setServices] = useState(null)
  const [error, setError] = useState('')
  const [hours, setHours] = useState(null)
  const [off, setOff] = useState([])
  const [address, setAddress] = useState('')
  useEffect(() => { call('/account', null, 'GET', token).then(a => setAddress(a.address || '')).catch(() => {}) }, [])
  useEffect(() => { call(`/providers/${p.id}/blocked-dates`, null, 'GET', token).then(setOff).catch(() => {}) }, [])
  useEffect(() => { call(`/providers/${p.id}/hours`, null, 'GET', token).then(setHours).catch(() => {}) }, [])
  useEffect(() => { call(`/providers/${p.id}/services`, null, 'GET', token).then(setServices).catch(e => setError(e.message)) }, [])

  async function submit(e) {
    e.preventDefault(); setError('')
    try { await call('/bookings', values(e.target), 'POST', token); onDone() }
    catch (err) { setError(err.message) }
  }

  return <Modal title={`Book ${p.name}`} onClose={onClose}>
    {error && <p className="error" role="alert">{error}</p>}
    {hours && <p>Available: {hoursText(hours)}</p>}
    {off.length > 0 && <p>Not available on: {off.map(dayText).join('; ')}</p>}
    {services?.length === 0 && <p>This provider has not added any services yet.</p>}
    {services?.length > 0 && <form onSubmit={submit}>
      <label>Service<select name="serviceId">{services.map(s => <option key={s.id} value={s.id}>{s.name} (₹{s.price})</option>)}</select></label>
      <label>Date and time<input name="scheduledAt" type="datetime-local" required min={new Date(Date.now() - new Date().getTimezoneOffset() * 60000).toISOString().slice(0, 16)} /></label>
      <label>Address<input key={address} name="address" required maxLength="255" defaultValue={address} /></label>
      <label>What is wrong?<textarea name="problem" maxLength="500" rows="3" /></label>
      <button>Send request</button>
    </form>}
  </Modal>
}

