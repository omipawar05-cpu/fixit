import { useEffect, useState } from 'react'
import { call } from './App.jsx'

const values = f => Object.fromEntries(new FormData(f))

export function Account({ token }) {
  const [me, setMe] = useState(null)
  const [msg, setMsg] = useState('')
  useEffect(() => { call('/account', null, 'GET', token).then(setMe).catch(e => setMsg(e.message)) }, [])

  async function send(e, path, done, clear) {
    e.preventDefault()
    const form = e.target
    try { await call(path, values(form), 'PUT', token); setMsg(done); if (clear) form.reset() }
    catch (err) { setMsg(err.message) }
  }

  return <>
    <h3>My details</h3>
    {msg && <p role="status">{msg}</p>}
    {me && <form onSubmit={e => send(e, '/account', 'Details saved. A new name shows in the top bar after you log in again.')}>
      <p>Email: {me.email}</p>
      <label>Name<input name="name" required maxLength="100" defaultValue={me.name} /></label>
      <label>Phone<input name="phone" required pattern="[0-9]{10}" title="10 digits" defaultValue={me.phone} /></label>
      <label>Address<input name="address" maxLength="255" defaultValue={me.address || ''} /></label>
      <button>Save details</button>
    </form>}
    <h3>Change password</h3>
    <form onSubmit={e => send(e, '/account/password', 'Password changed.', true)}>
      <label>Current password<input type="password" name="current" required /></label>
      <label>New password<input type="password" name="next" required minLength="8" /></label>
      <button>Change password</button>
    </form>
  </>
}
