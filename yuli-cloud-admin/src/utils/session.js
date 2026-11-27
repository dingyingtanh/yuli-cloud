import axios from 'axios'
import { shallowRef } from 'vue'
import VueCookies from 'vue-cookies'

const client = axios.create({
  baseURL: '/api',
  timeout: 15000,
  headers: { 'X-Requested-With': 'XMLHttpRequest' }
})

export const sessionUser = shallowRef(null)
export const accessState = shallowRef('login')

export function setAccess(state, user = null) {
  sessionUser.value = user
  accessState.value = state
  if (user) VueCookies.set('userInfo', user, '7d', '/')
  else if (state === 'login') VueCookies.remove('userInfo', '/')
}

export async function checkSession() {
  try {
    const { data } = await client.post('/getUserInfo')
    if (data.code === 901 || (data.code === 200 && data.data == null)) {
      setAccess('login')
    } else if (data.code === 200 && typeof data.data === 'object') {
      setAccess(data.data.isAdmin === true ? 'admin' : 'denied', data.data)
    } else {
      setAccess('error')
    }
  } catch (error) {
    setAccess(error.response?.status === 401 ? 'login' : 'error')
  }
  return accessState.value
}

export async function signOut() {
  const { data } = await client.post('/logout')
  if (data.code !== 200 && data.code !== 901) throw new Error('退出失败，请重试')
  setAccess('login')
}
