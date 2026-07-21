import { http } from './http'
import type { AgentConfig, AgentConfigRequest, AgentType } from './types'

export const agentsApi = {
  list(): Promise<AgentConfig[]> {
    return http.get<AgentConfig[]>('/api/agents').then((r) => r.data)
  },

  get(id: string): Promise<AgentConfig> {
    return http.get<AgentConfig>(`/api/agents/${id}`).then((r) => r.data)
  },

  create(body: AgentConfigRequest): Promise<AgentConfig> {
    return http.post<AgentConfig>('/api/agents', body).then((r) => r.data)
  },

  update(id: string, body: AgentConfigRequest): Promise<AgentConfig> {
    return http.put<AgentConfig>(`/api/agents/${id}`, body).then((r) => r.data)
  },

  delete(id: string): Promise<void> {
    return http.delete(`/api/agents/${id}`).then(() => undefined)
  },

  trigger(id: string, input: unknown): Promise<unknown> {
    return http.post(`/api/agents/${id}/trigger`, input).then((r) => r.data)
  },
}

export const agentTypesApi = {
  list(): Promise<AgentType[]> {
    return http.get<AgentType[]>('/api/agent-types').then((r) => r.data)
  },
}
