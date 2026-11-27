<template>
	<div class="table-wrapper">
		<el-table ref="dataTable"
			:data="dataSource.list || []" 	
			:height="options.tableHeight"
			:max-height="options.tableHeight ? undefined : '65vh'"
			:stripe="options.stripe"
			:border="options.border"
			header-row-class-name="table-header-row"
			highlight-current-row
			@row-click="handleRowClick"
			@selection-change="handleSelectionChange"
		>
			<!-- selection选择框 -->
			<el-table-column
				v-if="options.selectType && options.selectType == 'checkbox'"
				type="selection"
				width="50"
				align="center"
			></el-table-column>
			<!-- 序号 -->
			<el-table-column
				v-if="options.showIndex"
				label="序号"
				type="index"
				width="60"
				align="center"
			></el-table-column>
			<!-- 数据列 -->
			<el-table-column
				v-for="column in displayedColumns"
				:key="column.prop"
				:prop="column.prop"
				:label="column.label"
				:align="column.align || 'left'"
				:width="column.width"
				:min-width="compactFiles ? undefined : column.minWidth"
				:fixed="column.fixed"
			>
				<template v-if="column.scopedSlots" #default="scope">
					<slot :name="column.scopedSlots" :index="scope.$index" :row="scope.row" />
					<dl v-if="compactFiles" class="row-details">
						<div v-for="detail in detailColumns" :key="detail.prop">
							<dt>{{ detail.label }}</dt>
							<dd><slot v-if="detail.scopedSlots" :name="detail.scopedSlots" :index="scope.$index" :row="scope.row" /><template v-else>{{ scope.row[detail.prop] }}</template></dd>
						</div>
					</dl>
				</template>
			</el-table-column>
		</el-table>
		<!-- 分页 -->
		<div class="pagination" v-if="showPagination && dataSource.totalCount">
			<el-pagination
				background
				:total="dataSource.totalCount"
				:page-sizes="[15,30,50,100]"
				:page-size="dataSource.pageSize"
				:current-page="dataSource.pageNo"
				:layout="layout"
				:pager-count="5"
				@size-change="handlePageSizeChange"
				@current-change="handlePageNoChange"
				style="text-align: right">
			</el-pagination>
		</div>
	</div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from "vue"
const emit = defineEmits(['rowSelected','rowClick'])
const props = defineProps({
	dataSource:Object,
	showPagination:{
		type:Boolean,
		default:true
	},
	showPageSize:{
		type:Boolean,
		default:true
	},
	options:{
		type:Object,
		default:{
			extHeight:0,
			showIndex:false
		}
	},
	columns:Array,
	fetch:Function, //获取数据的函数
	initFetch:{
		type:Boolean,
		default:true
	},
})
const smallScreen = window.matchMedia('(max-width: 720px)')
const narrow = ref(smallScreen.matches)
const updateWidth = event => { narrow.value = event.matches }
onMounted(() => smallScreen.addEventListener('change', updateWidth))
onUnmounted(() => smallScreen.removeEventListener('change', updateWidth))

const fileColumn = computed(() => props.columns.find(column => column.prop === 'fileName'))
const compactFiles = computed(() => narrow.value && !!fileColumn.value)
const displayedColumns = computed(() => compactFiles.value ? [fileColumn.value] : props.columns)
const detailColumns = computed(() => props.columns.filter(column => column !== fileColumn.value))
const layout = computed(() => props.showPageSize
	? 'total, sizes, prev, pager, next, jumper'
	: 'total, prev, pager, next, jumper')
//初始化
const init= () =>{
	if(props.initFetch && props.fetch){
		props.fetch();
	}	
}
init()

const dataTable = ref();
// 清除选项
const clearSelection = () => {
  dataTable.value.clearSelection();
}
/**
 * 设置当前选中的行
 * @param {String} rowKey - 用于标识行的键
 * @param {*} rowValue - 用于标识行的值
 */
const setCurrentRow = (rowKey,rowValue) =>{
    // 在数据源列表中查找匹配的行
	let row = props.dataSource.list.find((item)=>{
		return item[rowKey] === rowValue;
	})
    // 设置找到的行作为当前选中行
	dataTable.value.setCurrentRow(row);
}
//将子组件暴露出去，否则父组件无法调用
defineExpose({dataTable,clearSelection,setCurrentRow});

//行点击
const handleRowClick = (row) =>{
	emit('rowClick',row)
};

/**
 * 处理多选时的选择变化
 * 当用户在多选表格中选择行时调用此函数
 * 它通过自定义事件'rowSelected'向外部组件传递选中的行数据
 * 
 * @param {Object} row - 选中的行数据对象
 */
const handleSelectionChange = (row) =>{
  emit('rowSelected',row)
}
/**
 * 切换每页大小
 * 当用户改变每页显示的数据量时，此函数会被触发
 * 它会更新数据源的每页大小和当前页码，然后重新获取数据
 * 
 * @param {number} size - 用户选择的新的每页大小
 */
const handlePageSizeChange = (size) =>{
  // 更新数据源的每页大小
  props.dataSource.pageSize = size
  // 重置当前页码为第1页，因为改变了每页大小，需要从头开始显示
  props.dataSource.pageNo = 1
  // 使用新的每页大小和页码重新获取数据
  props.fetch();
}
/**
 * 切换页码
 * @param {number} pageNo - 用户选择的页码
 */
const handlePageNoChange = (pageNo) =>{
  // 将数据源的每页数量设置为当前选择的每页数量
  props.dataSource.pageNo = pageNo;
  // 调用数据获取方法，以更新数据源根据新的页码
  props.fetch();
}
</script>

<style lang="scss" scoped>
.table-wrapper {
	width: 100%;
	min-width: 0;
	overflow: hidden;
	display: flex;
	flex-direction: column;
}

.row-details {
	display: flex;
	flex-wrap: wrap;
	gap: 2px 14px;
	margin: 0 0 6px;
	color: #58677a;
	font-size: 12px;
	line-height: 1.55;
	div { display: flex; flex-wrap: wrap; gap: 5px; }
	div:has(dd:empty), div:has(dd > span:empty) { display: none; }
	dt { color: #667388; }
	dd { margin: 0; }
}

.pagination {
	padding-block: 12px;
	padding-right: 10px;
	overflow-x: auto;
}

.el-pagination {
	justify-content: right;
}

:deep(.el-table) {
	--el-table-header-bg-color: #f4f6fb;
	--el-table-header-text-color: #526079;
	--el-table-row-hover-bg-color: #f7f8ff;
	--el-table-border-color: #e4e8f1;
}
:deep(.el-table__cell) {
	padding: 4px 0px;
}

// 响应式调整
@media screen and (max-width: 768px) {
	.pagination {
		padding: 10px 5px;
		
		.el-pagination {
			justify-content: safe center;
		}
	}
	
	:deep(.el-pagination) {
		.el-pagination__sizes,
		.el-pagination__jump {
			display: none;
		}
	}
}
</style>
