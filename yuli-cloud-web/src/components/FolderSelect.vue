<template>
	<Dialog :show="visible" title="选择目标文件夹" :buttons="buttons" width="600px" @close="close">
		<div class="navigation-panel">
			<Navigation :key="dialogSession" ref="navigationRef" :watchPath="false" @navChange="navChange" />
		</div>
		<div v-if="loading" class="tips" role="status">正在加载文件夹…</div>
		<div v-else-if="loadFailed" class="tips" role="status">
			文件夹加载失败 <el-button link type="primary" @click="loadAllFolder">重试</el-button>
		</div>
		<div v-else-if="folderList.length" class="folder-list">
			<button v-for="item in folderList" :key="item.fileId" class="folder-item" type="button"
				@click="navigationRef.openFolder(item)">
				<Icon :fileType="0" />
				<span class="file-name">{{ item.fileName }}</span>
			</button>
		</div>
		<p v-else class="tips">此目录下没有子文件夹</p>
	</Dialog>
</template>

<script setup>
import { getCurrentInstance, ref } from "vue"

const { proxy } = getCurrentInstance()
const emit = defineEmits(["folderSlect"])
const navigationRef = ref()
const visible = ref(false)
const loading = ref(false)
const loadFailed = ref(false)
const folderList = ref([])
const filePid = ref("0")
const currentFileIds = ref("")
const dialogSession = ref(0)
let requestId = 0
const buttons = [{
	type: "primary",
	text: "选择此文件夹",
	click: () => {
		if (!loading.value && !loadFailed.value) emit("folderSlect", filePid.value)
	}
}]

const loadAllFolder = async () => {
	const request = ++requestId
	loading.value = true
	loadFailed.value = false
	const result = await proxy.Request({
		url: "/file/loadAllFolder",
		params: { filePid: filePid.value, currentFileIds: currentFileIds.value },
		showLoading: false
	})
	if (request !== requestId) return
	loading.value = false
	loadFailed.value = !result
	folderList.value = result?.data || []
}
const showFolderDialog = (excludeIds = "") => {
	dialogSession.value++
	filePid.value = "0"
	currentFileIds.value = excludeIds
	visible.value = true
	loadAllFolder()
}
const close = () => {
	requestId++
	visible.value = false
}
const navChange = ({ curFolder }) => {
	filePid.value = curFolder.fileId
	loadAllFolder()
}
defineExpose({ showFolderDialog, close })
</script>

<style lang="scss" scoped>
.navigation-panel {
	padding: 0 10px;
	background: #f3f6fa;
	border-radius: 6px;
}
.folder-list { min-height: 160px; }
.folder-item {
	display: flex;
	align-items: center;
	width: 100%;
	gap: 10px;
	padding: 10px;
	border: 0;
	border-bottom: 1px solid #edf0f4;
	background: transparent;
	font: inherit;
	color: inherit;
	cursor: pointer;
	text-align: left;
	&:hover, &:focus-visible { background: #f3f7fb; }
	.file-name { overflow-wrap: anywhere; }
}
.tips { padding: 36px 0; text-align: center; color: #58677b; }
</style>
