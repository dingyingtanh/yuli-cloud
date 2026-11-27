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
		:rules="rules"
		ref="formDataRef"
		label-width="80px"
		@submit.prevent
	  >
	  <!--input输入-->
		<el-form-item label="新密码" prop="password" >
		  <el-input clearable placeholder="请输入密码" v-model.trim="formData.password">
			<template #prefix>
				<span class="iconfont icon-password"></span>
			</template>
		  </el-input>
		</el-form-item>
		<!--input输入-->
		  <el-form-item label="确认密码" prop="rePassword" >
			<el-input clearable placeholder="请再次输入密码" v-model.trim="formData.rePassword">
				<template #prefix>
					<span class="iconfont icon-rePassword"></span>
				</template>
			</el-input>
		  </el-form-item>
	  </el-form>
	</Dialog>
	
  </div>
</template>

<script setup>
import { ref, reactive, getCurrentInstance, nextTick } from "vue"
const { proxy } = getCurrentInstance();

const api = {
	updatePassword: "updatePassword "
}
const checkRePassword = (rule,value,callback)=>{
	if(value != formData.value.rePassword){
		callback(new Error(rule.message));
	}else{
		callback()
	}
}

const formData = ref({});
const formDataRef = ref();

const rules = {
	password:[
		{ required: true, message: "请输入密码"},
		{
			validator:proxy.Verify.password,
			message:"密码只能是数字，字母，特殊字符，长度在8-18之间"
		},
	],
	rePassword:[
		{ required: true,message:"请再次输入密码"},
		{
			validator:checkRePassword,
			message:"两次密码不一致"
		}
	]
}
const dialogConfig = reactive({
  show: false,
  title: "修改密码",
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
const show = ()=>{
	dialogConfig.show = true;
	nextTick(()=>{
		formDataRef.value.resetFields();
		formData.value = {};
	})
}
/**
 * 提交表单函数
 * 此函数用于在用户点击提交按钮后，验证表单数据并提交修改密码请求
 */
//  debugger
const submitForm = async () => {
    // 使用表单验证器检查表单数据是否有效
    formDataRef.value.validate(async (valid)=>{
        // 如果表单数据无效，则终止函数执行
        if(!valid){
            return;
        }
        // 发送修改密码请求
		
        let result = await proxy.Request({
            url:api.updatePassword,
            params:{
                password:formData.value.password
            }
        })
        // 如果请求失败，则终止函数执行
        if(!result){
            return
        }
        // 关闭对话框并显示成功消息
        dialogConfig.show = false;
        proxy.Message.success("修改密码成功");
    })
}
defineExpose({show})

</script>

<style lang="scss" scoped>
</style>
