import 'i18next'
import de from './locales/de.json'

// Makes t('...') keys type-checked: a typo in a key is a compile error.
declare module 'i18next' {
  interface CustomTypeOptions {
    defaultNS: 'translation'
    resources: {
      translation: typeof de
    }
  }
}
