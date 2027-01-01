import { useTranslation } from 'react-i18next'
import { Link, useLocation } from 'react-router-dom'
import { useAuth } from '../context/useAuth'
import { findNavItem } from './navigation'

type Crumb = {
  label: string
  to?: string
}

function Breadcrumb() {
  const { t } = useTranslation()
  const { user } = useAuth()
  const { pathname } = useLocation()

  if (!user) return null

  const crumbs: Crumb[] = []

  if (user.role === 'TENANT') {
    crumbs.push({ label: user.buildingName ?? t('nav.dashboard'), to: '/' })
  } else if (user.role === 'MANAGER') {
    crumbs.push({ label: t('breadcrumb.management'), to: '/' })
  } else {
    crumbs.push({ label: t('navGroup.jobs'), to: '/auftraege' })
  }

  const item = findNavItem(user.role, pathname)
  if (item) {
    crumbs.push({ label: t(item.label), to: item.to })
    const rest = pathname.slice(item.to.length).replace(/^\//, '')
    if (rest === 'neu') {
      crumbs.push({ label: t('breadcrumb.new') })
    } else if (/^\d+$/.test(rest)) {
      crumbs.push({ label: t('breadcrumb.number', { id: rest }) })
    } else if (/^\d+\/bearbeiten$/.test(rest)) {
      const id = rest.split('/')[0]
      if (item.to !== '/aushang') {
        crumbs.push({ label: t('breadcrumb.number', { id }), to: `${item.to}/${id}` })
      }
      crumbs.push({ label: t('breadcrumb.edit') })
    }
  } else {
    crumbs.push({ label: t('notFound.title') })
  }

  return (
    <nav className="breadcrumb" aria-label={t('breadcrumb.label')}>
      {crumbs.map((crumb, index) => {
        const last = index === crumbs.length - 1
        return (
          <span key={`${crumb.label}-${index}`} className="breadcrumb-item">
            {index > 0 && (
              <span className="breadcrumb-separator" aria-hidden="true">
                /
              </span>
            )}
            {last || !crumb.to ? (
              <span aria-current={last ? 'page' : undefined}>{crumb.label}</span>
            ) : (
              <Link to={crumb.to}>{crumb.label}</Link>
            )}
          </span>
        )
      })}
    </nav>
  )
}

export default Breadcrumb
