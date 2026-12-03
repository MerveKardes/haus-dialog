import { NavLink, Outlet } from 'react-router-dom'
import Logo from './Logo'
import './AppLayout.css'

function AppLayout() {
  return (
    <div className="app">
      <aside className="sidebar">
        <NavLink to="/" className="sidebar-brand">
          <Logo />
        </NavLink>
        <nav className="sidebar-nav" aria-label="Hauptnavigation">
          <NavLink to="/" end className="nav-link">
            Übersicht
          </NavLink>
          <NavLink to="/meldungen" className="nav-link">
            Meldungen
          </NavLink>
        </nav>
      </aside>

      <div className="app-main">
        <header className="topbar">
          <span className="topbar-title">Wohnanlage Lindenhof</span>
        </header>
        <main className="content">
          <Outlet />
        </main>
      </div>
    </div>
  )
}

export default AppLayout
