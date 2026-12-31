import { useEffect, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Link, useLocation } from 'react-router-dom'
import { getTickets } from '../api/tickets'
import { useAuth } from '../context/useAuth'
import type { TicketStatus } from '../types/ticket'
import { findNavItem, NAVIGATION, type NavBadge } from './navigation'

function NavBar() {
  const { t } = useTranslation()
  const { role } = useAuth()
  const { pathname } = useLocation()
  const [badges, setBadges] = useState<Partial<Record<NavBadge, number>>>({})

  useEffect(() => {
    if (!role) return
    let ignore = false

    const [badge, status]: [NavBadge, TicketStatus] =
      role === 'CRAFTSMAN' ? ['openJobs', 'IN_PROGRESS'] : ['openTickets', 'OPEN']

    getTickets({ status })
      .then((tickets) => {
        if (!ignore) setBadges({ [badge]: tickets.length })
      })
      .catch(() => {
        if (!ignore) setBadges({})
      })

    return () => {
      ignore = true
    }
  }, [role, pathname])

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
