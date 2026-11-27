<template>
	<!-- 图片预览 -->
  <PreviewImage
  ref="imageViewRef" :imageList="[imageUrl]" v-if="fileInfo.fileCategory==3">
  </PreviewImage>
  <!--盒子 -->
  <Window :show="windowShow" 
  @close="closeWindow"
  :width="fileInfo.fileCategory==1?1600:900"
  :title="fileInfo.fileName"
  :align="fileInfo.fileCategory==1?'center':'top'"
  v-else>	
  <!-- //视频播放 -->
  <PreviewVideo :url="url" v-if="fileInfo.fileCategory==1"></PreviewVideo>
  <!-- docx -->
  <PreviewDoc :url="url" v-if="fileInfo.fileType==5"></PreviewDoc>
  <!-- excel -->
 <PreviewExcel :url="url" v-if="fileInfo.fileType==6"></PreviewExcel>
 <!-- pdf -->
  <PreviewPdf :url="url" v-if="fileInfo.fileType==4"></PreviewPdf>
  <!-- txt -->
  <PreviewTxt :url="url" v-if="fileInfo.fileType==7 || fileInfo.fileType==8"></PreviewTxt>
  <!-- 音乐 -->
  <PreviewMusic :url="url" :fileName="fileInfo.fileName" v-if="fileInfo.fileCategory == 2"></PreviewMusic>
  <!-- 下载 -->
  <PreviewDownload :createDownloadUrl="createDownloadUrl"
  :downloadUrl="downloadUrl" 
  :fileInfo="fileInfo" 
  v-if="fileInfo.fileCategory == 5 && fileInfo.fileType !=8">
  </PreviewDownload>

  </Window>
</template>

<script setup>
import { ref, nextTick, computed, defineAsyncComponent } from "vue"
import PreviewImage from './PreviewImage.vue';
const PreviewVideo = defineAsyncComponent(() => import("./PreviewVideo.vue"))
const PreviewDoc = defineAsyncComponent(() => import("./PreviewDoc.vue"))
const PreviewExcel = defineAsyncComponent(() => import("./PreviewExcel.vue"))
const PreviewPdf = defineAsyncComponent(() => import("./PreviewPdf.vue"))
const PreviewTxt = defineAsyncComponent(() => import("./PreviewTxt.vue"))
const PreviewMusic = defineAsyncComponent(() => import("./PreviewMusic.vue"))
import PreviewDownload from "./PreviewDownload.vue"

const windowShow = ref(false)
const closeWindow = () =>{
	windowShow.value = false
}


const FILE_URL_MAP={
	0:{
		fileUrl: "/file/getFile",
		videoUrl:"/file/ts/getVideoInfo",
		createDownloadUrl:"/file/ts/createDownloadUrl",
		downloadUrl:"/api/file/download"
	},	
	2:{
		fileUrl: "/showShare/getFile",
		videoUrl:"/showShare/ts/getVideoInfo",
		createDownloadUrl:"/showShare/createDownloadUrl",
		downloadUrl:"/api/showShare/download"
	},
}
const url = ref(null)
const imageUrl = computed(() => url.value ? "/api" + url.value : "")
const createDownloadUrl = ref(null)
const downloadUrl = ref(null)

const fileInfo = ref({})
const imageViewRef = ref()


const showPreview = (data,showPart) =>{
	fileInfo.value = data
	if(data.fileCategory==3){
		url.value = FILE_URL_MAP[showPart].fileUrl + (showPart ? "/" + data.shareId : "") + "/" + data.fileId
		nextTick(()=>{
			imageViewRef.value.show(0)
		})
	}else{
		windowShow.value = true
		let _url = FILE_URL_MAP[showPart].fileUrl
		let _createDownloadUrl = FILE_URL_MAP[showPart].createDownloadUrl
		let _downloadUrl = FILE_URL_MAP[showPart].downloadUrl
		if(data.fileCategory==1){
			_url = FILE_URL_MAP[showPart].videoUrl
		}
		// debugger
		if(showPart == 0){
			_url = _url+"/"+data.fileId
			_createDownloadUrl = _createDownloadUrl+"/"+data.fileId
		}else if(showPart == 2){
			_url = _url+"/"+data.shareId+"/" + data.fileId
			_createDownloadUrl = _createDownloadUrl+"/"+data.shareId+"/" + data.fileId 
		}

		// debugger
		url.value = _url
		createDownloadUrl.value = _createDownloadUrl
		downloadUrl.value = _downloadUrl

	}
}
defineExpose({
	showPreview
})
</script>

<style lang="scss" scoped>
</style>
