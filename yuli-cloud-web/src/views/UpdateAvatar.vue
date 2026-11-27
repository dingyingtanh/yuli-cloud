<template>
  <div>
	<Dialog
	  :show="dialogConfig.show"
	  :title="dialogConfig.title"
	  :buttons="dialogConfig.buttons"
	  width="500px"
	  :showCancel="false"
	  @close="dialogConfig.show = false"> 
	  <el-form
		:model="formData"
		ref="formDataRef"
		label-width="80px"
		@submit.prevent
	  >
		<el-form-item label="昵称" >
			{{ formData.nickName }}
		</el-form-item>		
		<el-form-item label="头像" prop="" >
			<AvatarUpload v-if="dialogConfig.show" v-model="formData.avatar"></AvatarUpload>
		</el-form-item>
	  </el-form>
	</Dialog>
  </div>
</template>

<script setup>
import { ref, reactive, getCurrentInstance, nextTick } from "vue"
const { proxy } = getCurrentInstance();
import AvatarUpload from '@/components/AvatarUpload.vue'
const api = {
	updateUserAvatar:"updateUserAvatar",
}

const formData = ref({});
const formDataRef = ref();
/**
 * 显示对话框并初始化表单数据
 * 
 * 该函数接受一个数据对象作为参数，将其复制并调整后赋值给 formData.value，
 * 以便在对话框中显示和编辑这些数据同时，该函数还会设置对话框的显示状态
 * 
 * @param {Object} data - 包含用户信息的对象，包括 userId 和 avatar 等属性
 */
const show = (data) => {
	// debugger
  // 将传入的数据对象复制给 formData.value，作为表单的初始数据
  formData.value = Object.assign({}, data);
  
  // 创建并设置 avatar 属性，包含 userId 和 qqAvatar，用于显示用户头像
  formData.value.avatar = { userId: data.userId, qqAvatar: data.avatar };
  
  // 设置对话框显示状态为 true，使其可见
  dialogConfig.show = true;
}
defineExpose({show})
// debugger
const dialogConfig = reactive({
  show: false,
  title: "修改头像",
  buttons: [
   {
	type: "primary",
	text: "确定",
	click: (e) => {
	  submitForm();
	},
  },
 ],
});
const emit = defineEmits()
import VueCookies from 'vue-cookies';
// 定义一个异步函数submitForm，用于提交表单
const submitForm = async ()=>{
    // 检查formData中的avatar是否是一个File实例
    if(!(formData.value.avatar instanceof File)){
        // 如果不是，关闭对话框并退出函数
        dialogConfig.show = false;
        return
    }
	
    // 发起更新用户头像的请求
    let result = await proxy.Request({
        url:api.updateUserAvatar,
        params:{
            avatar:formData.value.avatar
        }
    })
    // 如果请求失败，直接返回
    if(!result){
        return
    }
	// debugger
    // 关闭对话框
    dialogConfig.show = false;
    // 显示成功消息
    // proxy.$message.success("修改成功")
    // 从cookie中获取用户信息	
	
    const cookeUserInfo = VueCookies.get("userInfo")
    // 删除旧的头像信息 QQ头像删掉
    delete cookeUserInfo.avatar;
    // 更新cookie中的用户信息, 设置过期时间为0表示会话结束时删除
    proxy.VueCookies.set("userInfo",cookeUserInfo,0)
    // 触发更新用户信息的事件
    emit("updateAvatar")
}
</script>

<style lang="scss" scoped>
</style>
