<template>
  <main class="brand-scene login-page">
    <div class="login-panel">
      <el-form class="login-register"
               :model="formData"
               :rules="rules"
               ref="formDataRef"
               label-position="top"
               @submit.prevent="doSubmit">
        <header class="brand-intro">
          <img class="brand-wordmark" src="@/assets/brand/yuli-cloud-logo.png" alt="郁离云盘 · YULI CLOUD" />
          <p class="brand-tagline">你的专属数字星港。</p>
        </header>
        <h1>{{ opType === 1 ? '登录云盘' : opType === 0 ? '注册账号' : '重置密码' }}</h1>
        <el-form-item label="邮箱" prop="email">
          <el-input size="large" type="email" autocomplete="email" clearable
                    placeholder="请输入邮箱" v-model.trim="formData.email" />
        </el-form-item>
        <el-form-item v-if="opType === 1" label="密码" prop="password">
          <el-input size="large" type="password" autocomplete="current-password" show-password
                    placeholder="请输入密码" v-model.trim="formData.password" />
        </el-form-item>
        <template v-else>
          <el-form-item label="邮箱验证码" prop="emailCode">
            <div class="input-row">
              <el-input size="large" autocomplete="one-time-code"
                        placeholder="请输入邮箱验证码" v-model.trim="formData.emailCode" />
              <el-button size="large" @click="getEmailCode">获取验证码</el-button>
            </div>
            <el-popover placement="top" :width="240" trigger="click">
              <p>请确认邮箱地址是否正确，并检查垃圾邮件文件夹。</p>
              <template #reference>
                <button class="text-action" type="button">未收到验证码？</button>
              </template>
            </el-popover>
          </el-form-item>
          <el-form-item v-if="opType === 0" label="昵称" prop="nickName">
            <el-input size="large" autocomplete="nickname" placeholder="请输入昵称"
                      v-model.trim="formData.nickName" maxlength="20" />
          </el-form-item>
          <el-form-item :label="opType === 2 ? '新密码' : '密码'" prop="registerPassword">
            <el-input size="large" type="password" autocomplete="new-password" show-password
                      placeholder="请输入密码" v-model.trim="formData.registerPassword" />
          </el-form-item>
          <el-form-item label="确认密码" prop="reRegisterPassword">
            <el-input size="large" type="password" autocomplete="new-password" show-password
                      placeholder="请再次输入密码" v-model.trim="formData.reRegisterPassword" />
          </el-form-item>
        </template>
        <el-form-item label="图形验证码" prop="checkCode">
          <div class="input-row">
            <el-input size="large" autocomplete="off" placeholder="请输入图中字符"
                      v-model.trim="formData.checkCode" />
            <button type="button" class="captcha" aria-label="刷新图形验证码" @click="changeChekCode(0)">
              <img :src="checkCodeUrl" alt="图形验证码" />
            </button>
          </div>
        </el-form-item>
        <div v-if="opType === 1" class="login-options">
          <el-checkbox v-model="formData.rememberMe">记住我</el-checkbox>
          <button class="text-action" type="button" @click="showPanel(2)">忘记密码？</button>
        </div>
        <el-button type="primary" native-type="submit" class="op-btn" size="large">
          {{ opType === 1 ? '登录' : opType === 0 ? '注册' : '重置密码' }}
        </el-button>
        <div class="account-action">
          <template v-if="opType === 1">
            还没有账号？ <button class="text-action" type="button" @click="showPanel(0)">注册账号</button>
          </template>
          <button v-else class="text-action" type="button" @click="showPanel(1)">返回登录</button>
        </div>
      </el-form>
      <footer>郁离云盘 · Developed by Yuli</footer>
    </div>
    <Dialog :show="dialogConfig4SendMailCode.show"
            :title="dialogConfig4SendMailCode.title"
            :buttons="dialogConfig4SendMailCode.buttons"
            width="min(480px, 94vw)"
            :showCancel="false"
            @close="dialogConfig4SendMailCode.show = false">
      <el-form :model="formData4SendMailCode" :rules="rules" ref="formData4SendMailCodeRef"
               label-position="top" @submit.prevent="sendEmailCode">
        <el-form-item label="邮箱">{{ formData.email }}</el-form-item>
        <el-form-item label="验证码" prop="checkCode">
          <div class="input-row">
            <el-input size="large" placeholder="请输入图中字符" v-model.trim="formData4SendMailCode.checkCode" />
            <button type="button" class="captcha" aria-label="刷新图形验证码" @click="changeChekCode(1)">
              <img :src="checkCodeUrl4SendMailCode" alt="图形验证码" />
            </button>
          </div>
        </el-form-item>
      </el-form>
    </Dialog>
  </main>
</template>
<script setup>
// 在某些情况下，可能需要直接访问组件实例上的其他属性或方法，而这些属性或方法在组件的 setup 函数中无法直接访问。
//通过获取 proxy 对象，可以使用它来访问组件的其他部分
import { ref, reactive, getCurrentInstance, nextTick, onMounted } from "vue"
import { useRouter, useRoute } from 'vue-router'
import md5 from 'js-md5';
const { proxy, message } = getCurrentInstance();
const router = useRouter();
const route = useRoute();

const api = {
  checkCode: "/api/checkCode",
  sendEmailCode: "/sendEmailCode",
  register: "/register",
  login: "/login",
  resetPwd: "/resetPwd",
  qqlogin: "/qqlogin"
}
//操作类型 0 注册 1 登录 2 忘记密码
const opType = ref(1);
const showPanel = (type) => {
  opType.value = type;
  restForm()
}
onMounted(() => {
  // 初始化表单数据
  showPanel(1);
})
/**
 * 检查重复密码是否与注册密码一致
 * 
 * @param {Object} rule - 验证规则对象，包含验证规则的信息
 * @param {string} value - 用户输入的重复密码
 * @param {Function} callback - 回调函数，用于报告验证成功或错误
 */
const checkRePasswrod = (rule, value, callback) => {
  // 检查重复密码是否与注册密码一致
  if (value !== formData.value.registerPassword) {
    // 如果密码不一致，则通过回调函数返回错误信息
    callback(new Error(rule.message))
  } else {
    // 如果密码一致，则通过回调函数报告验证成功
    callback()
  }
}
const formData = ref({});
const formDataRef = ref();
const rules = {
  email: [
    { required: true, message: "请输入正确的邮箱" },
    { validator: proxy.Verify.email, message: "请输入正确的邮箱" }
  ],
  password: [{ required: true, message: "请输入密码" }],
  emailCode: [{ required: true, message: "请输入邮箱验证码" }],
  nickName: [{ required: true, message: "请输入昵称" }],
  registerPassword: [
    { required: true, message: "请输入密码" },
    { validator: proxy.Verify.password, message: "密码只能是 数字，字母，特殊字符 8-18位" }
  ],
  reRegisterPassword: [
    { required: true, message: "请再次输入密码" },
    { validator: checkRePasswrod, message: "两次输入的密码不一致" }
  ],
  checkCode: [{ required: true, message: "请输入图片验证码 " }],
};
const checkCodeUrl = ref(api.checkCode)
const checkCodeUrl4SendMailCode = ref(api.checkCode)
//这个参数为什么要传0  是为了让验证码刷新
const changeChekCode = (type) => {

  if (type === 0) {
    //  这里就类似换个时间请求  验证码 从而不走本地缓存
    checkCodeUrl.value = api.checkCode + "?type=" + type + "&time=" + new Date().getTime();
  } else {
    checkCodeUrl4SendMailCode.value = api.checkCode + "?type=" + type + "&time=" + new Date().getTime();
  }

}
//发送邮箱验证码
const formData4SendMailCode = ref({})
const formData4SendMailCodeRef = ref()
const dialogConfig4SendMailCode = reactive({
  show: false,
  title: "发送邮箱验证码",
  buttons: [
    {
      type: "primary",
      text: "发送验证码",
      click: (e) => {
        sendEmailCode()
      }
    }
  ]
})
const getEmailCode = () => {
  // validateField 验证具体的某个字段。
  // validateField方法接收一个回调函数作为参数，这个回调函数会在验证完成后被调用，并且会传入一个布尔值valid，
  // 用于表示字段是否验证通过。根据valid的值，可以在控制台输出相应的验证结果。
  formDataRef.value.validateField("email", (valid) => {
    if (!valid) {
      return
    }
    dialogConfig4SendMailCode.show = true;
    //清空弹窗验证码
    // 确保 DOM 更新完成：当你在 Vue 中更新数据后，DOM 并不会立即更新。Vue 会将多个数据更新操作收集起来，然后一次性地更新 DOM，以提高性能。nextTick可以让你在 DOM 更新完成后执行一些操作，确保你操作的是最新的 DOM 状态。
    // 异步执行回调：nextTick接受一个回调函数作为参数，并将其放入微任务队列中，在下次 DOM 更新循环之后执行。这意味着它会在所有同步代码执行完毕后，但在浏览器进行下一次重绘之前执行。
    nextTick(() => {
      //重新刷新验证码
      changeChekCode(1),
        // resetFields	重置该表单项，将其值重置为初始值，并移除校验结果 Element Plus Logo
        formData4SendMailCodeRef.value.resetFields()
      //   debugger
      formData4SendMailCode.value = {
        email: formData.value.email
      }
    })
  })
}
//发送邮箱验证码
const sendEmailCode = () => {
  formData4SendMailCodeRef.value.validate(async (valid) => {
    if (!valid) {
      return
    }
    const params = Object.assign({}, formData4SendMailCode.value)
    params.type = opType.value == 0 ? 0 : 1;
    let result = await proxy.Request({
      url: api.sendEmailCode,
      params: params,
      errorCallback: () => {
        changeChekCode(1)
      }
    })
    if (!result) {
      return;
    }
    proxy.Message.success("验证码发送成功,请登录邮箱查看")
    dialogConfig4SendMailCode.show = false;
  })
}
//重置表单
const restForm = () => {
  changeChekCode(0)
  formDataRef.value.resetFields()
  formData.value = {}
  //登录
  if (opType.value === 1) {
    const cookieLoginInfo = proxy.VueCookies.get("loginInfo");
    if (cookieLoginInfo) {
      formData.value = cookieLoginInfo
    }
  }
}
/**
 * 登录、注册、重置密码 提交表单
 */
const doSubmit = () => {
  // validate 对整个表单的内容进行验证。 接收一个回调函数，或返回 Promise。
  formDataRef.value.validate(async (valid) => {
    if (!valid) {
      return
    }
    let params = {};
    Object.assign(params, formData.value);
    //操作类型 0 注册 1 登录 2 忘记密码
    //注册或忘记密码
    if (opType.value === 0 || opType.value === 2) {
      params.password = params.registerPassword
      delete params.registerPassword // 用于删除对象上的属性。
      delete params.reRegisterPassword // 用于删除对象上的属性。
    }
    //登录
    if (opType.value === 1) {
      let cookieLoginInfo = proxy.VueCookies.get("loginInfo");
      let cookiePassword = cookieLoginInfo == null ? null : cookieLoginInfo.password;
      if (params.password !== cookiePassword) {
        params.password = md5(params.password)
      }
    }
    let url = null;
    if (opType.value === 0) {
      url = api.register
    } else if (opType.value === 1) {
      url = api.login
    } else if (opType.value === 2) {
      url = api.resetPwd
    }
    let result = await proxy.Request({
      url: url,
      params: params,
      errorCallback: () => {
        changeChekCode(0);
      }
    })
    // debugger
    if (!result) {
      return
    }
    //注册返回
    if (opType.value === 0) {
      proxy.Message.success("注册成功，请登录");
      showPanel(1)
    } else if (opType.value === 1) {
      if (params.rememberMe) {
        const loginInfo = {
          email: params.email,
          password: params.password,
          rememberMe: params.rememberMe
        }
        //记住密码
        proxy.VueCookies.set("loginInfo", loginInfo, "7d");
      } else {
        //没有记住密码
        proxy.VueCookies.remove("loginInfo");
      }

      proxy.Message.success("登录成功");
      //存储cookie
      proxy.VueCookies.set("userInfo", result.data, "7d");
      //重定向到原始页面
      //   debugger
      const redirectUrl = route.query.redirectUrl;
      router.replace(typeof redirectUrl === "string" && redirectUrl.startsWith("/") ? redirectUrl : "/main/all")
    } else if (opType.value === 2) {
      proxy.Message.success("重置密码成功，请登录");
      showPanel(1)

    }

  })
}
</script>
<style lang="scss" scoped>
.login-page {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  padding: clamp(28px, 6vh, 72px) clamp(24px, 8vw, 160px);
}
.login-panel {
  width: min(100%, 404px);
  margin-block: auto;
}
.brand-wordmark { width: 200px; }
.brand-intro { margin-bottom: 24px; border-bottom: 1px solid #dbe2ef; }
.brand-tagline {
  margin: 10px 0 18px;
  color: #536078;
  font-size: 14px;
  letter-spacing: .12em;
}
.login-register {
  padding: clamp(22px, 3.5vw, 36px);
  border: 1px solid #e0e7ff;
  border-radius: 18px;
  background: #f8fafc;
  box-shadow: 0 22px 60px rgb(2 6 23 / 32%);
  h1 {
    margin: 0 0 24px;
    color: #17213c;
    font-size: clamp(25px, 3vw, 31px);
    font-weight: 650;
    line-height: 1.2;
  }
  :deep(.el-form-item__label) {
    margin-bottom: 6px;
    color: #36435c;
    line-height: 1.4;
    font-weight: 550;
  }
  :deep(.el-input__wrapper) { border-radius: 8px; }
}
.input-row {
  display: flex;
  align-items: stretch;
  gap: 8px;
  width: 100%;
  .el-input { flex: 1; min-width: 0; }
}
.captcha {
  height: 40px;
  flex: 0 0 auto;
  min-width: 78px;
  overflow: hidden;
  border-radius: 6px;
  background: #e2e8f0;
  cursor: pointer;
  img { height: 100%; width: auto; }
}
.login-options {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin: -4px 0 12px;
}
.text-action {
  color: #4546aa;
  background: transparent;
  font: inherit;
  cursor: pointer;
  &:hover { text-decoration: underline; }
}
.op-btn {
  width: 100%;
  min-height: 44px;
  border-radius: 8px;
  border: 0;
  background: #504bc7;
  font-weight: 600;
  &:hover { background: #403ba8; }
}
.account-action {
  margin-top: 18px;
  text-align: center;
  color: #586276;
}
footer { margin-top: 20px; color: #dbeafe; font-size: 12px; }
@media (max-width: 700px) {
  .login-page { align-items: center; padding: 24px 16px; }
  .brand-wordmark { width: 174px; }
  .brand-tagline { margin: 6px 0 18px; }
}
</style>
