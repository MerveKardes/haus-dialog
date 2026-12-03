import { useTranslation } from 'react-i18next'
import { NavLink, Outlet } from 'react-router-dom'
import LanguageSwitch from './LanguageSwitch'
import Logo from './Logo'
import './AppLayout.css'

function AppLayout() {
  const { t } = useTranslation()

  return (
    <div className="app">
      <aside className="sidebar">
        <NavLink to="/" className="sidebar-brand">
          <Logo />
        </NavLink>
        <nav className="sidebar-nav" aria-label={t('nav.label')}>
          <NavLink to="/" end className="nav-link">
            {t('nav.dashboard')}
          </NavLink>
          <NavLink to="/meldungen" className="nav-link">
            {t('nav.tickets')}
          </NavLink>
        </nav>
      </aside>

      <div className="app-main">
        <header className="topbar">
          <span className="topbar-title">Wohnanlage Lindenhof</span>
          <LanguageSwitch />
        </header>
        <main className="content">
          <Outlet />
        </main>
      </div>
    </div>
  )
}

export default AppLayout
