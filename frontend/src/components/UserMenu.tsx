import { useTranslation } from 'react-i18next'
import { LogOut } from 'lucide-react'
import { useAuth } from '../context/useAuth'
import type { CurrentUser } from '../types/auth'

function initials(fullName: string): string {
  const parts = fullName.trim().split(/\s+/)
  const first = parts[0]?.[0] ?? ''
  const last = parts.length > 1 ? parts[parts.length - 1][0] : ''
  return (first + last).toUpperCase()
}

function UserMenu() {
  const { t } = useTranslation()
  const { user, logout } = useAuth()

  if (!user) return null

  function detail(currentUser: CurrentUser): string {
    if (currentUser.role === 'TENANT' && currentUser.buildingName && currentUser.apartmentNumber) {
      return t('user.apartment', {
        building: currentUser.buildingName,
        apartment: currentUser.apartmentNumber,
      })
    }
    if (currentUser.role === 'CRAFTSMAN' && currentUser.companyName) {
      return currentUser.companyName
    }
    return t(`role.${currentUser.role}`)
  }

  return (
    <div className="user-menu">
      <span className="user-avatar" aria-hidden="true">
        {initials(user.fullName)}
      </span>
      <span className="user-text">
        <span className="user-name">{user.fullName}</span>
        <span className="user-detail">{detail(user)}</span>
      </span>
      <button
        type="button"
        className="button button-secondary logout-button"
        aria-label={t('auth.logout')}
        onClick={() => {
          void logout()
        }}
      >
        <LogOut size={18} aria-hidden="true" />
        <span className="logout-label">{t('auth.logout')}</span>
      </button>
    </div>
  )
}

export default UserMenu
