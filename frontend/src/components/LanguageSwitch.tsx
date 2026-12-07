import { useTranslation } from 'react-i18next'
import { changeLanguage, LANGUAGES } from '../i18n'

function LanguageSwitch() {
  const { t, i18n } = useTranslation()

  return (
    <div className="language-switch" role="group" aria-label={t('language.label')}>
      {LANGUAGES.map((language) => (
        <button
          key={language}
          type="button"
          aria-pressed={i18n.resolvedLanguage === language}
          onClick={() => changeLanguage(language)}
        >
          {language.toUpperCase()}
        </button>
      ))}
    </div>
  )
}

export default LanguageSwitch
