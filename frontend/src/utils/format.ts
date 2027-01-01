// de → "02.12.2026", en → "02/12/2026"
export function formatDate(isoDate: string, language: string): string {
  const locale = language === 'en' ? 'en-GB' : 'de-DE'
  return new Intl.DateTimeFormat(locale, {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
  }).format(new Date(isoDate))
}

// de → "24.11.", en → "24/11"
export function formatShortDate(isoDate: string, language: string): string {
  const locale = language === 'en' ? 'en-GB' : 'de-DE'
  return new Intl.DateTimeFormat(locale, {
    day: '2-digit',
    month: '2-digit',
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

// de → "09:00–12:00 Uhr", en → "09:00–12:00"
export function formatTimeRange(from: Date, to: Date, language: string): string {
  const locale = language === 'en' ? 'en-GB' : 'de-DE'
  return new Intl.DateTimeFormat(locale, {
    hour: '2-digit',
    minute: '2-digit',
  }).formatRange(from, to)
}

// de → "Do., 03.12., 09:00–12:00 Uhr", en → "Thu 03/12, 09:00–12:00"
export function formatAppointmentWindow(from: string, to: string, language: string): string {
  const locale = language === 'en' ? 'en-GB' : 'de-DE'
  const start = new Date(from)
  const day = new Intl.DateTimeFormat(locale, {
    weekday: 'short',
    day: '2-digit',
    month: '2-digit',
  }).format(start)
  return `${day}, ${formatTimeRange(start, new Date(to), language)}`
}

// Date without time, "2027-01-15": de → "Fr., 15.01.2027", en → "Fri, 15/01/2027"
export function formatEventDate(isoDate: string, language: string): string {
  const locale = language === 'en' ? 'en-GB' : 'de-DE'
  return new Intl.DateTimeFormat(locale, {
    weekday: 'short',
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    timeZone: 'UTC',
  }).format(new Date(isoDate))
}

// Date without time, "2027-12-01": de → "Dez", en → "Dec"
export function formatEventMonth(isoDate: string, language: string): string {
  const locale = language === 'en' ? 'en-GB' : 'de-DE'
  return new Intl.DateTimeFormat(locale, { month: 'short', timeZone: 'UTC' })
    .format(new Date(isoDate))
    .replace('.', '')
}
