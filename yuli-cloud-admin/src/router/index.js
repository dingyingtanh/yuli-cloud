import { createRouter, createWebHistory } from 'vue-router'
import { checkSession } from '@/utils/session'

export const adminPages = [
  { path: '/settings/fileList', title: '用户文件', component: () => import('@/views/admin/FileList.vue') },
  { path: '/settings/userList', title: '用户管理', component: () => import('@/views/admin/UserList.vue') },
  { path: '/settings/sysSetting', title: '系统设置', component: () => import('@/views/admin/SysSetting.vue') }
]

export function adminDestination(value) {
  const path = typeof value === 'string' ? value.split(/[?#]/, 1)[0] : ''
  const normalized = path.replace(/\/$/, '').toLowerCase()
  const page = adminPages.find(page => page.path.toLowerCase() === normalized)
  return page ? page.path + value.slice(path.length) : adminPages[0].path
}

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    { path: '/login', name: 'login', component: () => import('@/views/Login.vue') },
    {
      path: '/',
      component: () => import('@/views/AdminLayout.vue'),
      children: [
        { path: '', redirect: adminPages[0].path },
        ...adminPages.map(page => ({
          path: page.path, name: page.path.split('/').pop(), component: page.component, meta: { title: page.title }
        }))
      ]
    },
    { path: '/:pathMatch(.*)*', redirect: adminPages[0].path }
  ]
})

router.beforeEach(async (to, from) => {
  if (to.name === 'login') {
    // 直接访问登录入口时也识别浏览器已有的服务端会话。
    if (!from.matched.length && await checkSession() === 'admin') {
      return adminDestination(to.query.next)
    }
    return true
  }
  if (await checkSession() === 'admin') return true
  return { name: 'login', query: { next: to.fullPath }, replace: true }
})

export default router
