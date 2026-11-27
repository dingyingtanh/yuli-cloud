<template>
	<el-avatar class="avatar" :size="width" :src="avatarUrl" alt="">
		<img :src="defaultAvatar" alt="" />
	</el-avatar>
</template>

<script setup>
import { computed, getCurrentInstance } from 'vue'
import defaultAvatar from '@/assets/brand/default-avatar.webp'

const { proxy } = getCurrentInstance()
const props = defineProps({
	userId: String,
	avatar: String,
	timestamp: { type: Number, default: 0 },
	width: { type: Number, default: 40 }
})
const avatarUrl = computed(() => props.avatar || (props.userId
	? `${proxy.globalInfo.avatarUrl}${encodeURIComponent(props.userId)}?t=${props.timestamp}`
	: ''))
</script>

<style scoped>
.avatar {
	display: inline-flex;
	flex-shrink: 0;
	margin: 0 10px;
	background: #cad0f3;
}
.avatar img {
	width: 100%;
	height: 100%;
	object-fit: cover;
}
</style>
