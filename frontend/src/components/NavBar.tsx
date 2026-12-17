import { useEffect, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Link, useLocation } from 'react-router-dom'
import { getTickets } from '../api/tickets'
import { useAuth } from '../context/useAuth'
import { findNavItem, NAVIGATION, type NavBadge } from './navigation'

function NavBar() {
  const { t } = useTranslation()
  const { role } = useAuth()
  const { pathname } = useLocation()
  const [badges, setBadges] = useState<Partial<Record<NavBadge, number>>>({})

  const showsTickets = role === 'TENANT' || role === 'MANAGER'

  useEffect(() => {
    if (!showsTickets) return
    let ignore = false

    getTickets({ status: 'OPEN' })
      .then((tickets) => {
        if (!ignore) setBadges({ openTickets: tickets.length })
      })
      .catch(() => {
        if (!ignore) setBadges({})
      })

    return () => {
      ignore = true
    }
  }, [showsTickets, pathname])

  if (!role) return null

  const activeItem = findNavItem(role, pathname)

  return (
    <nav className="sidebar-nav" aria-label={t('nav.label')}>
      {NAVIGATION[role].map((group) => (
        <div key={group.label} className="nav-group">
          <p className="nav-group-label">{t(group.label)}</p>
          {group.items.map((item) => {
            const Icon = item.icon
            const count = item.badge ? badges[item.badge] : undefined
            const active = item === activeItem

            return (
              <Link
                key={item.to}
                to={item.to}
                className={active ? 'nav-link active' : 'nav-link'}
                aria-current={active ? 'page' : undefined}
              >
                <Icon size={18} aria-hidden="true" />
                <span>{t(item.label)}</span>
                {count !== undefined && count > 0 && (
                  <span className="nav-badge" aria-label={t('nav.openCount', { count })}>
                    {count}
                  </span>
                )}
              </Link>
            )
          })}
        </div>
      ))}
    </nav>
  )
}

export default NavBar
