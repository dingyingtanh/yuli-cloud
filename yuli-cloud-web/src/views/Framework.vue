<template>
  <div class="framework">
    <div class="header brand-bar">
      <router-link class="brand-home-link" to="/main/all" aria-label="郁离云盘首页">
        <img src="@/assets/brand/yuli-cloud-icon.png" alt="" />
        <span>郁离云盘</span>
      </router-link>
      <div class="right-panel">
        <!-- Popover 气泡卡片 -->
        <!--trigger 触发方式
		 :v-model:visible  Popover是否显示 
		 :offset 浮层偏移量, Popover 是在 Tooltip,基础上开发的， Popover的 offset 是 undefined, 但Tooltip 的 offset 是12
		 transition 定义渐变动画，默认是 el-fade-in-linear
		 hide-after	延迟关闭，单位毫秒
		 popper-style	为 popper 自定义样式-->
        <el-popover width="min(800px, 94vw)"
                    trigger="click"
                    v-model:visible="showUploader" 
                    :offset="20"
                    transition="none"
                    :hide-after="0"
                    :popper-style="{padding: '0px'}">
          <!-- #是v - slot 是插槽  -->
          <template #reference>
            <button type="button" class="iconfont icon-transfer" aria-label="传输列表"></button>
          </template>
          <template #default>
			<Uploader ref="uploaderRef" @uploadCallback="uploadCallbackHandler"></Uploader>
		  </template>
        </el-popover>
        <el-dropdown trigger="click">
          <button type="button" class="user-info" :aria-label="userInfo.nickName + '的账号菜单'">
            <div class="avatar">
				<Avatar :userId="userInfo.userId" :avatar="userInfo.avatar" :timestamp="timestamp" :width="40"></Avatar>
			</div>
            <span class="nick-name">{{ userInfo.nickName }}</span>
          </button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item v-if="userInfo.isAdmin" @click.self="adminLink?.click()">
                <a ref="adminLink" class="admin-link" href="/admin/" target="_blank" rel="noopener"
                   tabindex="-1" aria-label="后台管理（新标签页打开）">
                  后台管理 <span aria-hidden="true">↗</span>
                </a>
              </el-dropdown-item>
              <el-dropdown-item @click="updateAvatar">修改头像</el-dropdown-item>
              <el-dropdown-item @click="updatePassword">修改密码</el-dropdown-item>
              <el-dropdown-item @click="logout">退出</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </div>
    <div class="body">
      <div class="left-sider">
        <nav class="menu-list" aria-label="工作台导航">
          <router-link v-for="item in visibleMenus" :key="item.menuCode" :to="item.path"
                       class="menu-item" :class="{ active: item.menuCode === currentMenu.menuCode }">
            <span :class="['iconfont', 'icon-' + item.icon]" aria-hidden="true"></span>
            <span class="text">{{ item.name }}</span>
          </router-link>
        </nav>
        <div class="menu-sub-list">
          <nav class="category-nav" :aria-label="currentMenu.name + '导航'">
            <router-link v-for="sub in currentMenu.children" :key="sub.path" :to="sub.path"
                         class="menu-item-sub" exact-active-class="active">
              <span v-if="sub.icon" :class="['iconfont', 'icon-' + sub.icon]" aria-hidden="true"></span>
              <span class="text">{{ sub.name }}</span>
            </router-link>
          </nav>
          <div class="tips" v-if="currentMenu.tips">{{ currentMenu.tips }}</div>
          <div class="space-info">
            <div class="space-heading">
              <span>空间使用</span>
              <button type="button" class="iconfont icon-refresh" aria-label="刷新空间用量"
                      :disabled="spaceLoading" @click="getUseSpace"></button>
            </div>
            <template v-if="useSpaceInfo">
              <el-progress :percentage="spacePercentage" :show-text="false" color="#6366f1" aria-label="已用空间比例" />
              <div class="space-use">
                {{ proxy.Utils.size2Str(useSpaceInfo.userSpace) || '0 B' }} / {{ proxy.Utils.size2Str(useSpaceInfo.totalSpace) || '0 B' }}
              </div>
            </template>
            <div v-else class="space-use" role="status">{{ spaceLoading ? '正在读取…' : '暂时无法获取用量' }}</div>
          </div>
        </div>
      </div>
      <main class="body-content">
        <router-view v-slot="{ Component }">
          <component ref="routerViewRef" :is="Component" @addFile="addFile"
		  @reload="getUseSpace"></component>
        </router-view>
      </main>
    </div>
  </div>
  <UpdateAvatar 
  ref="updateAvatarRef" 
  @updateAvatar="reloadAvater">
  </UpdateAvatar>
  <UpdatePassword ref="updatePasswordRef"></UpdatePassword>
</template>

<script setup>
import { ref, computed, getCurrentInstance, nextTick } from "vue"
const { proxy } = getCurrentInstance()
import { useRouter, useRoute } from 'vue-router'
import UpdateAvatar from "./UpdateAvatar.vue";
import UpdatePassword from "./UpdatePassword.vue";
import Uploader from "@/views/main/Uploader.vue";
const router = useRouter()
const route = useRoute()
const api = {
	logout:'/logout',
	getUseSpace:"/getUseSpace"
}
const timestamp = ref(0)
// debugger
const showUploader = ref(false)
//上传文件
const uploaderRef = ref()
const addFile = (data) =>{
	const {file, filePid} = data
	showUploader.value = true
	uploaderRef.value.addFile(file, filePid)

}
// 上传文件回调
const routerViewRef = ref()
const uploadCallbackHandler = () => {
	nextTick(() => {
		// 刷新当前页面数据
		if (routerViewRef.value && routerViewRef.value.reload) {
			routerViewRef.value.reload()
		}
		// 更新用户空间
		getUseSpace()
		// 显示上传成功提示
		proxy.Message.success('文件上传成功')
	})
}
const userInfo = ref(proxy.VueCookies.get('userInfo'))
const adminLink = ref(null)
const menus = [
  {
	icon: "cloude",
    name: "首页",
    menuCode: "main",
    path: "/main/all",
    allShow: true,
    children: [
      {
        icon: "all",
        name: "全部",
        category: "all",
        path: "/main/all",
      },
      {
        icon: "video",
        name: "视频",
        category: "video",
        path: "/main/video",
      },
      {
        icon: "music",
        name: "音频",
        category: "music",
        path: "/main/music",
      }, {
        icon: "image",
        name: "图片",
        category: "image",
        path: "/main/image",
      }, {
        icon: "doc",
        name: "文档",
        category: "doc",
        path: "/main/doc",
      },
      {
        icon: 'more',
        name: "其他",
        category: "others",
        path: "/main/others"
      }
    ]
  },
  {
    path: "/myshare",
    icon: "share",
    name: "分享",
    allShow: true,
    menuCode: "share",
    children: [
      {
        name: "分享记录",
        path: "/myshare",
      }
    ]
  },
  {
    path: "/recycle",
    icon: "del",
    name: "回收站",
    menuCode: "recycle",
    tips: "回收站为你保存10天内删除的文件",
    allShow: true,
    children: [
      {
        name: "删除的文件",
        path: "/recycle"
      }
    ]
  }
]
const visibleMenus = menus.filter(item => item.allShow)
const currentMenu = computed(() => menus.find(item => item.menuCode === route.meta.menuCode) || menus[0])
//修改头像
const updateAvatarRef = ref();
/**
 * 触发更新头像功能
 * 此函数通过引用更新头像组件的实例方法来展示用户信息
 * 主要用于在用户想要更新其头像时调用
 */
// 调用此函数以更新用户头像
// 它通过调用updateAvatarRef组件的show方法并传递当前的userInfo来实现
// 这里的userInfo是当前用户的信息对象，updateAvatarRef是用于更新头像的组件或函数的引用
const updateAvatar = ()=> {
  updateAvatarRef.value.show(userInfo.value)
}

/**
 * 重新加载用户头像
 * 此函数用于从VueCookies中获取当前用户的用户信息，并更新时间戳
 * 主要目的是在需要时同步最新的用户信息和操作时间
 */
const reloadAvater = () => {
  // 从VueCookies中获取存储的用户信息，并赋值给userInfo变量
  userInfo.value = proxy.VueCookies.get('userInfo')
  // 获取当前时间的时间戳，并赋值给timestamp变量，用于记录操作时间
  timestamp.value = new Date().getTime();
}
//修改密码
const updatePasswordRef = ref();
const updatePassword = () => {
	updatePasswordRef.value.show()
}
//退出
const logout = async () => {
	proxy.Confirm('你确定要退出吗',async ()=>{
	let result = await proxy.Request({
	   url: api.logout
	})
	if(!result){
	  return;
	}
	proxy.VueCookies.remove('userInfo');
	router.push('/')
	})
	
}
//获取用户空间
const useSpaceInfo = ref(null)
const spaceLoading = ref(false)
const spacePercentage = computed(() => {
  const { userSpace, totalSpace } = useSpaceInfo.value
  return totalSpace > 0 ? Math.min(100, Math.max(0, (userSpace / totalSpace) * 100)) : 0
})
let lastSpaceRequest = 0
const getUseSpace = async () => {
  const requestId = ++lastSpaceRequest
  spaceLoading.value = true
  try {
    const result = await proxy.Request({ url: api.getUseSpace, showLoading: false })
    if (requestId === lastSpaceRequest && result) useSpaceInfo.value = result.data
  } finally {
    if (requestId === lastSpaceRequest) spaceLoading.value = false
  }
}
getUseSpace()

</script>

<style lang="scss" scoped>
.admin-link {
  color: inherit;
  text-decoration: none;
}

.framework {
	width: 100%;
	height: 100%;
	display: flex;
	flex-direction: column;
	overflow: hidden;
}

.header {
	box-shadow: 0px 3px 10px 0 rgb(0 0 0 / 6%);
	height: 56px;
	min-height: 56px;
	padding-left: 24px;
	padding-right: 24px;
	position: relative;
	z-index: 200;
	display: flex;
	align-items: center;
	justify-content: space-between;
	flex-shrink: 0;
	
	.right-panel {
		display: flex;
		align-items: center;
		.icon-transfer {
			width: 40px;
			height: 40px;
			border-radius: 8px;
			color: inherit;
			background: transparent;
			margin-right: 20px;
			cursor: pointer;
			font-size: 20px;
		}
		.user-info {
			font: inherit;
			color: inherit;
			background: transparent;
			margin-right: 10px;
			display: flex;
			align-items: center;
			cursor: pointer;
			.avatar {
				margin: 0px 5px 0px 15px;
			}
			.nick-name {
				color: #e0e7ff;
				white-space: nowrap;
				max-width: 150px;
				overflow: hidden;
				text-overflow: ellipsis;
			}
		}
	}
}

.body {
  display: flex;
  flex: 1;
  min-height: 0;
  overflow: hidden;
  background: #1b315c url('@/assets/brand/yuli-cloud-home.webp') center bottom / cover no-repeat;

  .left-sider {
    display: flex;
    flex-shrink: 0;
    border-right: 1px solid rgb(153 173 207 / 54%);
  }
  .menu-list {
    display: flex;
    flex-direction: column;
    width: 80px;
    gap: 4px;
    padding: 12px 6px;
    overflow-y: auto;
    border-right: 1px solid rgb(174 196 244 / 24%);
    background: linear-gradient(175deg, rgb(27 37 81 / 94%), rgb(37 58 112 / 75%) 54%, rgb(26 43 83 / 43%));
  }
  .menu-item, .menu-item-sub {
    display: flex;
    align-items: center;
    text-decoration: none;
    color: #495770;
    border-radius: 8px;
    &:hover { background: #e9edf7; }
    &:focus-visible { outline: 2px solid #544cbd; outline-offset: -2px; }
    &.active { background: #e6e8ff; color: #433da1; font-weight: 650; }
  }
  .menu-item {
    color: #eaf1ff;
    flex-direction: column;
    justify-content: center;
    gap: 5px;
    padding: 12px 4px;
    font-size: 14px;
    &:hover { background: rgb(184 203 255 / 18%); }
    &:focus-visible { outline-color: #9bdcff; }
    &.active { color: #fff; background: #514cba; box-shadow: inset 0 0 0 1px rgb(211 219 255 / 32%); }
    .iconfont { font-size: 24px; }
  }
  .menu-sub-list {
    display: flex;
    flex-direction: column;
    width: 184px;
    gap: 12px;
    padding: 18px 12px 12px;
    overflow-y: auto;
    background: linear-gradient(160deg, #f8faff, rgb(236 241 255 / 94%) 56%, rgb(221 233 255 / 85%));
  }
  .category-nav { display: flex; flex-direction: column; gap: 4px; }
  .menu-item-sub {
    min-height: 40px;
    padding: 0 16px;
    gap: 12px;
    .iconfont { font-size: 15px; }
  }
  .tips, .space-use { font-size: 12px; line-height: 1.5; color: #56647c; }
  .tips { padding: 0 8px; }
  .space-info {
    margin-top: auto;
    border-top: 1px solid #e1e5ef;
    padding: 8px 6px 2px;
  }
  .space-heading {
    display: flex;
    align-items: center;
    justify-content: space-between;
    font-weight: 600;
    .icon-refresh {
      width: 32px;
      height: 32px;
      border-radius: 6px;
      color: #504bc7;
      background: transparent;
      cursor: pointer;
      &:focus-visible { outline: 2px solid #544cbd; }
      &:hover { background: #eef0ff; }
      &:disabled { opacity: .45; }
    }
  }
  .space-use { margin-top: 6px; font-variant-numeric: tabular-nums; }
  .body-content {
    flex: 1;
    min-width: 0;
    min-height: 0;
    padding: 20px;
    overflow: auto;
    background: linear-gradient(162deg, rgb(249 251 255 / 98%) 5%, rgb(242 246 255 / 94%) 50%, rgb(226 236 252 / 79%));
    &:has(.drive-empty-state) {
      background: linear-gradient(to bottom, #f5f8ff, rgb(241 246 255 / 96%) 90px, rgb(212 226 252 / 40%) 48%, rgb(89 123 182 / 15%));
    }
  }
}

@media (max-width: 1024px) {
  .header { padding-inline: 16px; }
  .body .left-sider {
    .menu-list { width: 68px; }
    .menu-sub-list { width: 162px; min-width: 0; }
  }
  .body .body-content { padding: 14px; }
}

@media (max-width: 720px) {
  .header {
    padding-inline: 12px;
    .right-panel .icon-transfer { margin-right: 6px; }
    .right-panel .user-info { margin-right: 0; }
    .right-panel .user-info .nick-name { max-width: 22vw; }
  }
  .body {
    flex-direction: column;
    background-position: 67% bottom;
    .left-sider { display: block; border: 0; border-bottom: 1px solid #e1e5ef; }
    .left-sider .menu-list {
      flex-direction: row;
      width: 100%;
      padding: 4px 8px;
      border: 0;
    }
    .menu-item { flex: 1; flex-direction: row; min-height: 40px; padding: 4px; }
    .menu-item .iconfont { font-size: 18px; }
    .left-sider .menu-sub-list {
      flex-direction: row;
      align-items: center;
      width: 100%;
      gap: 12px;
      padding: 4px 10px;
      overflow-x: auto;
    }
    .category-nav { flex-direction: row; flex-shrink: 0; }
    .menu-item-sub { min-height: 40px; padding-inline: 10px; }
    .menu-item-sub .iconfont { display: none; }
    .tips { flex-shrink: 0; }
    .space-info {
      flex: 0 0 auto;
      margin: 0 0 0 auto;
      padding: 0 4px 0 12px;
      border: 0;
      border-left: 1px solid #e1e5ef;
    }
    .space-heading { height: 20px; font-size: 12px; }
    .space-heading .icon-refresh { height: 24px; width: 28px; }
    .space-use { margin-top: 2px; white-space: nowrap; }
    .body-content { padding: 10px; }
  }
}
</style>
