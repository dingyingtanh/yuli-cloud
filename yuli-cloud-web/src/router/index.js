import { createRouter, createWebHistory } from 'vue-router'
import VueCookies from 'vue-cookies';

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      name: 'Login',
      component: () => import("@/views/Login.vue")
    },
	{
		path: '/Framework',
      name: 'Framework',
      component: () => import("@/views/Framework.vue"),
	  children:[
		{
			path:'',
			redirect: '/main/all'
		},
		{
			path:'/main/:category',
			name:'首页',
			meta:{
				needLogin:true,
				menuCode:'main'
			},
			component:()=> import("@/views/main/Main.vue")
		},
		{
			path:'/myshare',
			name:'我的分享',
			meta:{
				needLogin:true,
				menuCode:'share'
			},
			component:()=> import("@/views/share/Share.vue")
		},
		{
			path:'/recycle',
			name:'回收站',
			meta:{
				needLogin:true,
				menuCode:'recycle'
			},
			component:() => import("@/views/recycle/Recycle.vue")
		}
	  ]
    },
	{
      path: '/settings/:page(fileList|userList|sysSetting)',
      name: 'LegacyAdmin',
      beforeEnter: to => {
        window.location.replace('/admin' + to.fullPath)
        return false
      }
    },
    {
      path: '/shareCheck/:shareId',
      name: '分享文件校验',
      component: () => import("@/views/webshare/ShareCheck.vue")
    }, 	
	{
      path: '/share/:shareId',
      name: '分享文件',
      component: () => import("@/views/webshare/Share.vue")
    }
  ]
})
// 路由全局前置守卫：检查登录状态
router.beforeEach((to, from, next) => {
	const userInfo = VueCookies.get("userInfo")
	if (to.meta.needLogin && !userInfo) {
		router.push("/")
		return
	}
	next()
})

export default router
