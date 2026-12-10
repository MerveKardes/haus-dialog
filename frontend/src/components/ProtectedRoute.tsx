import { useTranslation } from 'react-i18next'
import { Navigate, Outlet, useLocation } from 'react-router-dom'
import { useAuth } from '../context/useAuth'
import type { Role } from '../types/auth'

type ProtectedRouteProps = {
  roles?: Role[]
}

function ProtectedRoute({ roles }: ProtectedRouteProps) {
  const { t } = useTranslation()
  const { user, loggedOut } = useAuth()
  const location = useLocation()

  if (user === undefined) {
    return <p className="page-loading">{t('common.loading')}</p>
  }

  if (!user) {
    const state = loggedOut ? undefined : { from: location.pathname + location.search }
    return <Navigate to="/login" replace state={state} />
  }

  if (roles && !roles.includes(user.role)) {
    return <Navigate to="/" replace />
  }

  return <Outlet />
}

export default ProtectedRoute
