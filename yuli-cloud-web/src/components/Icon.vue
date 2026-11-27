<template>
  <span class="icon" :style="{ width: width + 'px', height: width + 'px' }">
    <img v-if="coverUrl && !coverFailed" :src="coverUrl"
      :style="{ objectFit: fit }" alt="" @error="coverFailed = true" />
    <img v-else-if="namedImage" :src="namedImage" :style="{ objectFit: fit }" alt="" />
    <svg v-else viewBox="0 0 48 48" aria-hidden="true" focusable="false">
      <use :href="spriteUrl + '#' + glyph" />
    </svg>
  </span>
</template>

<script setup>
import { computed, ref, watch } from 'vue'

const props = defineProps({
  fileType: [Number, String],
  fileName: String,
  iconName: String,
  coverUrl: String,
  width: { type: Number, default: 40 },
  fit: { type: String, default: 'cover' }
})

const coverFailed = ref(false)
watch(() => props.coverUrl, () => { coverFailed.value = false })

const spriteUrl = import.meta.env.BASE_URL + 'file-types.svg'
// 顺序对应服务端 FileTypeEnums；0 是网页端传入的目录标记。
const types = ['folder', 'video', 'music', 'image', 'pdf', 'word', 'excel', 'txt', 'code', 'zip', 'others']
const glyphNames = new Set([...types, 'file', 'slides'])
const namedImages = import.meta.glob('../assets/icon-image/{upload,pause,del,clean,no_data,share1,exe,empty}.png',
  { eager: true, import: 'default' })

// 旧记录及服务端归为“其他”的格式只调整图标，下载、预览仍沿用服务端类型。
const suffixes = new Map([
  ['doc', 'word'], ['docx', 'word'], ['odt', 'word'],
  ['xls', 'excel'], ['xlsx', 'excel'], ['csv', 'excel'], ['ods', 'excel'],
  ['ppt', 'slides'], ['pptx', 'slides'], ['odp', 'slides'],
  ['pdf', 'pdf'], ['txt', 'txt'], ['zip', 'zip'], ['7z', 'zip'], ['rar', 'zip'],
  ['jpg', 'image'], ['jpeg', 'image'], ['png', 'image'], ['gif', 'image'],
  ['webp', 'image'], ['svg', 'image'], ['tif', 'image'], ['tiff', 'image'],
  ['mp3', 'music'], ['flac', 'music'], ['mp4', 'video'], ['mov', 'video']
])

const glyph = computed(() => {
  if (props.iconName === 'ppt1') return 'slides'
  if (glyphNames.has(props.iconName)) return props.iconName

  const type = types[props.fileType]
  if (typeof type === 'string' && type !== 'others') return type
  const extension = props.fileName?.match(/\.([a-z0-9]+)$/i)?.[1].toLowerCase()
  return suffixes.get(extension) ?? 'others'
})
const namedImage = computed(() => {
  if (!props.iconName) return null
  return namedImages['../assets/icon-image/' + props.iconName + '.png']
})
</script>

<style scoped>
.icon {
  display: inline-block;
  flex-shrink: 0;
  overflow: hidden;
  border-radius: 3px;
  vertical-align: middle;
}
.icon img,
.icon svg {
  display: block;
  width: 100%;
  height: 100%;
}
</style>
