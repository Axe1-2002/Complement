<script setup lang="ts">
const props = defineProps<{ value: number; disabled?: boolean }>()
const emit = defineEmits<{ change: [quantity: number] }>()

function edit(event: Event) {
  const input = event.target as HTMLInputElement
  const next = input.valueAsNumber
  input.value = String(props.value)
  if (next !== props.value) emit('change', next)
}
</script>

<template>
  <input class="quantity" type="number" aria-label="Quantité" min="1" :value="value" :disabled="disabled"
    @change="edit" @keydown.enter="($event.target as HTMLInputElement).blur()">
</template>
