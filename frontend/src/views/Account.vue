<script setup lang="ts">
import { computed, onUnmounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { message, useShop } from '../composables/shop'
import Modal from '../components/Modal.vue'

const { auth, login, pending, add } = useShop()
const route = useRoute()
const router = useRouter()
const register = computed(() => route.name === 'register')
const firstName = ref('')
const lastName = ref('')
const email = ref('')
const id = ref<number>()
const assigned = ref<number>()
const submitting = ref(false)
const error = ref('')

// Fermer la fenêtre ou revenir au catalogue annule l'ajout en attente.
onUnmounted(() => { pending.value = undefined })

function switchMode() {
  error.value = ''
  router.replace({ name: register.value ? 'login' : 'register' })
}

async function submit() {
  if (submitting.value) return
  const client = { firstName: firstName.value.trim(), lastName: lastName.value.trim() }
  submitting.value = true
  error.value = ''
  try {
    if (register.value) {
      const result = await auth.register({ ...client, email: email.value.trim() })
      assigned.value = id.value = result.clientId
      await router.replace({ name: 'login' })
    } else if (id.value) {
      await login(client, id.value)
      const item = pending.value
      if (item) await add(item.id, item.title, item.quantity)
      await router.replace('/')
    }
  } catch (e) {
    error.value = message(e)
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <Modal :title="register ? 'Créer mon compte' : 'Connexion'" :busy="submitting" @close="router.replace('/')">
    <form class="account-form" @submit.prevent="submit">
      <p v-if="pending">Votre sélection : <strong>{{ pending.title }}</strong> (× {{ pending.quantity }})</p>
      <p v-if="register">Vous recevrez un numéro de client pour vos prochaines connexions.</p>
      <p v-else-if="assigned" role="status">Compte créé. Conservez votre numéro de client : <strong>{{ assigned }}</strong>.</p>
      <label>Nom <input v-model.trim="lastName" required maxlength="100" autocomplete="family-name" autofocus></label>
      <label>Prénom <input v-model.trim="firstName" required maxlength="100" autocomplete="given-name"></label>
      <label v-if="register">Email <input v-model.trim="email" required type="email" maxlength="255" autocomplete="email"></label>
      <label v-if="!register">Mon numéro de client <input v-model.number="id" min="1" required type="number"></label>
      <p v-if="error" class="error" role="alert">{{ error }}</p>
      <button :disabled="submitting">{{ register ? 'Créer mon compte' : pending ? 'Se connecter et ajouter' : 'Se connecter' }}</button>
      <button v-if="!assigned" type="button" class="switch" :disabled="submitting" @click="switchMode">
        {{ register ? 'Déjà inscrit ? Se connecter' : 'Pas encore de compte ? Créer mon compte' }}
      </button>
    </form>
  </Modal>
</template>
