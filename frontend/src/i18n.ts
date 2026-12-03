import i18n from 'i18next'
import { initReactI18next } from 'react-i18next'
import de from './locales/de.json'
import en from './locales/en.json'

export const LANGUAGES = ['de', 'en'] as const
export type Language = (typeof LANGUAGES)[number]

const STORAGE_KEY = 'language'

// Saved choice first; otherwise the browser language (German unless English).
function detectLanguage(): Language {
  const saved = localStorage.getItem(STORAGE_KEY)
  if (saved === 'de' || saved === 'en') {
    return saved
  }
  return navigator.language.toLowerCase().startsWith('en') ? 'en' : 'de'
}

export function changeLanguage(language: Language) {
  localStorage.setItem(STORAGE_KEY, language)
  void i18n.changeLanguage(language)
}

i18n.on('languageChanged', (language) => {
  document.documentElement.lang = language
})

void i18n.use(initReactI18next).init({
  resources: {
    de: { translation: de },
    en: { translation: en satisfies typeof de },
  },
  lng: detectLanguage(),
  fallbackLng: 'de',
  interpolation: {
    escapeValue: false,
  },
})

export default i18n
