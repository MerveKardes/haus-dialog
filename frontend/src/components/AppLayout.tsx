import type { CSSProperties } from 'react'
import { useTranslation } from 'react-i18next'
import { Link, Outlet } from 'react-router-dom'
import { Toaster } from 'sonner'
import Breadcrumb from './Breadcrumb'
import LanguageSwitch from './LanguageSwitch'
import Logo from './Logo'
import NavBar from './NavBar'
import PlaceCard from './PlaceCard'
import UserMenu from './UserMenu'
import './AppLayout.css'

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
        <Link to="/" className="sidebar-brand">
          <Logo />
        </Link>
        <PlaceCard />
        <NavBar />
      </aside>

      <div className="app-main">
        <header className="topbar">
          <Breadcrumb />
          <div className="topbar-actions">
            <LanguageSwitch />
            <UserMenu />
          </div>
        </header>
        <main className="content">
          <Outlet />
        </main>
      </div>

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
