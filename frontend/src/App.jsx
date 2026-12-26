import { useEffect, useRef, useState } from 'react'
import { Auth, Admin } from './Auth.jsx'
import { Book } from './Booking.jsx'
import { Dashboard } from './Dashboard.jsx'
import { Account } from './Account.jsx'
import { Faq, Complaints } from './Help.jsx'
import { useRecent, Compare } from './Discover.jsx'
import { Stars, ReviewList } from './Reviews.jsx'

const API = (import.meta.env.VITE_API_URL || 'http://localhost:8080') + '/api'
export const TRADES = [
  ['Electrician', '⚡', 'Wiring, fans, switchboards'],
  ['Plumber', '🚰', 'Leaks, taps, tanks'],
  ['Mechanic', '🔧', 'Bikes, cars, breakdowns'],
  ['Technician', '🛠️', 'AC, fridge, washing machine']
]

export async function call(path, body, method = body ? 'POST' : 'GET', token) {
  const headers = {}
  if (body) headers['Content-Type'] = 'application/json'
  if (token) headers.Authorization = `Bearer ${token}`
  const res = await fetch(API + path, { method, headers, body: body ? JSON.stringify(body) : undefined })
  const text = await res.text()
  const data = text ? JSON.parse(text) : null
  if (!res.ok) throw Object.assign(new Error(data?.message ||
    (res.status === 401 ? 'Wrong email or password, or your session ended.' : 'Request failed. Check the details.')), { status: res.status })
  return data
}

export function Modal({ title, onClose, side, children }) {
  const ref = useRef()
  useEffect(() => { ref.current.showModal() }, [])
  return <dialog ref={ref} className={side ? 'drawer' : ''} onClose={onClose}>
    <div className="dhead"><h2>{title}</h2><button className="ghost" onClick={onClose}>Close</button></div>
    {children}
  </dialog>
}

export default function App() {
  const [trade, setTrade] = useState('')
  const [place, setPlace] = useState('')
  const [onlyVerified, setOnly] = useState(false)
  const [list, setList] = useState([])
  const [state, setState] = useState('loading')
  const [auth, setAuth] = useState(null)
  const [booking, setBooking] = useState(null)
  const [viewing, setViewing] = useState(null)
  const [byRating, setByRating] = useState(false)
  const [user, setUser] = useState(() => JSON.parse(localStorage.getItem('fixit') || 'null'))
  const [tick, setTick] = useState(0)

  useEffect(() => {
    let live = true
    setState('loading')
    const t = setTimeout(() => call(`/providers?${new URLSearchParams({ category: trade, place })}`)
      .then(d => { if (live) { setList(d); setState('ok') } })
      .catch(() => live && setState('error')), 300)
    return () => { live = false; clearTimeout(t) }
  }, [trade, place, tick])

  const shown = list.filter(p => !onlyVerified || p.verified)
  if (byRating) shown.sort((a, b) => b.rating - a.rating)
  const [hash, setHash] = useState(window.location.hash)
  useEffect(() => {
    const change = () => setHash(window.location.hash)
    window.addEventListener('hashchange', change)
    return () => window.removeEventListener('hashchange', change)
  }, [])
  const dash = user && hash === '#dashboard'
  const [favs, setFavs] = useState([])
  const [onlyFavs, setOnlyFavs] = useState(false)
  const customer = user?.role === 'CUSTOMER'
  useEffect(() => {
    if (!customer) { setFavs([]); setOnlyFavs(false); return }
    call('/favourites', null, 'GET', user.token).then(setFavs).catch(() => {})
  }, [user])
  const toggleFav = id => {
    const has = favs.includes(id)
    call(`/favourites/${id}`, null, has ? 'DELETE' : 'PUT', user.token)
      .then(() => setFavs(f => has ? f.filter(x => x !== id) : [...f, id])).catch(() => {})
  }
  const [recent, seen] = useRecent()
  const [picked, setPicked] = useState([])
  const [comparing, setComparing] = useState(false)
  const refresh = () => setTick(t => t + 1)
  const signIn = u => { localStorage.setItem('fixit', JSON.stringify(u)); setUser(u); setAuth(null); if (u.role !== 'CUSTOMER') window.location.hash = 'dashboard' }
  const signOut = () => { localStorage.removeItem('fixit'); setUser(null) }

  return <>
    <nav><a className="logo" href="#top">Fix<b>It</b></a>
      <a href="#results">Find help</a><a href="#trust">Stay safe</a><a href="#help">Help</a>{user && <a className="dashlink" href="#dashboard">Dashboard</a>}
      {user ? <><span>{user.name}</span><button className="ghost" onClick={signOut}>Log out</button></>
        : <><button className="ghost" onClick={() => setAuth('login')}>Log in</button>
            <button onClick={() => setAuth('register')}>Sign up</button></>}</nav>

    {dash ? (user.role === 'ADMIN'
      ? <><Admin token={user.token} onChange={refresh} onExpired={() => { signOut(); setAuth('login') }} /><section><Complaints token={user.token} admin /><Account token={user.token} /></section></>
      : <Dashboard key={user.token} user={user} onReviewed={refresh} />) : <>
    <header id="top">
      <div>
        <h1>Something broke? Find who can fix it.</h1>
        <p>Find local repair people, see who is verified, then book a visit.</p>
        <label className="search">Your area or city
          <input value={place} onChange={e => setPlace(e.target.value)} list="places" placeholder="Gokhale Nagar" />
        </label>
        <a className="cta" href="#results">See who you can book</a>
      </div>
      <div className="board" role="group" aria-label="Choose a trade">
        {TRADES.map(([name, icon, hint]) =>
          <button key={name} className="switch" aria-pressed={trade === name} onClick={() => setTrade(trade === name ? '' : name)}>
            <span className="icon" aria-hidden="true">{icon}</span><strong>{name}</strong><small>{hint}</small><span className="led" />
          </button>)}
      </div>
    </header>

    <main id="results">
      <div className="bar">
        <h2>{trade ? `${trade}s` : 'All repair people'}{state === 'ok' && ` (${shown.length})`}</h2>
        <label className="check"><input type="checkbox" checked={onlyVerified} onChange={e => setOnly(e.target.checked)} /> Verified only</label>
        {customer && <label className="check"><input type="checkbox" checked={onlyFavs} onChange={e => setOnlyFavs(e.target.checked)} /> Favourites only</label>}
        <label className="check"><input type="checkbox" checked={byRating} onChange={e => setByRating(e.target.checked)} /> Highest rated first</label>
      </div>

      <datalist id="places">{[...new Set(list.flatMap(p => [p.area, p.city]))].map(x => <option key={x} value={x} />)}</datalist>
      {recent.some(id => list.some(p => p.id === id)) && <p>Recently viewed: {recent.map(id => list.find(p => p.id === id)).filter(Boolean).map(p =>
        <button key={p.id} className="ghost" onClick={() => setViewing(p)}>{p.name}</button>)}</p>}
      {customer && picked.length > 1 && <button onClick={() => setComparing(true)}>Compare {picked.length} providers</button>}
      {state === 'loading' && <div className="grid">{[1, 2, 3].map(i => <div key={i} className="card skeleton" />)}</div>}
      {state === 'error' && <div className="empty"><p>Cannot reach the server. Check that the backend is running.</p><button onClick={refresh}>Try again</button></div>}
      {state === 'ok' && !shown.length && <div className="empty"><p>No matches here yet.</p>
        <button onClick={() => { setTrade(''); setPlace(''); setOnly(false) }}>Clear filters</button></div>}
      {state === 'ok' && <div className="grid">{shown.filter(p => !onlyFavs || favs.includes(p.id)).map(p =>
        <article key={p.id} className="card">
          <div className="who"><span className="avatar">{p.name[0].toUpperCase()}</span>
            <div><h3>{p.name}</h3><span>{p.category}</span></div></div>
          <span className={p.verified ? 'tag ok' : 'tag'}>{p.verified ? '✔ Verified' : 'Not yet verified'}</span>
          <p>📍 {p.area}, {p.city}</p>
          <p>{p.reviewCount ? <><Stars n={p.rating} /> {p.rating.toFixed(1)} ({p.reviewCount})</> : 'No reviews yet'}</p>
          {customer && <button className="ghost" aria-pressed={favs.includes(p.id)} onClick={() => toggleFav(p.id)}>
            {favs.includes(p.id) ? '♥ Saved' : '♡ Save'}</button>}
          {customer && <label className="check"><input type="checkbox" checked={picked.includes(p.id)}
            disabled={!picked.includes(p.id) && picked.length === 3}
            onChange={() => setPicked(x => x.includes(p.id) ? x.filter(i => i !== p.id) : [...x, p.id])} /> Compare</label>}
          <div className="actions">{p.reviewCount > 0 && <button className="ghost" onClick={() => { seen(p.id); setViewing(p) }}>Reviews</button>}
            {p.verified && (!user || user.role === 'CUSTOMER') &&
              <button onClick={() => user ? (seen(p.id), setBooking(p)) : setAuth('login')}>Book</button>}</div>
        </article>)}</div>}
    </main>

    <Faq />
    <section id="trust">
      <h2>Before you let someone in</h2>
      <div className="grid">
        <div><h3>Check the badge</h3><p>Verified means the FixIt admin has checked this listing.</p></div>
        <div><h3>Agree on the price</h3><p>Ask for the visit charge and an estimate before work starts.</p></div>
        <div><h3>Pay after the work</h3><p>Test the repair first, and keep a bill for replaced parts.</p></div>
      </div>
    </section>
    </>}
    <footer>FixIt, repair and service discovery</footer>

    {viewing && <ReviewList p={viewing} onClose={() => setViewing(null)} />}
    {comparing && customer && <Compare people={list.filter(p => picked.includes(p.id))} token={user.token} onClose={() => setComparing(false)} />}
    {booking && user && <Book p={booking} token={user.token} onClose={() => setBooking(null)}
      onDone={() => { setBooking(null); refresh() }} />}
    {auth && <Auth start={auth} onClose={() => setAuth(null)} onDone={signIn} />}
  </>
}
