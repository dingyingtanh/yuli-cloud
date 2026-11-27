<template>
  <div class="no-data">
	<div>
		<img width="50px" src="@/assets/icon-image/empty.png">
	</div>
	<div class="msg">{{ msg }}</div>
  </div>
</template>

<script setup>
	const props = defineProps({
		msg:{
			type:String
		}
	})
</script>

<style lang="scss" scoped>
.no-data{
	text-align: center;
	padding: 10px 0px;
	.msg{
		margin-top: 10px;
		color: #999999;
		font-size: 14px;
	}
}
</style>
