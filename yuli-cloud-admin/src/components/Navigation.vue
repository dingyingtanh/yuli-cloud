<template>
	<nav class="top-navigation" aria-label="文件夹路径">
		<template v-if="folderList.length">
			<button type="button" class="link back" @click="setCurrentFolder(folderList.length - 2)">返回上一级</button>
			<el-divider direction="vertical" />
			<button type="button" class="link" @click="setCurrentFolder(-1)">全部文件</button>
		</template>
		<span v-else class="all-file" aria-current="page">全部文件</span>
		<template v-for="(item, index) in folderList" :key="item.fileId">
			<span class="iconfont icon-right" aria-hidden="true"></span>
			<button v-if="index < folderList.length - 1" type="button" class="link"
				:title="item.fileName" @click="setCurrentFolder(index)">{{ item.fileName || "文件夹" }}</button>
			<span v-else class="text" :title="item.fileName" aria-current="page">{{ item.fileName || "文件夹" }}</span>
		</template>
	</nav>
</template>

<script setup>
import { getCurrentInstance, ref, watch } from "vue"
import { useRoute, useRouter } from "vue-router"

const { proxy } = getCurrentInstance()
const router = useRouter()
const route = useRoute()
const emit = defineEmits(["navChange"])
const folderList = ref([])
const notifyFolder = () => {
	const folders = folderList.value
	emit("navChange", {
		curFolder: folders[folders.length - 1] || { fileId: "0" }
	})
}

const changeFolders = (folders) => {
	folderList.value = folders
	const query = { ...route.query }
	if (folders.length) query.path = folders.map(item => item.fileId).join("/")
	else delete query.path
	router.push({ path: route.path, query, hash: route.hash })
}
const openFolder = ({ fileId, fileName }) => {
	changeFolders([...folderList.value, { fileId, fileName }])
}
const setCurrentFolder = (index) => changeFolders(folderList.value.slice(0, index + 1))
defineExpose({ openFolder })

watch(() => route.fullPath, async (_, __, onCleanup) => {
	if (route.name !== 'fileList') return
	const path = typeof route.query.path === "string" ? route.query.path : ""
	const existingFolders = new Map(folderList.value.map(item => [item.fileId, item]))
	folderList.value = path.split("/").filter(Boolean).map(fileId => existingFolders.get(fileId) || { fileId })
	notifyFolder()
	if (folderList.value.every(item => item.fileName)) return

	let active = true
	onCleanup(() => { active = false })
	const result = await proxy.Request({ url: "/admin/getFolderInfo", params: { path }, showLoading: false })
	if (active && result) {
		// 服务端返回的顺序不一定等于用户打开文件夹的顺序。
		const names = new Map(result.data.map(item => [item.fileId, item.fileName]))
		folderList.value = folderList.value.map(item => ({ ...item, fileName: names.get(item.fileId) || item.fileName }))
	}
}, { immediate: true })
</script>

<style lang="scss" scoped>
.top-navigation {
	display: flex;
	flex-wrap: wrap;
	align-items: center;
	gap: 2px;
	min-height: 40px;
	padding: 4px 0;
	font-size: 13px;
	.all-file { font-weight: 600; }
	.link, .text {
		max-width: 100%;
		overflow: hidden;
		text-overflow: ellipsis;
		white-space: nowrap;
	}
	.link {
		padding: 4px;
		border: 0;
		background: transparent;
		color: #17629e;
		font: inherit;
		cursor: pointer;
		&:hover { text-decoration: underline; }
	}
	.icon-right { color: #8190a3; font-size: 12px; }
}
</style>
