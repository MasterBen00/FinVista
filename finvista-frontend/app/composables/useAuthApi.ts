import type { AuthResponse, UserProfile } from '~/types/auth'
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

  const updateProfile = (payload: { fullName: string; defaultCurrency: string; language: 'en' | 'bn' }) =>
    apiFetch<UserProfile>('/api/profile', {
      method: 'PUT',
      body: payload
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

  return { register, login, logout, me, updateProfile, requestPasswordReset, confirmPasswordReset }
}
