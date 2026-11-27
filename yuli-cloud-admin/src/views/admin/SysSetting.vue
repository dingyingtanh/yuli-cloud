<template>
  <div>
	<div class="sys-setting-panel">
		<el-form
		  :model="formData"
		  :rules="rules"
		  ref="formDataRef"
		  label-position="top"
		  @submit.prevent="saveSettings"
		>
		<!--input输入-->
		  <el-form-item label="注册邮箱标题" prop="registerEmailTitle" >
			<el-input clearable placeholder="请输入注册验证邮件的标题" v-model.trim="formData.registerEmailTitle"></el-input>
		  </el-form-item>
		<!--input输入-->
		  <el-form-item label="注册邮件内容" prop="registerEmailContent" >
			<el-input type="textarea" :autosize="{ minRows: 3, maxRows: 8 }" placeholder="请输入注册验证邮件的内容" v-model.trim="formData.registerEmailContent"></el-input>
		  </el-form-item>
		<!--input输入-->
		  <el-form-item label="初始化空间大小" prop="userInitUseSpace" >
			<el-input clearable inputmode="numeric" placeholder="请输入容量" v-model.trim="formData.userInitUseSpace">
				<template #suffix>MB</template>
			</el-input>
		  </el-form-item>		  
		  <el-form-item>
				<el-button type="primary" native-type="submit" :loading="saving">保存设置</el-button>
		  </el-form-item>

		</el-form>
	</div>
  </div>
</template>

<script setup>
import { ref, reactive, getCurrentInstance, nextTick } from "vue"
const { proxy } = getCurrentInstance();

const api = {
	getSysSettings:"/admin/getSysSettings",
	saveSysSettings:"/admin/saveSysSettings",
}

const formData = ref({});
const formDataRef = ref();
const rules = {
	registerEmailTitle: [{ required: true, message: "请输入注册验证邮件的标题" }],
	registerEmailContent: [{ required: true, message: "请输入注册验证邮件的内容" }],
	userInitUseSpace: [{ required: true, message: "初始化空间大小" },{
		validator: proxy.Verify.number,
		message: "请输入数字"

	}
],
};
const getSysSettings = async ()=>{
	 let result = await proxy.Request({
	   url:api.getSysSettings
	})
	if(!result){
	  return;
	}
	formData.value = result.data
}
getSysSettings()
const saving = ref(false);
const saveSettings = async ()=>{
	formDataRef.value.validate(async (valid) => {
		if(!valid || saving.value){
			return
		}
		saving.value = true
		let params = {}
		Object.assign(params,formData.value);
		let result = await proxy.Request({
			url: api.saveSysSettings,
			params:params,
			showLoading: false
		});
		saving.value = false
		if(!result){
			return
		}
		proxy.Message.success("保存成功")
	}) 
}
</script>

<style lang="scss" scoped>
.sys-setting-panel{
	margin-top: 20px;
	width: min(100%, 600px);
}
</style>
