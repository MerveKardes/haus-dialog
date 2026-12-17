import client from './client'
import type { Trade } from '../types/auth'
import type { Craftsman } from '../types/craftsman'

export async function getCraftsmen(trade?: Trade): Promise<Craftsman[]> {
  const response = await client.get<Craftsman[]>('/craftsmen', { params: { trade } })
  return response.data
}
