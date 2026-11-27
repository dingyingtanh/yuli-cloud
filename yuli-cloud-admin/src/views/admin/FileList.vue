<template>
  <div>
	<div class="top">
		<div class="top-op">
			<div class="search-panel">
			<!--input输入-->
				<el-input clearable placeholder="请输入文件名搜索" v-model="fileNameFuzzy" @keyup.enter="search" @clear="search">
						<template #suffix>
							<button type="button" class="tool-icon iconfont icon-search" aria-label="搜索文件" @click="search"></button>
						</template>
				</el-input>
			</div>
			<button type="button" class="tool-icon iconfont icon-refresh" aria-label="刷新文件列表" @click="loadDataList"></button>
			<el-button type="danger" :style="{'margin-left':'10px'}" :disabled="selectFileIdList.length == 0" @click="delFileBacth">
				<span class="iconfont icon-del"></span>
				批量删除
			</el-button>	
		</div>
		<!-- 导航栏 -->
		<Navigation @navChange="navChange" ref="navigationRef"></Navigation>
	</div>
	<div class="file-list">
		<Table 
		ref="dataTabelRef"
		:columns="columns"
		:dataSource="tableData"
		:fetch="loadDataList"
		:initFetch="false"
		:options="tableOptions"
		@rowSelected="rowSelected">
		<template #fileName="{index,row}">
			<div class="file-item">
				<Icon
					:file-type="row.folderType == 1 ? 0 : row.fileType"
					:file-name="row.fileName"
					:cover-url="row.userId && row.fileId && row.folderType != 1 && (row.fileType == 3 || row.fileType == 1) && row.status == 2
						? `/api/admin/cover/${encodeURIComponent(row.userId)}/${encodeURIComponent(row.fileId)}` : undefined"
					:width="32"
				/>
				<span class="file-name" v-if="!row.showEdit" :title="row.fileName">
					<button type="button" class="file-open" @click="preview(row)">{{ row.fileName }}</button>
					<samp v-if="row.status ==0" class="transfer-status">转码中</samp>
					<samp v-if="row.status ==1" class="transfer-status transfer-fail">
						转码失败
					</samp>
				</span>
				<el-dropdown trigger="click" v-if="row.fileId && row.status == 2">
					<button type="button" class="row-menu-trigger" :aria-label="`操作：${row.fileName}`">操作</button>
					<template #dropdown>
						<el-dropdown-menu>
							<el-dropdown-item v-if="row.folderType == 0" @click="download(row)">下载</el-dropdown-item>
							<el-dropdown-item @click="delFile(row)">删除</el-dropdown-item>
						</el-dropdown-menu>
					</template>
				</el-dropdown>
			</div>
		</template>
		<!-- 文件大小 -->
		<template #fileSize="{index,row}">
			<span v-if="row.fileSize != null && row.folderType != 1">
				{{ row.fileSize === 0 ? "0 B" : proxy.Utils.size2Str(row.fileSize) }}
			</span>
		</template>
		</Table>
	</div>
	<!-- 预览 -->
	<Preview ref="previewRef"></Preview>
  </div>
</template>

<script setup>
import { ref, reactive, getCurrentInstance, nextTick } from "vue"
const { proxy } = getCurrentInstance();

const api = {
	loadFileList:"/admin/loadFileList",
	delFile:"/admin/delFile",
	createDownloadUrl:"/admin/createDownloadUrl",
	download:"/api/admin/download"
}
const columns = [
	{
		label:"文件名",
		prop:"fileName",
		minWidth: 240,
		scopedSlots:"fileName"
	},
	{
		label:"发布人",
		prop:"nickName",
		width:140
	},
	{
		label:"修改时间",
		prop:"lastUpdateTime",
		width:200
	},
	{
		label:"文件大小",
		prop:"fileSize",
		scopedSlots:"fileSize",
		width:110
	}
]
//搜索
const search = () =>{
	tableData.value.pageNo = 1
	showLoading.value =true
	loadDataList()
}
const tableData = ref({})
const tableOptions = ref({
	extHeight:50,
	selectType:"checkbox",
})
//多选
const selectFileIdList = ref([]) 
/**
 * 当行被选中时更新选中的文件ID列表
 * 
 * 此函数的作用是根据选中的行来更新全局变量selectFileIdList，以保持文件ID列表的最新状态
 * 它首先清空selectFileIdList数组，然后遍历选中的行，将每一行的fileId添加到selectFileIdList中
 * 
 * @param {Array} rows - 被选中的行数组，每行包含文件信息，其中包括fileId属性
 */
const rowSelected = (rows) =>{
  // 清空选中的文件ID列表，为新的选择做准备
  selectFileIdList.value = []
  
  // 遍历选中的行，提取并保存fileId到列表中
  rows.forEach((element) => {
    selectFileIdList.value.push(element.userId+"_"+element.fileId) 
  })
}
const fileNameFuzzy = ref()
const showLoading = ref(true)
/**
 * 异步加载数据列表
 * 此函数根据当前表格数据和搜索条件，请求服务器获取数据列表
 * 并将获取到的数据更新到表格中
 */
let listRequest = 0
const loadDataList = async ()=>{
    const requestId = ++listRequest
    // 构造请求参数
    let params = {
        pageNo:tableData.value.pageNo,
        pageSize:tableData.value.pageSize,
        // 模块搜索
        fileNameFuzzy:fileNameFuzzy.value,
        filePid:currentFolder.value.fileId,
    }
    // 发起请求，获取数据列表
    let result = await proxy.Request({
        url:api.loadFileList,
		showLoading:showLoading.value,

        params:params
    })
    // 如果请求结果为空，则直接返回
    if (!result || requestId !== listRequest) return
    // 更新表格数据
    tableData.value	= result.data;	
	// console.log(tableData.value.list);
}

//预览
const navigationRef = ref()
 const previewRef = ref()

const preview = (data)=>{
	//目录
	if(data.folderType == 1){
		navigationRef.value.openFolder(data)
		return
	}
	//文件
	if(data.status!=2){
		proxy.Message.warning("当前文件暂时无法预览")
		return
	}
	previewRef.value.showPreview(data)
}
const currentFolder = ref({fileId:"0"})
const navChange = (data) => {
	const { curFolder } = data
	tableData.value.pageNo = 1
	currentFolder.value = curFolder
	showLoading.value = false
	loadDataList()
}
/**
 * 删除文件函数
 * 
 * 此函数用于提示用户是否确定要删除某个文件，并在用户确认后执行删除操作
 * 删除操作是异步的，并且在成功删除文件后，会重新加载文件列表
 * 
 * @param {Object} row - 包含文件信息的对象，必须包含 fileName（文件名）和 fileId（文件ID）
 */
 const delFile = (row)=>{
	// 弹出确认对话框，提示用户是否确定要删除文件
	proxy.Confirm(`你确定要删除${row.fileName}文件吗?`,
		async ()=>{ // 用户点击确认后的回调函数
			// 发起删除文件的异步请求
			let result = await proxy.Request({
				url:api.delFile,
				params:{
					fileIdAndUserIds:row.userId+"_"+row.fileId
				}
			})
			// 如果请求失败，直接返回
			if(!result){
				return
			}
			// 请求成功后，重新加载文件列表
			loadDataList()
		}
	 )
}
// 批量删除文件的函数
const delFileBacth = () => {
    // 如果没有选中的文件ID列表，则不执行删除操作
    if (selectFileIdList.value.length == 0) {
        return
    }
    // 弹出确认对话框，提示用户将要删除的文件可在10天内通过回收站还原
    proxy.Confirm(`你确定要删除这些文件吗？`,
        async () => {
            // 发起删除文件的请求
            let result = await proxy.Request({
                url: api.delFile,
                params: {
                    // 将选中的文件ID列表转换为逗号分隔的字符串
                    fileIdAndUserIds: selectFileIdList.value.join(",")
                }
            })
            // 如果请求失败，则不进行后续操作
            if (!result) {
                return
            }
            // 重新加载文件列表
            loadDataList();
        }
    )
}
//下载文件
const download = async (row) =>{
	let result = await proxy.Request({
		url:api.createDownloadUrl+"/"+row.userId+"/"+row.fileId
	})
	if(!result){
		return
	}
	window.location.href = api.download+"/"+result.data
}
</script>

<style lang="scss" scoped>
@import "@/assets/file.list.scss";
.search-panel {
	margin-left: 0px !important;
}
.file-list{
	margin-top: 10px;
}
.tool-icon { background: transparent; color: inherit; border: 0; cursor: pointer; padding: 4px; }
</style>
