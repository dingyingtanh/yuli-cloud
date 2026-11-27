<template>
  <main class="share">
		<div class="header brand-bar">
			<div class="header-content">
				<router-link class="brand-home-link" to="/" aria-label="郁离云盘首页">
					<img src="@/assets/brand/yuli-cloud-icon.png" alt="" />
					<span>郁离云盘</span>
				</router-link>
			</div>
		</div>
  <div class="share-body">
	<div v-if="loadingInfo" class="loading" v-loading="true" aria-label="加载分享信息"></div>
	<div v-else-if="!shareInfo" class="share-error" role="status">
		<p>{{ infoError }}</p>
		<el-button @click="getShareInfo">重试</el-button>
	</div>
	<template v-else>
		<div class="share-panel">

		<div class="share-user-info">
			<div class="avatar">
					<Avatar
					:userId="shareInfo.userId"
					:avatar="shareInfo.avatar"
					:width="50">
					</Avatar>
			</div>
			<div class="share-info">
				<div class="user-info">
					<span class="nick-name">{{ shareInfo.nickName }}</span>		
					<span class="nick-time">分享于 {{ shareInfo.shareTime }}</span>
				</div>
				<div class="file-name">
					分享文件：{{ shareInfo.fileName }}</div>
			</div>
		</div>
		<div class="share-op-btn">
		
			<el-button type="primary" @click="cancelShare" v-if="shareInfo.currenUser">
				<span class="iconfont icon-cancel"></span>
				取消分享</el-button>
			<el-button type="primary" @click="chooseDestination(selectIdList)" v-else :disabled="selectIdList.length === 0">
				<span class="iconfont icon-download"></span>
				保存到我的网盘</el-button>
		</div>
	</div>
	<Navigation
	ref="navigationRef"
	@navChange = "navChage"
	:shareId="shareId">
	</Navigation>
	<div class="file-list">
	<Table
	  ref="dataTabelRef"
	  :columns="columns"
	  :dataSource="tableData"
	  :fetch="loadDataList"
	  :initFetch="false"
	  :options="tableOptions"
	  @rowSelected="rowSelected"
	>
	<template #fileName="{index,row}">
			<div class="file-item">
				<Icon
					:file-type="row.folderType == 1 ? 0 : row.fileType"
					:file-name="row.fileName"
					:cover-url="row.fileId && shareId && row.folderType != 1 && (row.fileType == 3 || row.fileType == 1) && row.status == 2
						? `/api/showShare/cover/${encodeURIComponent(shareId)}/${encodeURIComponent(row.fileId)}` : undefined"
					:width="32"
				/>
				<span class="file-name" :title="row.fileName">
					<button type="button" class="file-open" @click="preview(row)">{{ row.fileName }}</button>
				</span>
				<el-dropdown trigger="click" v-if="row.folderType == 0 || !shareInfo.currenUser">
					<button type="button" class="row-menu-trigger" :aria-label="`操作：${row.fileName}`">操作</button>
					<template #dropdown>
						<el-dropdown-menu>
							<el-dropdown-item v-if="row.folderType == 0" @click="download(row)">下载</el-dropdown-item>
							<el-dropdown-item v-if="!shareInfo.currenUser" @click="chooseDestination([row.fileId])">保存到我的网盘</el-dropdown-item>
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
	</template>
	<FolderSelect ref="folderSelectRef" @folderSlect="save2MyPanDone"></FolderSelect>
	<Preview ref="previewRef"></Preview>
  </div>
  </main>
</template>

<script setup>
import VueCookies from "vue-cookies";
import { ref, computed, watch, getCurrentInstance } from "vue";
import { useRoute, useRouter } from "vue-router";
const { proxy } = getCurrentInstance();
const route = useRoute();
const router = useRouter();
	const api = {
		getShareloginInfo:"/showShare/getShareLoginInfo",
		loadFilelist:"/showShare/loadFileList",
		createDownloadUrl:"/showShare/createDownloadUrl",
		download:"/api/showShare/download",
		cancelShare:"/share/cancelShare",
		saveShare:"/showShare/saveShare"
	}
const shareId = computed(() => route.params.shareId);
const shareInfo = ref(null);
const loadingInfo = ref(true);
const infoError = ref("");
const getShareInfo = async () => {
    const id = shareId.value;
    if (!id) return;
    loadingInfo.value = true;
    shareInfo.value = null;
    infoError.value = "暂时无法加载分享信息，请稍后重试。";
    const result = await proxy.Request({
        url: api.getShareloginInfo,
        showLoading: false,
        params: { shareId: id },
        errorCallback: (message) => {
            if (shareId.value === id && message) infoError.value = message;
        },
    });
    if (shareId.value !== id) return;
    if (result && !result.data) {
        router.replace({ path: `/shareCheck/${id}`, query: route.query });
        return;
    }
    loadingInfo.value = false;
    shareInfo.value = result?.data ?? null;
};
watch(shareId, getShareInfo, { immediate: true });

	const columns = [
	{
		label:"文件名",
		prop:"fileName",
		minWidth: 240,
		scopedSlots:"fileName"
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
	const tableData = ref({})
	const tableOptions = {
	  extHeight:80,
	  selectType:"checkbox"
	}

	let listRequest = 0
	const loadDataList = async() =>{
	const requestId = ++listRequest
	let params = {
	  pageNo: tableData.value.pageNo,
	  pageSize: tableData.value.pageSize,
	  shareId:shareId.value,
	  filePid:currentFolder.value.fileId
	};
	let result = await proxy.Request({
	  url: api.loadFilelist,
	  params,
	})
	if (!result || requestId !== listRequest || params.shareId !== shareId.value) return
	tableData.value = result.data
	}
	const selectIdList = ref([]);
	const rowSelected = (rows) => {
	  selectIdList.value = []
	  rows.forEach((item) => {
		selectIdList.value.push(item.fileId)
	  })
	}
const currentFolder = ref({fileId:"0"});

	const navChage = (data) =>{
		const {curFolder} = data;
		tableData.value = { list: [], pageNo: 1, pageSize: tableData.value.pageSize }
		selectIdList.value = []
		currentFolder.value =curFolder
		loadDataList()
	}
	const previewRef = ref()
	const navigationRef = ref()
	const preview = (data)=>{
		if(data.folderType == 1){
			navigationRef.value.openFolder(data)
			return
		}
		data.shareId = shareId.value
		previewRef.value.showPreview(data,2)
	}
	//下载文件
const download = async (row) =>{
	let result = await proxy.Request({
		url:api.createDownloadUrl+"/"+shareId.value+"/"+row.fileId
	})
	if(!result){
		return
	}
	window.location.href = api.download+"/"+result.data
}
//保存到我网盘
const folderSelectRef = ref()
const selectedForSave = ref([]);
const chooseDestination = (ids) => {
    if (!ids.length) return;
    if (!VueCookies.get("userInfo")) {
        router.push({ name: "Login", query: { redirectUrl: route.fullPath } });
        return;
    }
    selectedForSave.value = [...ids];
    folderSelectRef.value.showFolderDialog();
};
const  save2MyPanDone = async (folderId)=>{
	let result = await proxy.Request({
	   url:api.saveShare,
	   params:{
		shareId:shareId.value,
		shareFileIds:selectedForSave.value.join(","),
		myFolderId:folderId

	   }
	})
	if(!result){
	  return;
	}
	loadDataList()
	proxy.Message.success("保存成功")
	folderSelectRef.value.close()
}
const cancelShare = ()=>{
	proxy.Confirm("确认取消分享吗？",async ()=>{
		let result = await proxy.Request({
		   url:api.cancelShare,
		   params:{
			shareIds:shareId.value
		   }
		})
		if(!result){
		  return;
		}
		proxy.Message.success("取消成功")
		router.replace("/myshare");
	})
}
</script>

<style lang="scss" scoped>
@import "@/assets/file.list.scss";

.header {
  height: 56px;
  .header-content {
    height: 100%;
    width: min(1160px, 92%);
    margin: 0 auto;
    display: flex;
    align-items: center;
  }
}
.share { height: 100%; }
.share-error { padding: 48px 16px; text-align: center; color: #526078; }
.share-body {
  width: min(1160px, 92%);
  height: calc(100% - 56px);
  margin: auto;
  overflow: auto;
  .loading { height: 50vh; }
}
.share-panel {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 16px;
  padding: 24px 0 18px;
  border-bottom: 1px solid #dce3ef;
}
.share-user-info {
  display: flex;
  align-items: center;
  flex: 1 1 240px;
  min-width: 0;
  gap: 12px;
  .share-info { min-width: 0; overflow-wrap: anywhere; }
  .user-info { display: flex; align-items: baseline; gap: 8px 16px; flex-wrap: wrap; }
  .nick-name { color: #17213c; font-size: 20px; font-weight: 600; }
  .nick-time { color: #58677b; font-size: 12px; }
  .file-name { margin-top: 4px; }
}
.file-list {
  margin-top: 10px;
}
@media (max-width: 700px) {
  .share-panel { padding-top: 14px; gap: 10px; }
}
</style>
