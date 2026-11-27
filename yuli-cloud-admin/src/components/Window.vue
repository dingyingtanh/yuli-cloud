<template>
  <el-dialog v-if="show" :model-value="true" :title="title" :width="width"
             align-center append-to-body class="preview-window" @close="$emit('close')">
    <div class="content-body" :class="{ centered: align === 'center' }"><slot /></div>
  </el-dialog>
</template>

<script setup>
defineProps({
  show: Boolean,
  width: { type: Number, default: 1000 },
  title: String,
  align: { type: String, default: "top" }
})
defineEmits(["close"])
</script>

<style lang="scss">
.preview-window {
  max-width: calc(100vw - 24px);
  padding: 0;
  overflow: hidden;
  border-radius: 12px;
  .el-dialog__header {
    position: relative;
    margin: 0;
    padding: 12px 48px 12px 16px;
    background: #f4f6fb;
    border-bottom: 1px solid #e1e5ef;
  }
  .el-dialog__title { display: block; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
  .content-body { display: flex; overflow: auto; height: min(80dvh, calc(100dvh - 80px)); }
  .centered { align-items: center; background: #101827; }
}
</style>
