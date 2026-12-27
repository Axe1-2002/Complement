<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { price, useShop } from '../composables/shop'
import Modal from './Modal.vue'
import Quantity from './Quantity.vue'

const { cart, count, cartError, busy, update, remove, clear, purchase, refresh, connected } = useShop()
const confirmation = ref<'purchase' | 'clear' | 'paid'>()
const paidAmount = ref('')
const selected = ref<number>()
const disabled = computed(() => busy.value || !count.value || !!cartError.value)
watch(cart, value => {
  if (!value.items.some(item => item.bookId === selected.value)) selected.value = value.items[0]?.bookId
}, { immediate: true })

async function confirmAction() {
  if (confirmation.value === 'purchase') {
    paidAmount.value = price(cart.value.amount)
    confirmation.value = await purchase() ? 'paid' : undefined
  } else {
    await clear()
    confirmation.value = undefined
  }
}
</script>

<template>
  <fieldset class="cart">
    <legend>Mon panier</legend>
    <div class="scroll">
      <table aria-label="Mon panier">
        <thead><tr><th>Id</th><th>Titre</th><th>Quantité</th><th>Prix unitaire</th><th>Total</th></tr></thead>
        <tbody>
          <tr v-for="item in cart.items" :key="item.bookId" :class="{ selected: item.bookId === selected }"
            :aria-selected="item.bookId === selected" tabindex="0" @click="selected = item.bookId"
            @keydown.enter="selected = item.bookId" @keydown.space.prevent="selected = item.bookId">
            <td>{{ item.bookId }}</td><td>{{ item.title }}</td>
            <td class="center"><Quantity :value="item.quantity" :disabled="busy || !!cartError" @change="update(item.bookId, $event)"/></td>
            <td class="num">{{ price(item.price) }}</td><td class="num">{{ price(item.subtotal) }}</td>
          </tr>
        </tbody>
      </table>
      <div v-if="cartError" class="empty error">{{ cartError }} <button @click="refresh">Réessayer</button></div>
      <div v-else-if="!count" class="empty">Votre panier est vide.</div>
    </div>
    <div class="actions">
      <strong class="summary">Total : {{ price(cart.amount) }}</strong>
      <button v-if="$route.name === 'basket'" @click="$router.push('/')">Retour au catalogue</button>
      <button v-else :disabled="!connected" @click="$router.push('/panier')">Agrandir le panier</button>
      <button :disabled="disabled || !selected" @click="selected && remove(selected)">Retirer du panier</button>
      <button :disabled="disabled" @click="confirmation = 'clear'">Vider le panier</button>
      <button :disabled="disabled" @click="confirmation = 'purchase'">Valider l’achat</button>
    </div>
    <Modal v-if="confirmation && connected" :busy="busy" @close="confirmation = undefined"
      :title="confirmation === 'paid' ? 'Achat validé' : confirmation === 'clear' ? 'Vider le panier' : 'Confirmation de l’achat'">
      <template v-if="confirmation === 'paid'">
        <p>Votre achat de {{ paidAmount }} est enregistré.</p>
        <div class="actions"><button @click="confirmation = undefined; $router.push('/')">OK</button></div>
      </template>
      <template v-else>
        <p v-if="confirmation === 'purchase'">Confirmer la commande de {{ count }} article(s) pour {{ price(cart.amount) }} ?</p>
        <p v-else>Retirer tous les articles du panier ?</p>
        <div class="actions">
          <button :disabled="busy" @click="confirmation = undefined">Annuler</button>
          <button :disabled="busy" @click="confirmAction">{{ confirmation === 'purchase' ? 'Confirmer l’achat' : 'Confirmer' }}</button>
        </div>
      </template>
    </Modal>
  </fieldset>
</template>
