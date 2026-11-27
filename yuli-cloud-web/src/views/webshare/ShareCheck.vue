<template>
  <main class="share-check brand-scene">
    <section class="code-panel" aria-labelledby="share-title">
      <img class="brand-wordmark" src="@/assets/brand/yuli-cloud-logo.png" alt="郁离云盘 · YULI CLOUD" />
      <h1 id="share-title">提取分享文件</h1>
      <div v-if="shareInfo.fileName" class="file-info">
        <Avatar :userId="shareInfo.userId" :avatar="shareInfo.avatar" :width="40" />
        <div class="share-info">
          <div class="file-name">{{ shareInfo.fileName }}</div>
          <div class="share-meta">{{ shareInfo.nickName }} · {{ shareInfo.shareTime }}</div>
        </div>
      </div>
      <p v-if="loadingInfo" role="status">正在加载分享信息…</p>
      <div v-else-if="infoError" class="info-error" role="status">
        <p>{{ infoError }}</p>
        <el-button @click="getShareInfo">重试</el-button>
      </div>
      <el-form v-else :model="formData" :rules="rules" ref="formDataRef" label-position="top"
               @submit.prevent="checkShare">
        <el-form-item label="提取码" prop="code">
          <el-input size="large" autocomplete="off" clearable placeholder="请输入提取码"
                    v-model.trim="formData.code" />
        </el-form-item>
        <el-button type="primary" native-type="submit" size="large" :loading="submitting">查看文件</el-button>
      </el-form>
    </section>
  </main>
</template>
<script setup>
import { ref, computed, watch, getCurrentInstance } from "vue"
const { proxy } = getCurrentInstance();
import { useRoute, useRouter } from "vue-router";
const route = useRoute();
const router = useRouter();

const api = {
	getShareInfo:"/showShare/getShareInfo",
	checkShareCode:"/showShare/checkShareCode",

}
const shareId = computed(() => route.params.shareId);
const shareInfo = ref({});
const loadingInfo = ref(true);
const infoError = ref("");
const submitting = ref(false);
const formData = ref({ code: "" });

const getShareInfo = async () => {
    const id = shareId.value;
    if (!id) return;
    shareInfo.value = {};
    formData.value.code = "";
    infoError.value = "";
    loadingInfo.value = true;
    const result = await proxy.Request({
        url: api.getShareInfo,
        params: { shareId: id },
        showLoading: false,
        errorCallback: (message) => {
            if (shareId.value === id) infoError.value = message;
        },
    });
    if (shareId.value !== id) return;
    loadingInfo.value = false;
    if (result?.data) {
        shareInfo.value = result.data;
    } else if (!infoError.value) {
        infoError.value = "暂时无法加载分享信息，请稍后重试。";
    }
};
watch(shareId, getShareInfo, { immediate: true });
const formDataRef = ref();
const rules = {
  code: [{ required: true, message: "请输入提取码" }],
};

const checkShare = async () => {
    if (submitting.value) return;
    submitting.value = true;
    const id = shareId.value;
    try {
        const valid = await formDataRef.value.validate().catch(() => false);
        if (!valid || id !== shareId.value) return;
        const result = await proxy.Request({
            url: api.checkShareCode,
            params: { shareId: id, code: formData.value.code },
            showLoading: false,
        });
        if (result && id === shareId.value) {
            router.replace({ path: `/share/${id}`, query: route.query });
        }
    } finally {
        submitting.value = false;
    }
};
</script>
<style lang="scss" scoped>
.share-check {
  display: flex;
  align-items: flex-start;
  flex-direction: column;
  padding: 28px clamp(20px, 8vw, 160px);
}
.code-panel {
  width: min(100%, 430px);
  margin-block: auto;
  padding: clamp(22px, 4vw, 36px);
  border: 1px solid #e0e7ff;
  border-radius: 18px;
  background: #f8fafc;
  box-shadow: 0 22px 60px rgb(2 6 23 / 32%);
  color: #17213c;
  .brand-wordmark { width: 180px; }
  h1 { font-size: 26px; margin: 24px 0 16px; line-height: 1.3; }
  .el-button--primary { width: 100%; background: #504bc7; border: 0; }
}
.file-info {
  display: flex;
  gap: 10px;
  align-items: center;
  margin-bottom: 20px;
  padding: 12px;
  border-radius: 10px;
  background: #ebeff8;
  .share-info { min-width: 0; overflow-wrap: anywhere; }
  .file-name { font-weight: 600; }
  .share-meta { margin-top: 4px; color: #526078; font-size: 12px; }
}
@media (max-width: 700px) {
  .share-check { align-items: center; padding: 24px 16px; }
}
</style>
