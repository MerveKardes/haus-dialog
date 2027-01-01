import client from './client'
import type { Announcement, AnnouncementFilters, AnnouncementRequest } from '../types/announcement'

export async function getAnnouncements(filters: AnnouncementFilters = {}): Promise<Announcement[]> {
  const response = await client.get<Announcement[]>('/announcements', { params: filters })
  return response.data
}

export async function createAnnouncement(request: AnnouncementRequest): Promise<Announcement> {
  const response = await client.post<Announcement>('/announcements', request)
  return response.data
}

export async function updateAnnouncement(id: number, request: AnnouncementRequest): Promise<Announcement> {
  const response = await client.put<Announcement>(`/announcements/${id}`, request)
  return response.data
}

export async function deleteAnnouncement(id: number): Promise<void> {
  await client.delete(`/announcements/${id}`)
}
