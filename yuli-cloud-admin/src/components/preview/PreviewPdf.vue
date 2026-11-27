<template>
  <div class="pdf-preview"><VuePdfEmbed :source="'/api' + url" /></div>
</template>

<script setup>
import VuePdfEmbed from 'vue-pdf-embed'
defineProps({ url: String })
</script>

<style scoped>
.pdf-preview { width: 100%; min-width: 0; }
</style>
