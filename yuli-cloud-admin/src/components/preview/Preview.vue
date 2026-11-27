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


const url = ref(null)
const imageUrl = computed(() => url.value ? "/api" + url.value : "")
const createDownloadUrl = ref(null)
const downloadUrl = "/api/admin/download"
const fileInfo = ref({})
const imageViewRef = ref()

const showPreview = async (data) => {
    fileInfo.value = data
    const filePath = "/" + encodeURIComponent(data.userId) + "/" + encodeURIComponent(data.fileId)
    url.value = (data.fileCategory == 1 ? "/admin/ts/getVideoInfo" : "/admin/getFile") + filePath
    createDownloadUrl.value = "/admin/createDownloadUrl" + filePath
    if (data.fileCategory == 3) {
        await nextTick()
        imageViewRef.value.show(0)
    } else {
        windowShow.value = true
    }
}
defineExpose({ showPreview })
</script>
