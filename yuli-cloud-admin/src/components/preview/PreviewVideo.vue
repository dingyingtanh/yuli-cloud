<template>
  <p v-if="failed" class="video-error" role="status">无法播放此视频，请下载后查看。</p>
  <div v-else ref="container" class="video-player"></div>
</template>

<script>
let hlsReady
function loadHls() {
  if (window.Hls) return Promise.resolve(window.Hls)
  if (!hlsReady) {
    hlsReady = new Promise((resolve, reject) => {
      const script = document.createElement('script')
      script.src = import.meta.env.BASE_URL + 'hls.min.js'
      script.onload = () => resolve(window.Hls)
      script.onerror = () => {
        hlsReady = undefined
        script.remove()
        reject(new Error('播放器加载失败'))
      }
      document.head.append(script)
    })
  }
  return hlsReady
}
</script>

<script setup>
import { onMounted, onUnmounted, ref } from 'vue'
import DPlayer from 'dplayer'

const props = defineProps({ url: String })
const container = ref()
const failed = ref(false)
let player
let hls
function playbackFailed() {
  failed.value = true
}
onMounted(async () => {
  try {
    const nativeHls = document.createElement('video').canPlayType('application/vnd.apple.mpegurl')
    const Hls = nativeHls ? null : await loadHls()
    if (!container.value) return
    if (!nativeHls && !Hls?.isSupported()) {
      failed.value = true
      return
    }
    player = new DPlayer({
      container: container.value,
      theme: '#635cca',
      screenshot: true,
      video: {
        url: '/api' + props.url,
        type: nativeHls ? 'normal' : 'customHls',
        customType: {
          customHls(video) {
            hls = new Hls()
            hls.on(Hls.Events.ERROR, (_event, error) => {
              if (error.fatal) playbackFailed()
            })
            hls.loadSource(video.src)
            hls.attachMedia(video)
          }
        }
      }
    })
    player.video.addEventListener('error', playbackFailed)
  } catch {
    failed.value = true
  }
})
onUnmounted(() => {
  player?.video?.removeEventListener('error', playbackFailed)
  hls?.destroy()
  player?.destroy()
})
</script>

<style scoped>
.video-player { width: 100%; }
.video-player :deep(video) { max-height: 80dvh; }
.video-error { width: 100%; text-align: center; color: white; }
</style>
