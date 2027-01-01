export const ANNOUNCEMENT_CATEGORIES = ['GARAGE', 'WASTE', 'KITA', 'MAINTENANCE', 'GENERAL'] as const
export type AnnouncementCategory = (typeof ANNOUNCEMENT_CATEGORIES)[number]

export type Announcement = {
  id: number
  title: string
  body: string
  category: AnnouncementCategory
  eventDate: string | null
  buildingId: number | null
  buildingName: string | null
  authorName: string
  createdAt: string
}

export type AnnouncementFilters = {
  category?: AnnouncementCategory
  upcoming?: boolean
}

export type AnnouncementRequest = {
  title: string
  body: string
  category: AnnouncementCategory
  eventDate: string | null
  buildingId: number | null
}
