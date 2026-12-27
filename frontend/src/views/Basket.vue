<script setup lang="ts">
import { onMounted } from 'vue'
import { useShop } from '../composables/shop'
import CartPanel from '../components/CartPanel.vue'
const { refresh } = useShop()
onMounted(refresh)
</script>
<template>
  <main class="expanded">
    <CartPanel/>
  </main>
</template>
