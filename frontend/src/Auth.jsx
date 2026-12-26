import { useEffect, useState } from 'react'
import { Modal, call, TRADES } from './App.jsx'

export function Auth({ start, onClose, onDone }) {
  const [mode, setMode] = useState(start)
  const [role, setRole] = useState('CUSTOMER')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const joining = mode === 'register'

  async function submit(e) {
    e.preventDefault(); setBusy(true); setError('')
    try {
      onDone(await call(`/auth/${mode}`, Object.fromEntries(new FormData(e.target))))
    } catch (err) {
      setError(err.message); setBusy(false)
    }
  }

  return <Modal title={joining ? 'Create account' : 'Log in'} onClose={onClose}>
    <form onSubmit={submit}>
      {joining && <>
        <label>I am a<select name="role" value={role} onChange={e => setRole(e.target.value)}>
          <option value="CUSTOMER">Customer</option><option value="PROVIDER">Service provider</option></select></label>
        <label>Name<input name="name" required /></label>
        <label>Phone<input name="phone" inputMode="numeric" pattern="[0-9]{10}" title="10 digits" required /></label>
        {role === 'PROVIDER' && <>
          <label>Trade<select name="trade">{TRADES.map(([t]) => <option key={t} value={t.toUpperCase()}>{t}</option>)}</select></label>
          <label>Area<input name="area" required /></label>
          <label>City<input name="city" required /></label>
        </>}
      </>}
      <label>Email<input name="email" type="email" required /></label>
      <label>Password<input name="password" type="password" minLength={joining ? 8 : undefined} required /></label>
      {error && <p className="error" role="alert">{error}</p>}
      <button disabled={busy}>{busy ? 'Please wait…' : joining ? 'Create account' : 'Log in'}</button>
    </form>
    <button className="ghost" onClick={() => { setMode(joining ? 'login' : 'register'); setError('') }}>
      {joining ? 'I already have an account' : 'Create a new account'}</button>
  </Modal>
}

export function Admin({ token, onChange, onExpired }) {
  const [error, setError] = useState('')
  const [pending, setPending] = useState([])
  const fail = e => e.status === 401 ? onExpired() : setError(e.message)
  const load = () => { call('/admin/providers', null, 'GET', token).then(setPending).catch(fail) }
  useEffect(load, [])
  const decide = (id, status) => call(`/admin/providers/${id}?status=${status}`, null, 'PUT', token)
    .then(() => { load(); onChange() }).catch(fail)

  return <section>
    <h2>Waiting for verification ({pending.length})</h2>
    <p>Check each person before verifying.</p>
    {error && <p className="error" role="alert">{error}</p>}
    <div className="grid">{pending.map(p =>
      <article key={p.id} className="card">
        <h3>{p.name}</h3>
        <p>{p.category}, {p.area}, {p.city}</p>
        <p><a href={`tel:${p.phone}`}>{p.phone}</a></p>
        <div className="actions">
          <button onClick={() => decide(p.id, 'VERIFIED')}>Verify</button>
          <button className="ghost" onClick={() => decide(p.id, 'REJECTED')}>Reject</button>
        </div>
      </article>)}</div>
  </section>
}
