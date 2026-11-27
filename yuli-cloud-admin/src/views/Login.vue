<template>
  <main class="brand-scene access-page">
    <section class="access-card" aria-labelledby="access-title">
      <img class="brand-wordmark" src="@/assets/brand/yuli-cloud-logo.png" alt="郁离云盘" />
      <h1 id="access-title">{{ heading }}</h1>
      <template v-if="accessState === 'error'">
        <p role="alert">暂时无法验证登录状态，请检查网络后重试。</p>
        <el-button type="primary" :loading="busy" @click="retry">重新验证</el-button>
      </template>
      <template v-else-if="accessState === 'denied'">
        <p role="alert">当前账号没有后台管理权限。</p>
        <el-button type="primary" :loading="busy" @click="switchAccount">切换账号</el-button>
      </template>
      <form v-else @submit.prevent="login">
        <label for="email">邮箱</label>
        <el-input id="email" type="email" required autocomplete="username" v-model.trim="email" />
        <label for="password">密码</label>
        <el-input id="password" type="password" required show-password autocomplete="current-password" v-model="password" />
        <label for="captcha">图片验证码</label>
        <div class="captcha-row">
          <el-input id="captcha" required autocomplete="off" v-model.trim="checkCode" />
          <button type="button" class="captcha-refresh" aria-label="刷新验证码" @click="refreshCode">
            <img :src="captchaUrl" alt="图片验证码" width="110" height="40" />
          </button>
        </div>
        <el-button type="primary" native-type="submit" :loading="busy">登录</el-button>
      </form>
    </section>
  </main>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import md5 from 'js-md5'
import Request from '@/utils/Request'
import Message from '@/utils/Message'
import { accessState, signOut } from '@/utils/session'
import { adminDestination } from '@/router'

const route = useRoute()
const router = useRouter()
const email = ref('')
const password = ref('')
const checkCode = ref('')
const nonce = ref(Date.now())
const captchaUrl = computed(() => '/api/checkCode?type=0&time=' + nonce.value)
const busy = ref(false)
const heading = computed(() => ({
  denied: '访问受限',
  error: '连接失败'
}[accessState.value] || '后台管理登录'))

function refreshCode() {
  nonce.value = Date.now()
  checkCode.value = ''
}

async function retry() {
  if (busy.value) return
  busy.value = true
  try {
    await router.replace(adminDestination(route.query.next))
  } finally {
    busy.value = false
  }
}

async function switchAccount() {
  if (busy.value) return
  busy.value = true
  try {
    await signOut()
    refreshCode()
  } catch {
    Message.error('退出失败，请重试')
  } finally {
    busy.value = false
  }
}

async function login() {
  if (busy.value) return
  busy.value = true
  try {
    const result = await Request({
      url: '/login',
      params: { email: email.value, password: md5(password.value), checkCode: checkCode.value }
    })
    if (!result) {
      refreshCode()
      return
    }
    password.value = ''
    await router.replace(adminDestination(route.query.next))
  } finally {
    busy.value = false
  }
}
</script>

<style scoped>
.access-page { display: grid; align-items: safe center; padding: clamp(20px, 7vw, 120px); }
.access-card { width: min(100%, 380px); padding: 32px; border-radius: 14px; background: white; color: #273448; }
.brand-wordmark { width: 170px; }
h1 { margin: 22px 0; font-size: 23px; }
form { display: grid; gap: 8px; }
label:not(:first-child) { margin-top: 6px; }
.captcha-row { display: flex; align-items: center; gap: 8px; }
.captcha-refresh { flex-shrink: 0; background: transparent; cursor: pointer; }
form > button { margin-top: 12px; }
</style>
