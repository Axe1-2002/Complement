<script setup lang="ts">
import { onMounted, onBeforeUnmount, ref } from 'vue'
defineProps<{ title: string; busy?: boolean }>()
defineEmits<{ close: [] }>()
const dialog = ref<HTMLDialogElement>()
onMounted(() => dialog.value?.showModal())
onBeforeUnmount(() => dialog.value?.close())
</script>

<template>
  <dialog ref="dialog" :aria-label="title" @cancel.prevent="!busy && $emit('close')">
    <div class="row heading">
      <h2>{{ title }}</h2>
      <button class="icon" aria-label="Fermer" :disabled="busy" @click="$emit('close')">×</button>
    </div>
    <slot/>
  </dialog>
</template>
