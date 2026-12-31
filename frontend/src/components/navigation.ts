import {
  Building,
  CircleCheck,
  ClipboardList,
  CreditCard,
  House,
  List,
  Users,
  Wrench,
  type LucideIcon,
} from 'lucide-react'
import type { ParseKeys } from 'i18next'
import type { Role } from '../types/auth'

export type NavBadge = 'openTickets' | 'openJobs'

export type NavItem = {
  to: string
  label: ParseKeys
  icon: LucideIcon
  badge?: NavBadge
}

export type NavGroup = {
  label: ParseKeys
  items: NavItem[]
}


export const NAVIGATION: Record<Role, NavGroup[]> = {
  TENANT: [
    {
      label: 'navGroup.home',
      items: [
        { to: '/', label: 'nav.dashboard', icon: House },
        { to: '/meldungen', label: 'nav.myTickets', icon: Wrench, badge: 'openTickets' },
      ],
    },
    {
      label: 'navGroup.community',
      items: [
        { to: '/aushang', label: 'nav.board', icon: ClipboardList },
        { to: '/hinweise', label: 'nav.neighborhood', icon: Users },
      ],
    },
    {
      label: 'navGroup.account',
      items: [{ to: '/mietkonto', label: 'nav.rentAccount', icon: CreditCard }],
    },
  ],
  MANAGER: [
    {
      label: 'navGroup.operations',
      items: [
        { to: '/', label: 'nav.dashboard', icon: House },
        { to: '/meldungen', label: 'nav.tickets', icon: Wrench, badge: 'openTickets' },
        { to: '/verwaltung/handwerker', label: 'nav.craftsmen', icon: Users },
      ],
    },
    {
      label: 'navGroup.communication',
      items: [
        { to: '/aushang', label: 'nav.announcements', icon: ClipboardList },
        { to: '/hinweise', label: 'nav.neighborhood', icon: List },
      ],
    },
    {
      label: 'navGroup.finance',
      items: [{ to: '/verwaltung/zahlungen', label: 'nav.payments', icon: CreditCard }],
    },
    {
      label: 'navGroup.property',
      items: [{ to: '/verwaltung/haeuser', label: 'nav.buildings', icon: Building }],
    },
  ],
  CRAFTSMAN: [
    {
      label: 'navGroup.jobs',
      items: [
        { to: '/auftraege', label: 'nav.openJobs', icon: Wrench, badge: 'openJobs' },
        { to: '/auftraege/erledigt', label: 'nav.doneJobs', icon: CircleCheck },
      ],
    },
  ],
}

export function findNavItem(role: Role, pathname: string): NavItem | undefined {
  const items = NAVIGATION[role].flatMap((group) => group.items)
  const exact = items.find((item) => item.to === pathname)
  if (exact) return exact
  return items
    .filter((item) => item.to !== '/' && pathname.startsWith(`${item.to}/`))
    .sort((a, b) => b.to.length - a.to.length)[0]
}
