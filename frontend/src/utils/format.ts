// de → "02.12.2026", en → "02/12/2026"
export function formatDate(isoDate: string, language: string): string {
  const locale = language === 'en' ? 'en-GB' : 'de-DE'
  return new Intl.DateTimeFormat(locale, {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
  }).format(new Date(isoDate))
}
