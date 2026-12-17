import client from './client'
import type { Building } from '../types/building'

export async function getBuildings(): Promise<Building[]> {
  const response = await client.get<Building[]>('/buildings')
  return response.data
}
