<template>
  <div>
	<div class="top-panel">
		<el-form class="user-search" :model="searchFormData" @submit.prevent="search">
			<el-form-item label="用户名称">
				<el-input v-model.trim="searchFormData.nickNameFuzzy" clearable placeholder="输入昵称" />
			</el-form-item>
			<el-form-item label="用户状态">
				<el-select v-model="searchFormData.status" clearable placeholder="全部状态">
					<el-option :value="1" label="启用" />
					<el-option :value="0" label="禁用" />
				</el-select>
			</el-form-item>
			<el-button type="primary" native-type="submit">查询</el-button>
		</el-form>
	</div>
	<div class="file-list">
		<Table
		  ref="dataTabelRef"
		  :columns="columns"
		  :dataSource="tableData"
		  :fetch="loadDataList"
		  :initFetch="true"
		  :options="tableOptions"
		>
		<template #avatar="{index,row}">
			<div class="avatar">
				<Avatar :userId="row.userId" :avatar="row.qqAvatar"></Avatar>
			</div>
		</template>
		<template #space="{index, row}">
			{{ proxy.Utils.size2Str(row.useSpace) }}/
			{{ proxy.Utils.size2Str(row.totalSpace) }}
		</template>
		<template #status="{index, row}">
			<span v-if="row.status == 1" style="color:#529b2e">启用</span>
			<span v-if="row.status == 0" style="color:#f56c62">禁用</span>
		</template>
		<template #op="{index, row}">
			<el-button type="primary" link @click="updateSpace(row)">调整空间</el-button>
			<el-divider direction="vertical"></el-divider>
			<el-button type="primary" link @click="updateUserStatus(row)">
				{{ row.status==0? "启用" : "禁用" }}
			</el-button>
		</template> 
		</Table>
	</div>
	<Dialog
	  :show="dialogConfig.show"
	  :title="dialogConfig.title"
	  :buttons="dialogConfig.buttons"
	  width="400px"
	  :showCancel="true"
	  @close="dialogConfig.show = false">
	  <el-form
		:model="formData"
		:rules="rules"
		ref="formDataRef"
		label-width="80px"
		@submit.prevent="submitForm"
	  >
	  <!--input输入-->
		<el-form-item label="昵称">
			{{ formData.nickName }}
		</el-form-item>	  
		<!--input输入-->
		<el-form-item label="调整量" prop="changeSpace">
		  <el-input clearable placeholder="正数增加，负数减少" v-model.trim="formData.changeSpace">
			<template #suffix>MB</template>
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
	loadUserList: "/admin/loadUserList",
	updateUserStatus:"/admin/updateUserStatus",
	updateUserSpace:"/admin/updateUserSpace"
}
const columns = [
{
  label:"头像",
  prop: "avatar",
  width: 80,
  scopedSlots: "avatar",
},
{
  label:"昵称",
  prop:"nickName",
  minWidth: 100,
},
{
  label:"邮箱",
  prop:"email",
  minWidth: 180,
},
{
  label:"空间使用",
  prop:"space",
  minWidth: 140,
  scopedSlots:"space"
},
{
  label:"加入时间",
  prop:"joinTime",
  minWidth: 155,
},
{
  label:"最后登录时间",
  prop:"lastLoginTime",
  minWidth: 155,
},
{
  label:"状态",
  prop:"status",
  scopedSlots:"status",
  width:80
},
{
  label:"操作",
  prop:"op",
  scopedSlots:"op",
  width:150
},
]
const searchFormData = ref({});
const tableData = ref({})
const tableOptions = {
  extHeight:20,
}
const search = () => {
    tableData.value.pageNo = 1;
    loadDataList();
};
let listRequest = 0
const loadDataList = async() =>{
const requestId = ++listRequest
let params = {
  pageNo: tableData.value.pageNo,
  pageSize: tableData.value.pageSize
};
Object.assign(params,searchFormData.value)

let result = await proxy.Request({
	url: api.loadUserList,
	params,
})
if (!result || requestId !== listRequest) {
	return;
}
tableData.value = result.data
}
const updateUserStatus = (row)=>{
	proxy.Confirm(`确定${row.status == 0 ? "启用" : "禁用"}用户「${row.nickName}」吗？`,
		async()=>{
			let result = await proxy.Request({
				url:api.updateUserStatus,
				params:{
					userId:row.userId,
					status:row.status == 0? 1 : 0
				}
			})
			if(!result){
				return 
			}
			proxy.Message.success("操作成功！")
			loadDataList()
		}
	)
}
const dialogConfig = reactive({
  show: false,
  title: "调整用户空间",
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
const formData = ref({});
const formDataRef = ref();
const rules = {
    changeSpace: [
        { required: true, message: "请输入调整量" },
        {
            validator: (_rule, value, callback) => {
                const delta = Number(value);
                if (!/^-?[1-9]\d*$/.test(value) || delta < -2147483648 || delta > 2147483647) {
                    return callback(new Error("请输入有效的非零整数"));
                }
                if (Number(formData.value.totalSpace) + delta * 1024 * 1024 < Number(formData.value.useSpace)) {
                    return callback(new Error("调整后的容量不能小于已用空间"));
                }
                callback();
            },
        },
    ],
};
const submitting = ref(false);
const updateSpace = (row) => {
    formData.value = { ...row, changeSpace: "" };
    dialogConfig.show = true;
    nextTick(() => formDataRef.value?.clearValidate());
};
const submitForm = async () => {
    if (submitting.value) return;
    submitting.value = true;
    try {
        const valid = await formDataRef.value.validate().catch(() => false);
        if (!valid) return;
        const { userId, changeSpace } = formData.value;
        const result = await proxy.Request({
            url: api.updateUserSpace,
            params: { userId, changeSpace },
        });
        if (!result) return;
        dialogConfig.show = false;
        proxy.Message.success("空间已调整");
        loadDataList();
    } finally {
        submitting.value = false;
    }
};
</script>

<style lang="scss" scoped>
.top-panel{
	margin-top: 10px;
}
.user-search {
    display: grid;
    grid-template-columns: minmax(160px, 280px) minmax(145px, 200px) auto;
    justify-content: start;
    align-items: start;
    gap: 10px;
    margin-bottom: 12px;
    .el-form-item { margin: 0; min-width: 0; }
}
@media (max-width: 700px) {
    .user-search {
        grid-template-columns: minmax(0, 1fr) auto;
        .el-form-item:first-child { grid-column: 1 / -1; }
    }
}
.avatar{
	width: 50px;
	height: 50px;
	border-radius: 25px;
	overflow: hidden;
	img{
		width: 100%;
		height: 100;
	}
}
</style>