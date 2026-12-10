import { useTranslation } from 'react-i18next'
import { Building } from 'lucide-react'
import { useAuth } from '../context/useAuth'

const COMPLEX_NAME = 'Wohnanlage Lindenhof'

function PlaceCard() {
  const { t } = useTranslation()
  const { user } = useAuth()

  if (!user) return null

  let title = COMPLEX_NAME
  let subtitle = t('place.allBuildings')

  if (user.role === 'TENANT' && user.buildingName && user.apartmentNumber) {
    title = t('user.apartment', { building: user.buildingName, apartment: user.apartmentNumber })
    subtitle = COMPLEX_NAME
  } else if (user.role === 'CRAFTSMAN') {
    title = user.companyName ?? user.fullName
    subtitle = user.trade ? `${t(`trade.${user.trade}`)} · ${COMPLEX_NAME}` : COMPLEX_NAME
  }

  return (
    <div className="place-card">
      <span className="place-card-icon" aria-hidden="true">
        <Building size={20} />
      </span>
      <span className="place-card-text">
        <span className="place-card-title">{title}</span>
        <span className="place-card-subtitle">{subtitle}</span>
      </span>
    </div>
  )
}

export default PlaceCard
