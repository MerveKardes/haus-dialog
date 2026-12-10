import axios from 'axios'

const client = axios.create({
  baseURL: '/api',
})

let unauthorizedHandler: (() => void) | undefined

export function setUnauthorizedHandler(handler: (() => void) | undefined) {
  unauthorizedHandler = handler
}

client.interceptors.response.use(
  (response) => response,
  (error: unknown) => {
    const isLogin = axios.isAxiosError(error) && error.config?.url === '/auth/login'
    if (axios.isAxiosError(error) && error.response?.status === 401 && !isLogin) {
      unauthorizedHandler?.()
    }
    return Promise.reject(error)
  },
)

export function getErrorCode(error: unknown): string | undefined {
  if (axios.isAxiosError<{ code?: string }>(error)) {
    return error.response?.data?.code
  }
  return undefined
}

export default client
