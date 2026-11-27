<template>
	<div class="code">
		<div class="top-op">
			<div class="encode-select">
				<!-- 下拉框 -->
				 <!-- 下拉框 -->
					 <el-select aria-label="文本编码" v-model="encode" @change="showText" >
					   <el-option value="utf8" label="utf8编码"></el-option>
					   <el-option value="gbk" label="gbk编码"></el-option>
					 </el-select>
					 <div class="tips">乱码了？切换编码</div>
			</div>
			<div class="copy-btn">
				<el-button type="primary" @click="copy">复制</el-button>
			</div>
		</div>
		<HighlightCode autodetect :code="txtContent"></HighlightCode>
	</div>
</template>

<script setup>
import useClipboard from "vue-clipboard3"
const { toClipboard } = useClipboard()
import { ref, reactive, getCurrentInstance, nextTick,onMounted } from "vue"
import highlightjs from '@highlightjs/vue-plugin'
import 'highlight.js/lib/common'
import 'highlight.js/styles/atom-one-dark.css'
const HighlightCode = highlightjs.component
const { proxy } = getCurrentInstance();

const props = defineProps({
	url:{
		type:String
	}
})
 
const txtContent = ref("")
const blobResult = ref()
const encode = ref("utf8")
const readTxt = async ()=>{
	let result = await proxy.Request({
		url:props.url,
		responseType:"blob"
	})
	if(!result){
		return
	}
	blobResult.value = result
	showText();
}
const showText = ()=>{	
	if (!blobResult.value) return
	const reader = new FileReader();
	reader.onload = ()=>{
		let txt = reader.result
		txtContent.value = txt
	}
	reader.readAsText(blobResult.value,encode.value)
}
onMounted(()=>{
	readTxt()
})
const copy = async ()=>{
	await toClipboard(txtContent.value)
	proxy.Message.success("复制成功")
}
</script>

<style lang="scss" scoped>
.code{
	width: 100%; min-width: 0;
	.el-select { width: 115px; flex-shrink: 0; }
	.top-op{
		display: flex;
		align-items: center;
		justify-content: space-around;
	}
	.encode-select{
		flex:1;
		display:flex;
		align-items: center;
		margin: 5px 10px;
		.tips{
			margin-left: 10px;
			color: #828282;
		}
	}
	.copy-btn{
		margin-right: 10px;
	}
	pre{
		margin: 0px;
	}
}
</style>
