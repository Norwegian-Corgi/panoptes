export interface AgentConfig {
  id: string
  name: string
  description: string | null
  agentType: string
  parameters: unknown
  inputSchema: unknown
  outputSchema: unknown
  subscribesTo: string[] | null
  schedule: string | null
  createdBy: string
  createdAt: string
  updatedAt: string
}

export interface AgentConfigRequest {
  name: string
  description?: string | null
  agentType: string
  parameters?: unknown
  inputSchema: unknown
  outputSchema: unknown
  subscribesTo?: string[] | null
  schedule?: string | null
}

export interface AgentType {
  id: string
  displayName: string
  description: string
  defaultInputSchema: unknown
  defaultOutputSchema: unknown
  defaultParameters: unknown
}

export type EventStatus = 'SUCCESS' | 'FAILED' | 'SKIPPED'
export type TriggerType = 'MANUAL' | 'SCHEDULED' | 'CHAINED'

export interface EventResponse {
  id: string
  agentId: string
  agentName: string
  eventType: string
  triggerType: TriggerType
  triggeredBy: string
  input: unknown
  status: EventStatus
  payload: unknown | null
  errorMessage: string | null
  durationMs: number
  createdAt: string
}

export interface EventQuery {
  agentId?: string
  status?: EventStatus
  since?: string
  limit?: number
}

export interface ApiError {
  message: string
  fieldErrors?: Record<string, string>
}
