<template>
	<div class="avatar-upload">
		<Avatar :width="150" :user-id="modelValue?.userId" :timestamp="timestamp"
			:avatar="previewUrl || modelValue?.qqAvatar" />
		<el-upload :show-file-list="false" accept=".png,.jpg,.jpeg,.bmp,.gif" :http-request="selectFile">
			<el-button type="primary">上传头像</el-button>
		</el-upload>
	</div>
</template>

<script setup>
import { ref, watch } from 'vue'
import Avatar from './Avatar.vue'

const props = defineProps({ modelValue: Object })
const emit = defineEmits(['update:modelValue'])
const timestamp = Date.now()
const previewUrl = ref('')

watch(() => props.modelValue, (value, _, onCleanup) => {
	previewUrl.value = ''
	if (value instanceof File) {
		const url = URL.createObjectURL(value)
		previewUrl.value = url
		onCleanup(() => URL.revokeObjectURL(url))
	}
}, { immediate: true })

const selectFile = ({ file }) => emit('update:modelValue', file)
</script>

<style scoped>
.avatar-upload {
	display: flex;
	align-items: center;
	flex-wrap: wrap;
	gap: 12px;
}
.avatar-upload .avatar { margin: 0; }
</style>
