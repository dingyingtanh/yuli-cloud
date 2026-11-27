<template>
  <div>
		<div class="top">
			<el-button type="success" 
			:disabled="selectIdList.length === 0"
			 @click="revertBatch">
				<span class="iconfont icon-revert"></span>
				还原
			</el-button>
			<el-button type="danger" 
			:disabled="selectIdList.length === 0"
			@click="delBatch">
				<span class="iconfont icon-del"></span>
				永久删除
			</el-button>
		</div>
		<div class="file-list">
			<Table
			  ref="dataTabelRef"
			  :columns="columns"
			  :dataSource="tableData"
			  :fetch="loadDataList"
			  :initFetch="true"
			  :options="tableOptions"
			  @rowSelected="rowSelected"
			>
			<template #fileName = "{index, row}">
			<div class="file-item">
				<Icon
					:file-type="row.folderType == 1 ? 0 : row.fileType"
					:file-name="row.fileName"
					:cover-url="row.fileId && row.folderType != 1 && (row.fileType == 3 || row.fileType == 1) && row.status !== 0
						? `/api/file/cover/${encodeURIComponent(row.fileId)}` : undefined"
					:width="40"
				/>
				<span class="file-name" :title="row.fileName">{{ 
				 	row.fileName
				 }}</span>
				 <el-dropdown trigger="click">
					<button type="button" class="row-menu-trigger" :aria-label="`操作：${row.fileName}`">操作</button>
					<template #dropdown>
						<el-dropdown-menu>
							<el-dropdown-item @click="revert(row)">还原</el-dropdown-item>
							<el-dropdown-item @click="delFile(row)">永久删除</el-dropdown-item>
						</el-dropdown-menu>
					</template>
				</el-dropdown>
			</div>
		</template> 
		<template #fileSize="{index,row}">
			<span v-if="row.fileSize != null && row.folderType != 1">
				{{ row.fileSize === 0 ? "0 B" : proxy.Utils.size2Str(row.fileSize) }}
			</span>
		</template>
			</Table>
		</div>
  </div>
</template>

<script setup>
import { ref, reactive, getCurrentInstance, nextTick } from "vue"
const { proxy } = getCurrentInstance();

const api ={
	loadDataList:"/recycle/loadRecycleList",
	delFile:'/recycle/delFile',
	recoverFile:'/recycle/recoverFile'
}
const columns = [
{
 	label:"文件名",
 	prop: "fileName",
		minWidth: 240,
 	scopedSlots: "fileName",
},
{
  	label:"删除时间",
  	prop:"recoveryTime",
  	width: 200,
},
{
	label:"大小",
	prop:"fileSize",
	scopedSlots: "fileSize",
	width: 200
}
]
const tableData = ref({})
const tableOptions = {
  extHeight:20,
  selectType:"checkbox"
}
const  loadDataList = async() =>{
let params = {
  pageNo: tableData.value.pageNo,
  pageSize: tableData.value.pageSize
};
let result = await proxy.Request({
  url: api.loadDataList,
  params,
})
if(!result){
  return;
}
tableData.value = result.data
}
const selectIdList = ref([]);
const rowSelected = (rows) => {
  selectIdList.value = []
  rows.forEach((item) => {
  selectIdList.value.push(item.fileId)
});
}
//恢复
const revert = async (row)=>{
	proxy.Confirm(`你确定要还原【${row.fileName}】文件吗？`, async () =>{
		let result = await proxy.Request({
			url: api.recoverFile,
			params:{
				fileIds:row.fileId
			}
		})
		if(!result){
			return
		}
		proxy.Message.success("已还原到全部文件根目录")
		loadDataList()
	})
}
const revertBatch = async  ()=>{
	proxy.Confirm(`你确定要还原这些文件吗？`, async () =>{
		let result = await proxy.Request({
			url: api.recoverFile,
			params:{
				fileIds:selectIdList.value.join(',')
			}
		}) 
		if(!result){
			return
		}
		proxy.Message.success("已还原到全部文件根目录")
		loadDataList()
	})
}
//删除文件
const emit = defineEmits(["reload"])
const delFile = async (row)=>{
	proxy.Confirm(`确定永久删除「${row.fileName}」吗？此操作无法撤销。`, async () =>{
		let result = await proxy.Request({
			url: api.delFile,
			params:{
				fileIds:row.fileId
			}
		})
		if(!result){
			return
		}
		proxy.Message.success("已永久删除")
		loadDataList()
		emit("reload")
	})
}
const delBatch = async  ()=>{
	proxy.Confirm(`确定永久删除所选的 ${selectIdList.value.length} 个项目吗？此操作无法撤销。`, async () =>{
		let result = await proxy.Request({
			url: api.delFile,
			params:{
				fileIds:selectIdList.value.join(',')
			}
		}) 
		if(!result){
			return
		}
		proxy.Message.success("已永久删除")
		loadDataList()
		emit("reload")
	})
}
</script>

<style lang="scss" scoped>
@import "@/assets/file.list.scss";
.file-list{
	margin-top: 10px;
}
</style>
