import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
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
  const isStaff = computed(() => {
    const role = userInfo.value?.role
    return role === 'OPERATOR' || role === 'CHECKER'
  })
  const displayName = computed(() => {
    const user = userInfo.value
    if (!user) return '未登录'
    return user.realName || user.username || `用户${user.id ?? ''}`
  })

  function setLogin(newToken: string, user: UserVO | null = null) {
    token.value = newToken
    userInfo.value = user
    localStorage.setItem('token', newToken)
    if (user) {
      localStorage.setItem('userInfo', JSON.stringify(user))
    }
  }

  function updateUser(user: UserVO) {
    userInfo.value = user
    localStorage.setItem('userInfo', JSON.stringify(user))
  }

  function logout() {
    token.value = ''
    userInfo.value = null
    localStorage.removeItem('token')
    localStorage.removeItem('userInfo')
  }

  return { token, userInfo, isLoggedIn, isStaff, displayName, setLogin, updateUser, logout }
})
