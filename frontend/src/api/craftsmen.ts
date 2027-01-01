import client from './client'
import type { Trade } from '../types/auth'
import type { CraftsmanSummary } from '../types/craftsman'

export async function getCraftsmen(trade?: Trade): Promise<CraftsmanSummary[]> {
  const response = await client.get<CraftsmanSummary[]>('/craftsmen', { params: { trade } })
  return response.data
}
