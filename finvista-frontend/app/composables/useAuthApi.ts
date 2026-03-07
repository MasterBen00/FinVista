import type { AuthResponse, AuthSessionItem, UserProfile } from '~/types/auth'
import {useApi} from "./useApi";

export const useAuthApi = () => {
  const { apiFetch } = useApi()

  const register = (payload: { fullName: string; email: string; password: string; referralCode?: string }) =>
    apiFetch<AuthResponse>('/api/auth/register', {
      method: 'POST',
      body: payload
    })

  const login = (payload: { email: string; password: string; rememberMe?: boolean }) =>
    apiFetch<AuthResponse>('/api/auth/login', {
      method: 'POST',
      body: payload
    })

  const logout = () =>
    apiFetch<void>('/api/auth/logout', {
      method: 'POST'
    })

  const me = () =>
    apiFetch<UserProfile>('/api/auth/me')

  const listSessions = () =>
    apiFetch<AuthSessionItem[]>('/api/auth/sessions')

  const revokeSession = (id: string) =>
    apiFetch<void>(`/api/auth/sessions/${id}/revoke`, { method: 'POST' })

  const updateProfile = (payload: { fullName: string; defaultCurrency: string; language: 'en' | 'bn' }) =>
    apiFetch<UserProfile>('/api/profile', {
      method: 'PUT',
      body: payload
    })

  const exportMyData = () =>
    apiFetch<any>('/api/profile/export')

  const deleteMyAccount = () =>
    apiFetch<{ message: string }>('/api/profile', {
      method: 'DELETE'
    })

  const requestPasswordReset = (email: string) =>
    apiFetch<{ message: string }>('/api/auth/password-reset/request', {
      method: 'POST',
      body: { email }
    })

  const confirmPasswordReset = (payload: { token: string; newPassword: string }) =>
    apiFetch<{ message: string }>('/api/auth/password-reset/confirm', {
      method: 'POST',
      body: payload
    })

  return {
    register,
    login,
    logout,
    me,
    listSessions,
    revokeSession,
    updateProfile,
    exportMyData,
    deleteMyAccount,
    requestPasswordReset,
    confirmPasswordReset
  }
}
