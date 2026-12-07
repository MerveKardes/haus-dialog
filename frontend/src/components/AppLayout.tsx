import type { CSSProperties } from 'react'
import { useTranslation } from 'react-i18next'
import { ClipboardList, House, LayoutDashboard } from 'lucide-react'
import { NavLink, Outlet } from 'react-router-dom'
import { Toaster } from 'sonner'
import LanguageSwitch from './LanguageSwitch'
import Logo from './Logo'
import './AppLayout.css'

// Sonner reads these CSS variables; success toasts use the "Erledigt" colors.
const TOASTER_STYLE = {
  '--success-bg': 'var(--status-done-bg)',
  '--success-border': 'var(--status-done-bg)',
  '--success-text': 'var(--status-done-text)',
  '--border-radius': 'var(--radius-control)',
  fontFamily: 'var(--font-body)',
} as CSSProperties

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
            <LayoutDashboard size={18} aria-hidden="true" />
            {t('nav.dashboard')}
          </NavLink>
          <NavLink to="/meldungen" className="nav-link">
            <ClipboardList size={18} aria-hidden="true" />
            {t('nav.tickets')}
          </NavLink>
        </nav>
      </aside>

      <div className="app-main">
        <header className="topbar">
          <span className="topbar-title">
            <House size={16} aria-hidden="true" />
            Wohnanlage Lindenhof
          </span>
          <LanguageSwitch />
        </header>
        <main className="content">
          <Outlet />
        </main>
      </div>

      {/* On phones Sonner shows the toast full width at the top. */}
      <Toaster
        position="top-right"
        richColors
        containerAriaLabel={t('common.notifications')}
        style={TOASTER_STYLE}
      />
    </div>
  )
}

export default AppLayout
