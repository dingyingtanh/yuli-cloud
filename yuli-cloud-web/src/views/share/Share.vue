<template>
  <div>
	<div class="top">
		<el-button type="primary"
		:disabled="selectIdList.length === 0"
		@click="canselShareBatch">取消分享
			<span class="iconfont icon-cancel"></span>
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
							<el-dropdown-item @click="copy(row)">复制链接</el-dropdown-item>
							<el-dropdown-item @click="cancelShare(row)">取消分享</el-dropdown-item>
						</el-dropdown-menu>
					</template>
				</el-dropdown>
			</div>
		</template>
			<template #expireTime="{index,row}">	
					{{ row.validType == 3 ? "永久": row.expireTime }}
			</template>
		</Table>
	</div>
  </div>
</template>

<script setup>
import { ref, reactive, getCurrentInstance, nextTick } from "vue"
const { proxy } = getCurrentInstance();
import useClipboard from "vue-clipboard3"
const { toClipboard } = useClipboard()

const api = {
	loadDataList:"/share/loadShareList",
	cancelShare:"share/cancelShare"
}
const columns = [
	{
		label:"文件名",
		prop: 'fileName',
		minWidth: 240,
		scopedSlots: "fileName"
	},
	{
		label:"分享时间",
		prop:'shareTime',
		width: 200,
	},
	{
		label:"失效时间",
		prop:'expireTime',
		scopedSlots: "expireTime",
		width: 200,
	},
	{
		label:"浏览次数",
		prop:"showCount",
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
		return
	}
	tableData.value = result.data
}
// 多选 批量选择
const selectIdList = ref([]);
const rowSelected = (rows) => {  
	selectIdList.value = []
	rows.forEach((item) => {
		selectIdList.value.push(item.shareId)
	});
}

//复制链接
const shareUrl =  ref(document.location.origin + '/share/')
const copy = async (data)=>{
	await toClipboard(`链接:${shareUrl.value}${data.shareId}, 提取码:${data.code}`)
	proxy.Message.success("复制成功")
}
//取消分享批量
const cancelShareIdList = ref([])
const canselShareBatch = () =>{
	if(selectIdList.value.length === 0){
		return
	}
	cancelShareIdList.value = selectIdList.value
	cancelShareDone()
}
const cancelShare =  (row)=>{
	cancelShareIdList.value = [row.shareId]
	cancelShareDone()
}
const cancelShareDone = () =>{
	proxy.Confirm(
		`你确定要取消分享?`, async () =>{
			let result = await proxy.Request({
				url: api.cancelShare,
				params:{
					shareIds:cancelShareIdList.value.join(',')
				}
			})
			if(!result){
				return
			}
			proxy.Message.success("取消分享成功")
			loadDataList()
		}
	)
}
</script>

<style lang="scss" scoped>
@import "@/assets/file.list.scss";
.file-list { margin-top: 10px; }
</style>
