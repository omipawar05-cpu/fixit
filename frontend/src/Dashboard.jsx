import { useEffect, useState } from 'react'
import { call } from './App.jsx'
import { ReviewForm } from './Reviews.jsx'
import { Book } from './Booking.jsx'
import { Account } from './Account.jsx'
import { Complaints } from './Help.jsx'
import { MyReviews, Notifications, Earnings } from './Extras.jsx'
import { Services, Profile, Hours, BlockedDates } from './ProviderTools.jsx'

const NEXT = {
  PROVIDER: { REQUESTED: [['ACCEPTED', 'Accept'], ['REJECTED', 'Decline']], ACCEPTED: [['IN_PROGRESS', 'Start job']], IN_PROGRESS: [['COMPLETED', 'Mark complete']] },
  CUSTOMER: { REQUESTED: [['CANCELLED', 'Cancel']], ACCEPTED: [['CANCELLED', 'Cancel']] }
}
const TABS = {
  Requests: ['REQUESTED'],
  Upcoming: ['ACCEPTED', 'IN_PROGRESS'],
  Past: ['COMPLETED', 'REJECTED', 'CANCELLED']
}
const when = d => new Date(d).toLocaleString('en-IN', { dateStyle: 'medium', timeStyle: 'short' })
const label = s => s.replace('_', ' ').toLowerCase()

export function Dashboard({ user, onReviewed }) {
  const provider = user.role === 'PROVIDER'
  const [tab, setTab] = useState('Requests')
  const [bookings, setBookings] = useState([])
  const [error, setError] = useState('')
  const [again, setAgain] = useState(null)
  const [unread, setUnread] = useState(0)

  const fail = e => setError(e.status === 401 ? 'Your session ended. Log out and log in again.' : e.message)
  const get = path => call(path, null, 'GET', user.token)
  const load = () => {
    setError('')
    get('/bookings').then(setBookings).catch(fail)
    get('/notifications').then(n => setUnread(n.filter(x => !x.seen).length)).catch(() => {})
  }
  useEffect(load, [])

  async function change(id, status) {
    let query = `status=${status}`
    if (status === 'CANCELLED' || status === 'REJECTED') {
      const reason = window.prompt('Reason (optional)')
      if (reason === null) return
      query += `&reason=${encodeURIComponent(reason.slice(0, 250))}`
    }
    try { await call(`/bookings/${id}?${query}`, null, 'PUT', user.token); load() }
    catch (e) { load(); fail(e) }
  }
  const inTab = name => bookings.filter(b => TABS[name]?.includes(b.status))
  const done = bookings.filter(b => b.status === 'COMPLETED')
  const total = done.reduce((sum, b) => sum + b.price, 0)
  const names = [...Object.keys(TABS), ...(provider ? ['Services', 'Profile', 'Earnings'] : []), 'Reviews', 'Notifications', 'Help', 'Account']

  return <section>
    <div className="bar"><h2>Hello, {user.name}</h2><button className="ghost" onClick={load}>Refresh</button></div>
    <div className="stats">
      <div><b>{inTab('Requests').length}</b>Waiting for reply</div>
      <div><b>{inTab('Upcoming').length}</b>Upcoming jobs</div>
      <div><b>{done.length}</b>Completed</div>
      <div><b>₹{total.toLocaleString('en-IN')}</b>Completed job value</div>
    </div>
    <div className="tabs" role="group">{names.map(n =>
      <button key={n} className="ghost" aria-pressed={tab === n} onClick={() => setTab(n)}>{n}{n === 'Notifications' && unread > 0 && ` (${unread} new)`}{TABS[n] && ` (${inTab(n).length})`}</button>)}</div>
    {error && <p className="error" role="alert">{error}</p>}

    {tab === 'Help' ? <Complaints token={user.token} bookings={bookings} />
    : tab === 'Reviews' ? <MyReviews token={user.token} provider={provider} />
    : tab === 'Notifications' ? <Notifications token={user.token} onRead={() => setUnread(0)} />
    : tab === 'Earnings' ? <Earnings bookings={bookings} />
    : tab === 'Account' ? <Account token={user.token} />
    : tab === 'Services' ? <Services token={user.token} />
    : tab === 'Profile' ? <><Profile token={user.token} /><Hours token={user.token} /><BlockedDates token={user.token} /></> : <>
      {!inTab(tab).length && <div className="empty">No bookings in this tab.</div>}
      <div className="grid">{inTab(tab).map(b =>
        <article key={b.id} className="card">
          <h3>{b.service}</h3><span className="tag">{label(b.status)}</span>
          <p>{when(b.scheduledAt)} · ₹{b.price}</p>
          <p>{b.person}{b.phone && <>, <a href={`tel:${b.phone}`}>{b.phone}</a></>}</p>
          <p>{b.address}</p><p>{b.problem}</p>
          {b.cancelReason && <p><b>Reason:</b> {b.cancelReason}</p>}
          {!provider && TABS.Past.includes(b.status) &&
            <button onClick={() => setAgain({ id: b.providerId, name: b.person })}>Book again</button>}
          <Timeline id={b.id} status={b.status} get={get} />
          <div className="actions">{NEXT[user.role][b.status]?.map(([s, text]) =>
            <button key={s} onClick={() => change(b.id, s)}>{text}</button>)}</div>
          {!provider && b.status === 'COMPLETED' && (b.reviewed ? <p>Reviewed. Thank you.</p>
            : <ReviewForm id={b.id} token={user.token} onDone={() => { load(); onReviewed() }} />)}
        </article>)}</div>
    </>}
    {again && <Book p={again} token={user.token} onClose={() => setAgain(null)}
      onDone={() => { setAgain(null); setTab('Requests'); load() }} />}
  </section>
}

function Timeline({ id, status, get }) {
  const [open, setOpen] = useState(false)
  const [steps, setSteps] = useState([])
  useEffect(() => { if (open) get(`/bookings/${id}/history`).then(setSteps).catch(() => setSteps([])) }, [open, status])
  return <div>
    <button className="ghost" aria-expanded={open} onClick={() => setOpen(!open)}>{open ? 'Hide timeline' : 'Show timeline'}</button>
    {open && <ol className="timeline">{steps.map((s, i) => <li key={i}><b>{label(s.status)}</b><br />{when(s.at)}</li>)}</ol>}
  </div>
}
