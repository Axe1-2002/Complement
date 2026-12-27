<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import type { Book } from '../model/entities'
import { price, message, useShop } from '../composables/shop'
import Modal from '../components/Modal.vue'
import Quantity from '../components/Quantity.vue'

const { catalogue, busy, add, notice } = useShop()
const book = ref<Book>()
const error = ref('')
const quantity = ref(1)
const failure = ref('')
const route = useRoute()
const router = useRouter()
onMounted(async () => {
  try {
    book.value = await catalogue.findById(Number(route.params.id))
  } catch (e) {
    error.value = message(e)
  }
})
async function submit() {
  if (!book.value) return
  if (await add(book.value.id, book.value.title, quantity.value)) {
    router.replace('/')
  } else {
    failure.value = notice.value
  }
}
</script>

<template>
  <Modal title="Fiche du livre" :busy="busy" @close="router.replace('/')">
    <template v-if="book">
      <h3>{{ book.title }}</h3>
      <p>{{ book.author.firstName }} {{ book.author.lastName }}</p>
      <dl>
        <dt>Sujet</dt><dd>{{ book.subject.name }}</dd>
        <dt>ISBN</dt><dd>{{ book.isbn }}</dd>
        <dt>Parution</dt><dd>{{ book.publishYear }}</dd>
        <dt>Pages</dt><dd>{{ book.pageCount }}</dd>
        <dt>Stock</dt><dd>{{ book.stockQuantity }}</dd>
        <dt>Prix unitaire</dt><dd>{{ price(book.price) }}</dd>
      </dl>
      <p v-if="failure" class="error" role="alert">{{ failure }}</p>
      <div class="row actions">
        <Quantity :value="quantity" :disabled="busy || !book.stockQuantity" @change="quantity = $event"/>
        <button class="primary" :disabled="busy || !book.stockQuantity || !Number.isInteger(quantity) || quantity <= 0" @click="submit">Ajouter au panier</button>
      </div>
    </template>
    <p v-else>{{ error || 'Chargement…' }}</p>
  </Modal>
</template>
