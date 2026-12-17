import type { TFunction } from 'i18next'
import { getErrorCode } from '../api/client'
import de from '../locales/de.json'

type KnownErrorCode = keyof typeof de.errors

function isKnownErrorCode(code: string | undefined): code is KnownErrorCode {
  return code !== undefined && code in de.errors
}

export function errorMessage(error: unknown, t: TFunction): string {
  const code = getErrorCode(error)
  return isKnownErrorCode(code) ? t(`errors.${code}`) : t('common.error')
}
