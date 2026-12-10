import { useState, type FormEvent } from 'react'
import { useTranslation } from 'react-i18next'
import { Navigate, useLocation } from 'react-router-dom'
import { getErrorCode } from '../api/client'
import LanguageSwitch from '../components/LanguageSwitch'
import Logo from '../components/Logo'
import { useAuth } from '../context/useAuth'
import './LoginPage.css'

type LoginError = 'invalidCredentials' | 'other'

function LoginPage() {
  const { t } = useTranslation()
  const { user, login } = useAuth()
  const location = useLocation()
  const from = (location.state as { from?: string } | null)?.from ?? '/'

  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState<LoginError | null>(null)

  if (user === undefined) {
    return <p className="page-loading">{t('common.loading')}</p>
  }

  if (user) {
    return <Navigate to={from} replace />
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setSubmitting(true)
    setError(null)

    try {
      await login(email.trim(), password)
    } catch (loginError) {
      setError(getErrorCode(loginError) === 'INVALID_CREDENTIALS' ? 'invalidCredentials' : 'other')
      setSubmitting(false)
    }
  }

  return (
    <div className="login-page">
      <div className="login-top">
        <Logo />
        <LanguageSwitch />
      </div>

      <main className="card login-card">
        <div>
          <h1>{t('auth.title')}</h1>
          <p className="muted login-subtitle">{t('auth.subtitle')}</p>
        </div>

        <form
          className="login-form"
          onSubmit={(event) => {
            void handleSubmit(event)
          }}
        >
          <div className="login-field">
            <label htmlFor="email">{t('auth.email')}</label>
            <input
              id="email"
              type="email"
              autoComplete="username"
              value={email}
              required
              onChange={(event) => setEmail(event.target.value)}
            />
          </div>

          <div className="login-field">
            <label htmlFor="password">{t('auth.password')}</label>
            <input
              id="password"
              type="password"
              autoComplete="current-password"
              value={password}
              required
              onChange={(event) => setPassword(event.target.value)}
            />
          </div>

          {error && (
            <p className="login-error" role="alert">
              {error === 'invalidCredentials' ? t('errors.INVALID_CREDENTIALS') : t('common.error')}
            </p>
          )}

          <button type="submit" className="button login-submit" disabled={submitting}>
            {submitting ? t('auth.submitting') : t('auth.submit')}
          </button>
        </form>
      </main>
    </div>
  )
}

export default LoginPage
