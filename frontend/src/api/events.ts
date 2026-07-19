import { http } from './http'
import type { EventQuery, EventResponse } from './types'

export const eventsApi = {
  list(query: EventQuery = {}): Promise<EventResponse[]> {
    const params: Record<string, string | number> = {}
    if (query.agentId) params.agentId = query.agentId
    if (query.status) params.status = query.status
    if (query.since) params.since = query.since
    if (query.limit) params.limit = query.limit
    return http.get<EventResponse[]>('/api/events', { params }).then((r) => r.data)
  },

  get(id: string): Promise<EventResponse> {
    return http.get<EventResponse>(`/api/events/${id}`).then((r) => r.data)
  },
}
