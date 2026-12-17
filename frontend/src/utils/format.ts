// de → "02.12.2026", en → "02/12/2026"
export function formatDate(isoDate: string, language: string): string {
  const locale = language === 'en' ? 'en-GB' : 'de-DE'
  return new Intl.DateTimeFormat(locale, {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
  }).format(new Date(isoDate))
}

// de → "17.12.2026, 16:36", en → "17/12/2026, 16:36"
export function formatDateTime(isoDateTime: string, language: string): string {
  const locale = language === 'en' ? 'en-GB' : 'de-DE'
  return new Intl.DateTimeFormat(locale, {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  }).format(new Date(isoDateTime))
}
