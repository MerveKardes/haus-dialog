import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react'
import * as authApi from '../api/auth'
import { setUnauthorizedHandler } from '../api/client'
import type { CurrentUser } from '../types/auth'
import { AuthContext, type AuthContextValue } from './AuthContext'

function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<CurrentUser | null | undefined>(undefined)
  const [loggedOut, setLoggedOut] = useState(false)

  useEffect(() => {
    let ignore = false
    setUnauthorizedHandler(() => setUser(null))

    authApi
      .getCurrentUser()
      .then((currentUser) => {
        if (!ignore) setUser(currentUser)
      })
      .catch(() => {
        if (!ignore) setUser(null)
      })

    return () => {
      ignore = true
      setUnauthorizedHandler(undefined)
    }
  }, [])

  const login = useCallback(async (email: string, password: string) => {
    const currentUser = await authApi.login({ email, password })
    setLoggedOut(false)
    setUser(currentUser)
    return currentUser
  }, [])

  const logout = useCallback(async () => {
    try {
      await authApi.logout()
    } finally {
      setLoggedOut(true)
      setUser(null)
    }
  }, [])

  const value = useMemo<AuthContextValue>(
    () => ({ user, role: user?.role, loggedOut, login, logout }),
    [user, loggedOut, login, logout],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export default AuthProvider
