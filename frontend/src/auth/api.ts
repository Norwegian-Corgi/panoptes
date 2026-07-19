import { http } from '../api/http'

export interface LoginResponse {
  token: string
  expiresAt: string
  username: string
}

export const authApi = {
  login(username: string, password: string): Promise<LoginResponse> {
    return http
      .post<LoginResponse>('/api/auth/login', { username, password })
      .then((r) => r.data)
  },
}
