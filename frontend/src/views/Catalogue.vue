<script setup lang="ts">
import { onMounted, ref, watch, computed } from 'vue'
import type { Book, Author, Subject, SearchCriteria } from '../model/entities'
import { useShop, price, message } from '../composables/shop'
import Quantity from '../components/Quantity.vue'
import CartPanel from '../components/CartPanel.vue'

const { catalogue, busy, cart, add } = useShop()
const books = ref<Book[]>([])
const subjects = ref<Subject[]>([])
const authors = ref<Author[]>([])
const title = ref('')
const authorId = ref('')
const subjectId = ref('')
const maxPrice = ref<number | ''>(0)
const limitPrice = ref(false)
const criteria = ref<SearchCriteria>({})
const selected = ref<Book>()
const quantity = ref(1)
const loading = ref(true)
const error = ref('')
const table = ref<HTMLElement>()
let lastRequest = 0

const columns = { id: 'Id', title: 'Titre', author: 'Auteur', subject: 'Sujet', isbn: 'ISBN', price: 'Prix', stockQuantity: 'Stock' }
type Column = keyof typeof columns
const sort = ref<Column>()
const ascending = ref(true)
function sortBy(column: Column) {
  ascending.value = sort.value !== column || !ascending.value
  sort.value = column
}
function field(book: Book, key: Column) {
  if (key === 'author') return book.author.lastName
  if (key === 'subject') return book.subject.name
  return book[key]
}
const rows = computed(() => {
  const key = sort.value
  if (!key) return books.value
  return [...books.value].sort((a, b) => {
    const left = field(a, key)
    const right = field(b, key)
    const result = typeof left === 'number' && typeof right === 'number'
      ? left - right : String(left).localeCompare(String(right), 'fr')
    return ascending.value ? result : -result
  })
})

function select(book: Book) {
  selected.value = book
  quantity.value = 1
}

async function load(resetSelection = false) {
  const request = ++lastRequest
  loading.value = true
  error.value = ''
  try {
    await catalogue.load(criteria.value)
    if (request !== lastRequest) return
    books.value = catalogue.getList()
    const previous = books.value.find(b => b.id === selected.value?.id)
    selected.value = resetSelection ? books.value[0] : previous || books.value[0]
    if (resetSelection || !previous) quantity.value = 1
    if (resetSelection) {
      table.value?.scrollTo(0, 0)
    }
  } catch (e) {
    if (request === lastRequest) error.value = message(e)
  } finally {
    if (request === lastRequest) loading.value = false
  }
}

async function init() {
  try {
    const [people, topics] = await Promise.all([catalogue.authors(), catalogue.subjects()])
    authors.value = people.sort((a,b) => a.lastName.localeCompare(b.lastName, 'fr'))
    subjects.value = topics.sort((a,b) => a.name.localeCompare(b.name, 'fr'))
    await load(true)
  } catch (e) {
    error.value = message(e)
    loading.value = false
  }
}

function search() {
  criteria.value = {
    title: title.value.trim(),
    authorId: authorId.value ? Number(authorId.value) : undefined,
    subjectId: subjectId.value ? Number(subjectId.value) : undefined,
    maxPrice: !limitPrice.value || maxPrice.value === '' ? undefined : maxPrice.value
  }
  load(true)
}

function reset() {
  title.value = authorId.value = subjectId.value = ''
  maxPrice.value = 0
  limitPrice.value = false
  sort.value = undefined
  search()
}

onMounted(init)
watch(cart, () => { if (subjects.value.length) load() })

</script>

<template>
  <main>
    <fieldset class="catalogue">
      <legend>Rechercher un livre</legend>
      <form class="criteria" @submit.prevent="search">
        <label>Titre : <input v-model="title" type="search"></label>
        <label>Auteur : <select v-model="authorId">
          <option value="">Tous les auteurs</option>
          <option v-for="author in authors" :key="author.id" :value="author.id">{{ author.firstName }} {{ author.lastName }}</option>
        </select></label>
        <label>Sujet : <select v-model="subjectId">
          <option value="">Tous les sujets</option>
          <option v-for="subject in subjects" :key="subject.id" :value="subject.id">{{ subject.name }}</option>
        </select></label>
        <div class="inline">
          <label><input type="checkbox" v-model="limitPrice">Prix maximum :</label>
          <input type="number" v-model.number="maxPrice" :disabled="!limitPrice" aria-label="Montant maximum" required step="0.01" min="0"> €
        </div>
        <button>Rechercher</button>
        <button type="button" @click="reset">Réinitialiser</button>
      </form>
      <div class="scroll" ref="table" :aria-busy="loading">
        <table aria-label="Livres disponibles">
          <thead><tr>
            <th v-for="(label, key) in columns" :key="key" :aria-sort="sort === key ? (ascending ? 'ascending' : 'descending') : 'none'">
              <button @click="sortBy(key)">{{ label }} <span v-if="sort === key">{{ ascending ? '▲' : '▼' }}</span></button>
            </th>
          </tr></thead>
          <tbody v-if="!error">
            <tr v-for="book in rows" :key="book.id" :class="{ selected: selected?.id === book.id }" :aria-selected="selected?.id === book.id"
              tabindex="0" @click="select(book)" @keydown.space.prevent="select(book)" @keydown.enter="select(book)"
              @dblclick="$router.push('/livres/' + book.id)">
              <td>{{ book.id }}</td><td>{{ book.title }}</td>
              <td>{{ book.author.firstName }} {{ book.author.lastName }}</td>
              <td>{{ book.subject.name }}</td><td>{{ book.isbn }}</td>
              <td class="num">{{ price(book.price) }}</td><td class="num">{{ book.stockQuantity }}</td>
            </tr>
          </tbody>
        </table>
        <div v-if="error" class="empty error">{{ error }} <button @click="init">Réessayer</button></div>
        <div v-else-if="!books.length" class="empty">{{ loading ? 'Chargement…' : 'Aucun livre trouvé.' }}</div>
      </div>
      <div class="actions">
        <span class="summary">{{ books.length }} livre(s)</span>
        <button :disabled="!selected || !!error" @click="$router.push('/livres/' + selected?.id)">Détails</button>
        <span>Quantité :</span>
        <Quantity :value="quantity" :disabled="busy || !selected" @change="quantity = $event"/>
        <button :disabled="!selected || busy || loading || !!error || !Number.isInteger(quantity) || quantity <= 0" @click="selected && add(selected.id, selected.title, quantity)">Ajouter au panier</button>
      </div>
    </fieldset>
    <CartPanel/>
  </main>
  <RouterView :key="$route.path"/>
</template>
