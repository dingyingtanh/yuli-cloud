<template>
	<section class="uploader-panel" aria-label="本次上传任务">
		<div class="uploader-title">上传文件 <span class="tips">仅显示本次上传任务</span></div>
		<div class="file-list">
			<div v-for="item in fileList" :key="item.uid" class="file-item">
				<div class="upload-panel">
					<div class="file-name" :title="item.fileName">{{ item.fileName }}</div>
					<el-progress v-if="item.status === 'init'" :percentage="item.md5Progress" />
					<el-progress v-else-if="['uploading', 'upload_finish', 'upload_seconds'].includes(item.status)"
						:percentage="item.uploadProgress" />
					<div class="upload-status">
						<span :class="['iconfont', 'icon-' + STATUS[item.status].icon]" aria-hidden="true"></span>
						<span role="status">{{ item.errorMessage || (item.pause && item.status === 'uploading' ? '已暂停' : STATUS[item.status].desc) }}</span>
						<span class="upload-info" v-if="item.status === 'uploading'">
							{{ proxy.Utils.size2Str(item.uploadSize) || '0 B' }} / {{ proxy.Utils.size2Str(item.totalSize) }}
						</span>
					</div>
				</div>
				<div class="op">
					<button v-if="item.status === 'uploading'" type="button" @click="togglePause(item)">
						{{ item.pause ? "继续" : "暂停" }}
					</button>
					<button v-if="item.status !== 'init'" type="button" @click="removeTask(item)">
						{{ item.status === 'uploading' ? "取消" : "清除" }}
					</button>
				</div>
			</div>
			<NoData v-if="!fileList.length" msg="暂无上传任务" />
		</div>
	</section>
</template>

<script setup>
import { getCurrentInstance, reactive, ref } from "vue"
import SparkMD5 from "spark-md5"

const { proxy } = getCurrentInstance()
const emit = defineEmits(["uploadCallback"])
const chunkSize = 4 * 1024 * 1024
const fileList = ref([])
const STATUS = {
	emptyfile: { desc: "文件为空", icon: "close" },
	fail: { desc: "上传失败", icon: "close" },
	init: { desc: "解析中", icon: "clock" },
	uploading: { desc: "上传中", icon: "upload" },
	upload_finish: { desc: "上传完成", icon: "ok" },
	upload_seconds: { desc: "秒传完成", icon: "ok" }
}

const computeMd5 = async item => {
	const spark = new SparkMD5.ArrayBuffer()
	try {
		for (let start = 0; start < item.totalSize; start += chunkSize) {
			const end = Math.min(start + chunkSize, item.totalSize)
			const buffer = await item.file.slice(start, end).arrayBuffer()
			spark.append(buffer)
			item.md5Progress = Math.floor(end / item.totalSize * 100)
		}
		return spark.end()
	} finally {
		spark.destroy()
	}
}

const uploadChunks = async item => {
	if (item.running || item.removed || item.status !== "uploading") return
	item.running = true
	try {
		const chunks = Math.ceil(item.totalSize / chunkSize)
		while (item.chunkIndex < chunks && !item.pause && !item.removed) {
			const start = item.chunkIndex * chunkSize
			const end = Math.min(item.totalSize, start + chunkSize)
			const result = await proxy.Request({
				url: "/file/uploadFile",
				showLoading: false,
				showError: false,
				dataType: "file",
				params: {
					file: item.file.slice(start, end),
					fileName: item.fileName,
					fileMd5: item.md5,
					chunkIndex: item.chunkIndex,
					chunks,
					fileId: item.fileId,
					filePid: item.filePid
				},
				errorCallback: message => { item.errorMessage = message },
				uploadProgressCallback: ({ loaded }) => {
					item.uploadSize = Math.min(start + loaded, end)
					item.uploadProgress = Math.floor(item.uploadSize / item.totalSize * 100)
				}
			})
			const response = result?.data
			if (!response || !["uploading", "upload_finish", "upload_seconds"].includes(response.status)) {
				item.status = "fail"
				item.errorMessage ||= "上传失败，请重新选择文件"
				return
			}
			item.fileId = response.fileId
			item.chunkIndex++
			item.status = response.status
			if (item.status !== "uploading") {
				item.uploadProgress = 100
				item.uploadSize = item.totalSize
				emit("uploadCallback")
				return
			}
		}
	} finally {
		item.running = false
	}
}

const addFile = async (file, filePid) => {
	const item = reactive({
		uid: file.uid, fileName: file.name, file, filePid, totalSize: file.size,
		status: file.size ? "init" : "emptyfile", md5Progress: 0, uploadProgress: 0,
		uploadSize: 0, chunkIndex: 0, pause: false, running: false, removed: false, errorMessage: ""
	})
	fileList.value.unshift(item)
	if (!file.size) return
	try {
		item.md5 = await computeMd5(item)
	} catch {
		item.status = "fail"
		item.errorMessage = "文件读取失败，请重新选择文件"
		return
	}
	item.status = "uploading"
	await uploadChunks(item)
}

const togglePause = item => {
	item.pause = !item.pause
	if (!item.pause) uploadChunks(item)
}
const removeTask = item => {
	item.removed = true
	fileList.value = fileList.value.filter(task => task.uid !== item.uid)
}
defineExpose({ addFile })
</script>

<style lang="scss" scoped>
.uploader-title {
	display: flex;
	align-items: baseline;
	gap: 8px;
	padding: 10px;
	border-bottom: 1px solid #dbe3ed;
	font-size: 15px;
	.tips { color: #5a687a; font-size: 12px; }
}
.file-list { max-height: min(60vh, 480px); overflow: auto; }
.file-item {
	display: flex;
	align-items: center;
	gap: 12px;
	padding: 12px 10px;
	border-bottom: 1px solid #e9edf2;
}
.upload-panel { flex: 1; min-width: 0; }
.file-name {
	margin-bottom: 4px;
	overflow: hidden;
	text-overflow: ellipsis;
	white-space: nowrap;
	color: #29384b;
}
.upload-status {
	display: flex;
	align-items: baseline;
	flex-wrap: wrap;
	gap: 4px;
	margin-top: 4px;
	color: #526377;
	font-size: 13px;
}
.upload-info { font-size: 12px; }
.op { display: flex; flex-wrap: wrap; gap: 4px; }
.op button {
	border: 0;
	border-radius: 4px;
	padding: 6px;
	background: #f1f6fa;
	color: #185c94;
	cursor: pointer;
}
</style>
