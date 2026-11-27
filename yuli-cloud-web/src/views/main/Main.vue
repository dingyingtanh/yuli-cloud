<template>
  <div>
	<div class="top">
		<div class="top-op">
			<!--:show-file-list 是否显示已上传文件列表 -->
			<!-- with-credentials	支持发送 cookie 凭证信息 -->
			 <!-- multiple	是否支持多选文件 -->
			  <!-- http-request	覆盖默认的 Xhr 行为，允许自行实现上传文件的请求 -->
			   <!-- accept	接受上传的文件类型（thumbnail-mode 模式下此参数无效） -->
			<div class="btn">
				<el-upload
				:show-file-list="false"
				:with-credentials="true"
				:multiple="true"
				:http-request="addFile"
				:accept="fileAccept"
				>
					<el-button type="primary">
						<span class="iconfont icon-upload"></span>
						上传文件
					</el-button>
				</el-upload>
			</div>
			<el-button v-if="category === 'all' && !activeSearch" @click="newFolder" :disabled="listLoading || loadFailed">
				<span class="iconfont icon-folder-add"></span>
				新建文件夹
			</el-button>
			<el-button class="batch-action" type="danger" plain :disabled="selectFileIdList.length == 0" @click="delFileBacth">
				<span class="iconfont icon-del" ></span>
				批量删除
			</el-button>			
			<el-button class="batch-action" :disabled="selectFileIdList.length == 0" @click="moveFolderBacth">
				<span class="iconfont icon-move"></span>
				批量移动
			</el-button>
			<div class="search-controls">
				<el-input clearable aria-label="搜索文件名" placeholder="请输入文件名搜索" v-model="fileNameFuzzy"
					@keyup.enter="search" @clear="clearSearch">
					<template #suffix>
						<button type="button" class="icon-button iconfont icon-search" aria-label="搜索文件" @click="search"></button>
					</template>
				</el-input>
				<button type="button" class="icon-button iconfont icon-refresh" aria-label="刷新文件列表" @click="loadDataList"></button>
			</div>
		</div>
		<!-- 导航栏 -->
		<Navigation @navChange="navChange" ref="navigationRef"></Navigation>
	</div>
	<div class="file-list" v-if="!loadFailed && tableData.list.length > 0" :aria-busy="listLoading">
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
					:cover-url="row.fileId && row.folderType != 1 && (row.fileType == 3 || row.fileType == 1) && row.status == 2
						? `/api/file/cover/${encodeURIComponent(row.fileId)}` : undefined"
					:width="32"
				/>
				<span class="file-name" v-if="!row.showEdit" :title="row.fileName">
					<button type="button" class="file-name-button" @click="preview(row)">{{ row.fileName }}</button>
					<samp v-if="row.status ==0" class="transfer-status">转码中</samp>
					<samp v-if="row.status ==1" class="transfer-status transfer-fail">
						转码失败
					</samp>
				</span>
				<div class="edit-panel" v-if="row.showEdit">
					  <el-input 
					  v-model.trim="row.fileNameReal"
					  ref="editNameRef"
					  :maxLength="190"
					  aria-label="名称"
					  :disabled="row.saving"
					  @keyup.esc="cancelNameEdit(index)"
					  @keyup.enter="saveNameEdit(index)">
					  <template #suffix>
						{{ row.fileSuffix }}
					  </template>
					  </el-input>
					  <button type="button" aria-label="保存名称" class="edit-control iconfont icon-right1"
						:disabled="row.saving" @click="saveNameEdit(index)"></button>
					  <button type="button" aria-label="取消编辑" class="edit-control iconfont icon-error"
						:disabled="row.saving" @click="cancelNameEdit(index)"></button>
				</div>
				<el-dropdown v-if="!row.showEdit && row.fileId && row.status == 2" trigger="click">
					<button type="button" class="row-menu-trigger" :aria-label="row.fileName + '的操作'">操作</button>
					<template #dropdown>
						<el-dropdown-menu>
							<el-dropdown-item @click="share(row)">分享</el-dropdown-item>
							<el-dropdown-item v-if="row.folderType == 0" @click="download(row)">下载</el-dropdown-item>
							<el-dropdown-item @click="editFileName(index)">重命名</el-dropdown-item>
							<el-dropdown-item @click="moveFile(row)">移动</el-dropdown-item>
							<el-dropdown-item divided @click="delFile(row)">删除</el-dropdown-item>
						</el-dropdown-menu>
					</template>
				</el-dropdown>
			</div>
		</template>
		<!-- 文件大小 -->
		<template #fileSize="{index,row}">
			<span v-if="row.folderType == 0 && row.fileSize != null">
				{{ row.fileSize === 0 ? '0 B' : proxy.Utils.size2Str(row.fileSize) }}
			</span>
		</template>
		</Table>
	</div>
	<div v-else class="no-data" :class="{ 'drive-empty-state': !listLoading && !loadFailed }">
		<div class="no-data-inner">
			<Icon iconName="no_data" :width="96" fit="contain"></Icon>
			<div class="tips" role="status">{{ emptyMessage }}</div>
			<div class="op-list" v-if="loadFailed">
				<el-button @click="loadDataList">重新加载</el-button>
			</div>
			<div class="op-list" v-else-if="!listLoading && activeSearch">
				<el-button @click="clearSearch">清除搜索</el-button>
			</div>
			<div class="op-list" v-else-if="!listLoading">
				<el-upload
				:show-file-list="false"
				:with-credentials="true"
				:multiple="true"
				:http-request="addFile"
				:accept="fileAccept"
				>
				<div class="op-item">
					<Icon iconName="file" :width="60"></Icon>
					<div>上传文件</div>
				</div>
				</el-upload>
				<button type="button" class="op-item empty-folder-action" v-if="category=='all'" @click="newFolder">
					<Icon iconName="folder" :width="60"></Icon>
					<span>新建文件夹</span>
				</button>
			</div>
		</div>
	</div>
	<FolderSelect ref="folderSelectRef" @folderSlect ="moveFolderDone"></FolderSelect>
	<!-- 预览 -->
	<Preview ref="previewRef"></Preview>
	<!-- 分享 -->
	<ShareFile ref="shareRef"></ShareFile>
  </div>
</template>

<script setup>
import CategoryInfo from "@/js/CategoryInfo"
import { ref, getCurrentInstance, nextTick, computed, onBeforeUnmount } from "vue"
import ShareFile from "./ShareFile.vue";
const { proxy } = getCurrentInstance();

const emit = defineEmits(["addFile"]);
//上传文件
const addFile = (fileData)=>{
	emit("addFile",{file:fileData.file,filePid:currentFolder.value.fileId})
}
//添加文件回调
const reload = ()=>{
	loadDataList()
}
defineExpose({reload})

//当前目录
const currentFolder = ref({fileId:"0"})
const api = {
	loadDataList:"/file/loadDataList",
	rename:"/file/rename",
	newFolder:"/file/newFolder",
	getFolderInfo:"/file/getFolderInfo",
	delFile:"/file/delFile",
	changeFileFolder:"/file/changeFileFolder",
	createDownloadUrl:"/file/ts/createDownloadUrl",
	download:"/api/file/download"
}
// 导航栏切换
const fileAccept = computed (()=>{
	const categoryItem= CategoryInfo[category.value]
	return categoryItem?categoryItem.accept:"*"
})
const columns = [
	{
		label:"文件名",
		prop:"fileName",
		scopedSlots:"fileName",
		minWidth:240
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
		width:200
	}
]
const tableData = ref({ list: [], pageNo: 1 })
const tableOptions = { extHeight: 50, selectType: "checkbox" }
const fileNameFuzzy = ref("")
const activeSearch = ref("")
const category = ref("")
const listLoading = ref(true)
const loadFailed = ref(false)
let listRequest = 0
let transferTimer
const transferPollDelay = 2000

const scheduleTransferRefresh = (request, params, delay = transferPollDelay) => {
	const pendingRows = tableData.value.list.filter(row => row.status === 0)
	if (!pendingRows.length) return

	transferTimer = setTimeout(async () => {
		const result = await proxy.Request({ url: api.loadDataList, params, showLoading: false, showError: false })
		if (request !== listRequest) return
		if (!result) {
			scheduleTransferRefresh(request, params, Math.min(delay * 2, 30000))
			return
		}

		// 只更新转码行，保留表格里的勾选和正在输入的名称。
		const latestRows = new Map(result.data.list.map(row => [row.fileId, row]))
		for (const row of pendingRows) {
			const latest = latestRows.get(row.fileId)
			if (latest) Object.assign(row, latest)
		}
		// 文件已移走或翻出当前页时，待编辑结束再同步分页数据。
		if (!editing.value && pendingRows.some(row => !latestRows.has(row.fileId))) {
			loadDataList()
			return
		}
		scheduleTransferRefresh(request, params)
	}, delay)
}

onBeforeUnmount(() => {
	clearTimeout(transferTimer)
	listRequest++
})

const emptyMessage = computed(() => {
	if (loadFailed.value) return "文件列表加载失败"
	if (listLoading.value) return "正在加载文件…"
	if (activeSearch.value) return "没有找到与“" + activeSearch.value + "”匹配的文件"
	return category.value === "all" ? "当前目录为空" : "此分类暂无文件"
})

const search = () => {
	activeSearch.value = fileNameFuzzy.value.trim()
	tableData.value.pageNo = 1
	loadDataList()
}

const clearSearch = () => {
	fileNameFuzzy.value = ""
	search()
}

const loadDataList = async () => {
	const request = ++listRequest
	clearTimeout(transferTimer)
	listLoading.value = true
	loadFailed.value = false
	const params = {
		pageNo: tableData.value.pageNo,
		pageSize: tableData.value.pageSize,
		fileNameFuzzy: activeSearch.value,
		category: category.value
	}
	if (params.category === "all") params.filePid = currentFolder.value.fileId
	const result = await proxy.Request({ url: api.loadDataList, params, showLoading: false })
	if (request !== listRequest) return
	listLoading.value = false
	editing.value = false
	selectFileIdList.value = []
	loadFailed.value = !result
	if (result) {
		tableData.value = result.data
		scheduleTransferRefresh(request, params)
	} else {
		tableData.value.list = []
	}
}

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
    if (element.fileId) selectFileIdList.value.push(element.fileId)
  })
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
	proxy.Confirm(`你确定要删除${row.fileName}文件吗?删除的文件可在10天内通过回收站还原`,
		async ()=>{ // 用户点击确认后的回调函数
			// 发起删除文件的异步请求
			let result = await proxy.Request({
				url:api.delFile,
				params:{
					fileIds:row.fileId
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
    proxy.Confirm(`你确定要删除这些文件吗？删除的文件可在10天内通过回收站还原`,
        async () => {
            // 发起删除文件的请求
            let result = await proxy.Request({
                url: api.delFile,
                params: {
                    // 将选中的文件ID列表转换为逗号分隔的字符串
                    fileIds: selectFileIdList.value.join(",")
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
// 编辑行
const editing = ref(false)
const editNameRef = ref()
// 新建文件夹
const newFolder = ()=>{
    // 如果正在编辑中，则不执行任何操作
    if(editing.value){
        return
    }
    // 遍历表格数据列表，隐藏所有元素的编辑状态
    tableData.value.list.forEach((element) => {
        element.showEdit =false
    })

    // 设置编辑状态为true，表示开始编辑
    editing.value = true;
    // 在表格数据列表的开头添加一个新的文件夹对象，并设置其属性
	// tableData.value.list.unshift 是在 JavaScript 中操作数组的一个方法调用。
	// 这里的 unshift 方法用于在数组的开头添加一个或多个元素，并返回新的数组长度。这个方法会改变原始数组。
    tableData.value.list.unshift({
        showEdit:true, // 新文件夹处于编辑状态
        fileType: 0,
		folderType: 1,
		fileNameReal: "",
        fileId:"" , // 文件ID为空
        filePid:currentFolder.value.fileId // 父文件ID设置为0
    })
    // 在下一个Tick中执行，以确保DOM更新后，获取焦点到编辑名称的输入框
    nextTick(()=>{
        editNameRef.value?.focus()
    })
}
/**
 * 取消文件名称编辑
 * 此函数用于取消文件名的编辑过程如果文件具有fileId，则隐藏编辑界面；
 * 若文件没有fileId，则从列表中移除该文件，并停止编辑状态
 * @param {number} index - 文件在列表中的索引位置
 */
const cancelNameEdit =(index)=>{
 // 获取表格数据列表中的文件数据
 const fileData = tableData.value.list[index]
 // 检查文件是否具有fileId
 if(fileData.fileId){
	// 如果有fileId，设置showEdit为false，隐藏编辑界面
	fileData.showEdit = false;
 }else{
	// 如果没有fileId，从列表中移除该文件，并停止编辑状态
	tableData.value.list.splice(index,1);
 }
 editing.value = false;
}
/**
 * 保存文件名编辑
 * 此函数用于验证并保存对文件名的更改
 * @param {number} index - 表格中文件的索引位置
 */
const saveNameEdit = async (index) => {
  // 解构获取文件的ID、父级ID和实际文件名
  const row = tableData.value.list[index]
  if (row.saving) return
  const { fileId, filePid, fileNameReal } = row

  // 检查文件名是否为空或包含斜杠，如果不符合规则，显示警告并返回
  if (!fileNameReal || /[\\/]/.test(fileNameReal)) {
    proxy.Message.warning("文件名不能为空且不能含有斜杠");
    return
  }

  // 设置默认的API端点为重命名文件的端点
  let url = api.rename

  // 如果文件ID存在，则使用新建文件夹的API端点
  if (fileId == "") {
    url = api.newFolder
  }

  // 发起请求，根据文件ID和父级ID以及新的文件名来重命名文件或创建文件夹
  row.saving = true
  let result = await proxy.Request({
    url: url,
    params: {
      fileId: fileId,
      filePid: filePid,
      fileName: fileNameReal
    }
  })

  row.saving = false
  if (!tableData.value.list.includes(row)) return
  if (!result) {
    return
  }

  // 更新表格数据中对应索引的文件信息，并关闭编辑状态
  tableData.value.list[index] = result.data
  editing.value = false
  await loadDataList()
}
const editFileName = (index)=>{
	// debugger
	if (tableData.value.list.some(row => row.saving)) return
	if(tableData.value.list[0].fileId==""){
		
		tableData.value.list.splice(0,1)
		index -=1
	}
	tableData.value.list.forEach((element)=>{
		element.showEdit =false
	})
	let currentData = tableData.value.list[index];
	currentData.showEdit = true;
	//编辑文件
	// substring(start, end):
	// start：必需参数，指定开始提取的位置（包含）。
	// end：可选参数，指定结束提取的位置（不包含）。如果省略，则提取从 start 到字符串末尾的所有字符。
	// substring(start):
	// 只提供一个参数时，substring 会从 start 位置开始提取到字符串的末尾
	if(currentData.folderType == 0){
		const suffixStart = currentData.fileName.lastIndexOf(".")
		currentData.fileNameReal = suffixStart < 0 ? currentData.fileName : currentData.fileName.slice(0, suffixStart)
		currentData.fileSuffix = suffixStart < 0 ? "" : currentData.fileName.slice(suffixStart)
	}else{
		currentData.fileNameReal = currentData.fileName
		currentData.fileSuffix = ""

	}

	editing.value = true
	nextTick(()=>{
		editNameRef.value?.focus()
	})
}
const folderSelectRef = ref()
const currentMoveFile = ref({})
const moveFile = (data)=>{
	currentMoveFile.value =data
	folderSelectRef.value.showFolderDialog(data.fileId)
}
const moveFolderBacth = () =>{
	currentMoveFile.value = {}
	folderSelectRef.value.showFolderDialog(selectFileIdList.value.join(","))
}
const moveFolderDone = async (folderId)=>{
	if ((currentMoveFile.value.fileId && currentMoveFile.value.filePid == folderId) ||
		(!currentMoveFile.value.fileId && category.value === "all" && currentFolder.value.fileId == folderId)) {
		proxy.Message.warning("不能将文件移动到当前文件夹")
		return
	}
	let fileIdArray = []
	if(currentMoveFile.value.fileId){
		fileIdArray.push(currentMoveFile.value.fileId)
	}else{
		fileIdArray = fileIdArray.concat(selectFileIdList.value)
	}
	let result = await proxy.Request({
		url:api.changeFileFolder,
		params:{
			fileIds:fileIdArray.join(","),
			filePid:folderId
		}
	})
	if(!result){
		return
	}
	folderSelectRef.value.close()
	loadDataList()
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
		proxy.Message.warning(data.status == 1 ? "文件转码失败，无法预览" : "文件正在转码，请稍后预览")
		return
	}
	previewRef.value.showPreview(data,0)
}

const navChange = (data) => {
	const { categoryId, curFolder } = data
	currentFolder.value = curFolder
	category.value = categoryId
	activeSearch.value = ""
	fileNameFuzzy.value = ""
	tableData.value = { list: [], pageNo: 1, pageSize: tableData.value.pageSize }
	selectFileIdList.value = []
	editing.value = false
	loadDataList()
}
//下载文件
const download = async (row) =>{
	let result = await proxy.Request({
		url:api.createDownloadUrl+"/"+row.fileId
	})
	if(!result){
		return
	}
	window.location.href = api.download+"/"+result.data
}
//分享弹框
const shareRef = ref()
const share = (row)=>{
	shareRef.value.show(row)

}

</script>

<style lang="scss" scoped>
@import "../../assets/file.list.scss";

.drive-empty-state {
	justify-items: start;
	min-height: min(62vh, 500px);
	padding-inline: clamp(16px, 5vw, 76px);
	border: 0;
	background: transparent;
	.no-data-inner {
		width: min(100%, 290px);
		padding: 22px 18px 24px;
		border: 1px solid rgb(255 255 255 / 90%);
		border-radius: 18px;
		background: linear-gradient(150deg, rgb(255 255 255 / 96%), rgb(234 241 255 / 90%));
		box-shadow: 0 12px 40px rgb(18 37 79 / 13%);
		overflow-wrap: anywhere;
	}
	.tips { color: #344469; }
}
@media (max-width: 720px) {
	.drive-empty-state {
		justify-items: center;
		min-height: min(54dvh, 390px);
	}
}

.search-controls {
	display: flex;
	align-items: center;
	gap: 6px;
	flex: 1 1 220px;
	max-width: 380px;
	margin-left: auto;
	.icon-refresh { min-width: 34px; min-height: 34px; border-radius: 6px; }
}
@media (max-width: 720px) {
	.top .top-op { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); }
	.btn :deep(.el-upload), .btn .el-button { width: 100%; }
	.search-controls { grid-column: 1 / -1; width: 100%; max-width: none; margin: 0; }
	.batch-action:disabled { display: none; }
}
.icon-button, .edit-control, .empty-folder-action {
	border: 0;
	font: inherit;
	cursor: pointer;
}
.icon-button {
	padding: 5px;
	background: transparent;
	color: #476079;
	font-family: iconfont;
}
.edit-control { font-family: iconfont; }
.empty-folder-action { display: grid; justify-items: center; align-content: center; }
</style>
