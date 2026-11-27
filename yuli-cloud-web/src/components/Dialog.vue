 <template>
   <div>
    <el-dialog
    :show-close="showClose"
    :draggable="true"
    :model-value="show"
    :close-on-click-modal="false"
    :title="title"
    class="cust-dialog"
    :width="width"
    :align-center="top == null"
    :top="top == null ? undefined : top + 'px'"
    @close="close"
    >
        <div class="dialog-body" :style="{padding:padding+'px'}">
            <slot></slot>
        </div>
        <template v-if="(buttons && buttons.length>0) || showCancel">
            <div class="dialog-footer">
                <el-button link @click="close" v-if="showCancel">取消</el-button>
                <el-button 
                v-for="(btn,index) in buttons" :key="index" 
                :type="btn.type||'primary'" 
                @click="btn.click"
                >
                    {{ btn.text }}
                </el-button>
            </div>
        </template>
    </el-dialog>
   </div>
 </template>
 
 <script setup>
 // 定义props接收父组件参数
const props = defineProps({
    title:{
        type:String,
    },
    show:{
        type:Boolean,
        default:false
    },
    showClose:{
        type:Boolean,
        default:true
    },
    showCancel:{
        type:Boolean,
        default:true
    },
    top:{
        type:Number,
        default:undefined,
    },
    width:{
        type:String,
        default:"30%"
    },
    buttons:{
        type:Array,
    },
    padding:{
        type:Number,
        default:15
    }
})

// 定义emit发送事件给父组件
const emit = defineEmits();
const close = () =>{
    emit("close"); 
};

 </script>
 
 <style lang="scss">
 .cust-dialog{
    max-width: calc(100vw - 24px);
    max-height: calc(100dvh - 24px);
    overflow: auto;
    border-radius: 14px;
    overflow-wrap: anywhere;
    .el-dialog__body{
        padding: 0px;
    }
    .dialog-body{
        border-top: 1px solid #ddd;
        border-bottom: 1px solid #ddd;
        min-height: 80px;
        max-height: calc(100dvh - 155px);
        overflow: auto;
    }
    .dialog-footer{
        text-align: right ;
        padding: 5px 20px;
    }
 }
 </style>