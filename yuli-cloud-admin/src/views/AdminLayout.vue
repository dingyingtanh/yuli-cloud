<template>
  <div class="framework admin-layout">
    <header class="brand-bar">
      <img src="@/assets/brand/yuli-cloud-logo.png" alt="郁离云盘" />
      <strong>后台管理</strong>
      <span class="account">{{ sessionUser?.nickName }}</span>
      <button type="button" :disabled="busy" @click="logout">退出登录</button>
    </header>
    <nav aria-label="后台管理">
      <RouterLink v-for="page in adminPages" :key="page.path" :to="page.path">{{ page.title }}</RouterLink>
    </nav>
    <main>
      <h1>{{ route.meta.title }}</h1>
      <RouterView />
    </main>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { adminPages } from '@/router'
import { sessionUser, signOut } from '@/utils/session'
import Message from '@/utils/Message'

const router = useRouter()
const route = useRoute()
const busy = ref(false)

async function logout() {
  if (busy.value) return
  busy.value = true
  try {
    await signOut()
    await router.replace({ name: 'login' })
  } catch {
    Message.error('退出失败，请重试')
  } finally {
    busy.value = false
  }
}
</script>

<style scoped>
.admin-layout { height: 100%; overflow-y: auto; color: #26334a; background: #f5f7fa; }
header, nav { display: flex; align-items: center; padding-inline: clamp(12px, 4vw, 64px); }
header { gap: 14px; min-height: 64px; }
header img { width: 122px; max-width: 24vw; }
header strong { white-space: nowrap; }
.account { margin-left: auto; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
header button { color: white; background: transparent; cursor: pointer; white-space: nowrap; }
nav { background: white; gap: 6px; border-bottom: 1px solid #e2e6ef; }
nav a { padding: 15px 12px; text-decoration: none; color: #4c5970; border-bottom: 3px solid transparent; }
nav a.router-link-active { color: #3932a3; border-color: #504bc7; }
main { margin: clamp(10px, 2vw, 28px) clamp(8px, 4vw, 64px); padding: clamp(10px, 2vw, 28px); background: white; border-radius: 10px; }
h1 { font-size: 22px; margin: 0 0 16px; }
@media (max-width: 540px) {
  header { gap: 8px; min-height: 52px; }
  nav { justify-content: space-around; }
}
</style>
