import { useEffect, useState } from 'react'
import { Modal, call } from './App.jsx'

const read = () => { try { return JSON.parse(localStorage.getItem('fixit-recent')) || [] } catch { return [] } }

export function useRecent() {
  const [ids, setIds] = useState(read)
  const seen = id => setIds(old => {
    const next = [id, ...old.filter(x => x !== id)].slice(0, 5)
    try { localStorage.setItem('fixit-recent', JSON.stringify(next)) } catch { /* storage off */ }
    return next
  })
  return [ids, seen]
}

export function Compare({ people, token, onClose }) {
  const [prices, setPrices] = useState({})
  useEffect(() => {
    people.forEach(p => call(`/providers/${p.id}/services`, null, 'GET', token)
      .then(s => setPrices(old => ({ ...old, [p.id]: s.length ? `₹${Math.min(...s.map(x => x.price))}` : 'No services' })))
      .catch(() => {}))
  }, [])
  const rows = [['Trade', p => p.category], ['Area', p => p.area],
    ['Rating', p => p.reviewCount ? p.rating.toFixed(1) : 'None yet'], ['Reviews', p => p.reviewCount],
    ['Lowest price', p => prices[p.id] || '…']]
  return <Modal title="Compare" onClose={onClose}>
    <div style={{ overflowX: 'auto' }}><table cellPadding="8">
      <thead><tr><th />{people.map(p => <th key={p.id}>{p.name}</th>)}</tr></thead>
      <tbody>{rows.map(([label, get]) => <tr key={label}><th align="left">{label}</th>
        {people.map(p => <td key={p.id}>{get(p)}</td>)}</tr>)}</tbody>
    </table></div>
  </Modal>
}
