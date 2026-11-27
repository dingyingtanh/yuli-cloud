import { createApp } from 'vue'
import App from './App.vue'
import router from './router'

// 引入图标
import '@/assets/icon/iconfont.css'
import '@/assets/base.scss'
import '@/assets/responsive.scss'

// 引入cookies
import VueCookies from 'vue-cookies'

// 全局组件
import Dialog from '@/components/Dialog.vue'
import Avatar from '@/components/Avatar.vue'
import Table from '@/components/Table.vue'
import Icon from '@/components/Icon.vue'
import NoData from '@/components/NoData.vue'
import FolderSelect from '@/components/FolderSelect.vue'
import Navigation from '@/components/Navigation.vue'
import Preview from '@/components/preview/Preview.vue'
import Window from '@/components/Window.vue'

// 工具方法
import Verify from '@/utils/Verify'
import Message from '@/utils/Message'
import Request from '@/utils/Request'
import Confirm from '@/utils/Confirm'
import Utils from '@/utils/Utils'

const app = createApp(App)

// 注册全局组件
app.component('Dialog', Dialog)
app.component('Avatar', Avatar)
app.component('Table', Table)
app.component('Icon', Icon)
app.component('NoData', NoData)
app.component('FolderSelect', FolderSelect)
app.component('Navigation', Navigation)
app.component('Preview', Preview)
app.component('Window', Window)

// 使用插件
app.use(VueCookies)
app.use(router)

// 配置全局属性
app.config.globalProperties.Verify = Verify
app.config.globalProperties.Message = Message
app.config.globalProperties.Request = Request
app.config.globalProperties.Utils = Utils
app.config.globalProperties.VueCookies = VueCookies
app.config.globalProperties.Confirm = Confirm
app.config.globalProperties.globalInfo = {
	avatarUrl: "/api/getAvatar/"
}

app.mount('#app')

