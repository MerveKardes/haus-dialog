import { createContext } from 'react'
import type { CurrentUser, Role } from '../types/auth'

export type AuthContextValue = {
  // undefined while /api/auth/me is still loading, null when nobody is logged in
  user: CurrentUser | null | undefined
  role: Role | undefined
  // true after the user clicked "log out": the login page then does not return to the old page
  loggedOut: boolean
  login: (email: string, password: string) => Promise<CurrentUser>
  logout: () => Promise<void>
}

export const AuthContext = createContext<AuthContextValue | undefined>(undefined)
