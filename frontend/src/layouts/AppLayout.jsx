import { NavLink, Outlet } from 'react-router-dom'
import { useRiderId } from '../hooks/useRiderId'

const LINKS = [
  { to: '/', label: 'Book', end: true },
  { to: '/rides', label: 'My rides' },
  { to: '/overview', label: 'Overview' },
  { to: '/live', label: 'Live map' },
]

function linkClass({ isActive }) {
  return `rounded-full px-3 py-1.5 text-sm font-semibold ${
    isActive ? 'bg-ink text-white' : 'text-ink hover:bg-white'
  }`
}

export default function AppLayout() {
  const [riderId, setRiderId] = useRiderId()

  return (
    <div className="min-h-screen">
      <header className="sticky top-0 z-10 border-b border-line bg-[#fbf9f5]">
        <div className="mx-auto flex max-w-6xl flex-col gap-3 px-4 py-4 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <p className="font-display text-2xl font-semibold tracking-tight">RideFlow</p>
            <p className="text-sm text-mute">Request a ride and follow its status</p>
          </div>
          <nav className="flex flex-wrap gap-1 md:hidden">
            {LINKS.map((link) => (
              <NavLink key={link.to} to={link.to} end={link.end} className={linkClass}>
                {link.label}
              </NavLink>
            ))}
          </nav>
        </div>
      </header>

      <div className="mx-auto grid max-w-6xl md:grid-cols-[220px_minmax(0,1fr)]">
        <aside className="hidden border-r border-line px-4 py-6 md:block">
          <nav className="flex flex-col gap-1">
            {LINKS.map((link) => (
              <NavLink key={link.to} to={link.to} end={link.end} className={linkClass}>
                {link.label}
              </NavLink>
            ))}
          </nav>
          <label className="mt-8 block text-xs font-semibold uppercase tracking-wide text-mute">
            Rider id
            <input
              value={riderId}
              onChange={(event) => setRiderId(event.target.value)}
              className="mt-2 w-full rounded-xl border border-line bg-card px-3 py-2 font-mono text-xs text-ink"
              spellCheck="false"
            />
          </label>
          <p className="mt-2 text-xs text-mute">Saved in this browser. Rides are loaded for this id.</p>
        </aside>
        <main className="px-4 py-6 md:px-8">
          <div className="mb-6 md:hidden">
            <label className="block text-xs font-semibold uppercase tracking-wide text-mute">
              Rider id
              <input
                value={riderId}
                onChange={(event) => setRiderId(event.target.value)}
                className="mt-2 w-full rounded-xl border border-line bg-card px-3 py-2 font-mono text-xs text-ink"
                spellCheck="false"
              />
            </label>
          </div>
          <Outlet context={{ riderId, setRiderId }} />
        </main>
      </div>
    </div>
  )
}
