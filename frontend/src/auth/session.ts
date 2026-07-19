import { computed, ref } from 'vue'

const TOKEN_KEY = 'panoptes.jwt'
const USER_KEY = 'panoptes.user'
const EXPIRY_KEY = 'panoptes.exp'

// localStorage tradeoff: persists across reloads (good UX for single-user MVP),
// vulnerable to XSS if we ever get any. When Keycloak arrives, switch to the
// OIDC auth-code flow with an HttpOnly cookie.
export const token = ref<string | null>(localStorage.getItem(TOKEN_KEY))
export const username = ref<string | null>(localStorage.getItem(USER_KEY))
const expiresAt = ref<string | null>(localStorage.getItem(EXPIRY_KEY))

export const isAuthenticated = computed(() => {
  if (!token.value) return false
  if (!expiresAt.value) return true
  return new Date(expiresAt.value).getTime() > Date.now()
})

export function login(newToken: string, newUsername: string, newExpiresAt: string) {
  token.value = newToken
  username.value = newUsername
  expiresAt.value = newExpiresAt
  localStorage.setItem(TOKEN_KEY, newToken)
  localStorage.setItem(USER_KEY, newUsername)
  localStorage.setItem(EXPIRY_KEY, newExpiresAt)
}

export function logout() {
  token.value = null
  username.value = null
  expiresAt.value = null
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(USER_KEY)
  localStorage.removeItem(EXPIRY_KEY)
}
