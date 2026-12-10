import client from './client'
import type { CurrentUser, LoginRequest } from '../types/auth'

export async function getCurrentUser(): Promise<CurrentUser> {
  const response = await client.get<CurrentUser>('/auth/me')
  return response.data
}

export async function login(request: LoginRequest): Promise<CurrentUser> {
  await client.get('/auth/csrf')
  const response = await client.post<CurrentUser>('/auth/login', request)
  return response.data
}

export async function logout(): Promise<void> {
  await client.post('/auth/logout')
}
