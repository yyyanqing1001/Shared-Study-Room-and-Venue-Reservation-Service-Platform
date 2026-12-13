import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import type { UserVO } from '@/api/user'

function readUser(): UserVO | null {
  try {
    const raw = localStorage.getItem('userInfo')
    return raw ? (JSON.parse(raw) as UserVO) : null
  } catch {
    return null
  }
}

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('token') || '')
  const userInfo = ref<UserVO | null>(readUser())

  const isLoggedIn = computed(() => Boolean(token.value))
  const isAdmin = computed(() => userInfo.value?.role === 'OPERATOR' || userInfo.value?.role === 'CHECKER')

  function setLogin(newToken: string, user: UserVO | null = null) {
    token.value = newToken
    userInfo.value = user
    localStorage.setItem('token', newToken)
    if (user) {
      localStorage.setItem('userInfo', JSON.stringify(user))
    }
  }

  function logout() {
    token.value = ''
    userInfo.value = null
    localStorage.removeItem('token')
    localStorage.removeItem('userInfo')
  }

  return { token, userInfo, isLoggedIn, isAdmin, setLogin, logout }
})
