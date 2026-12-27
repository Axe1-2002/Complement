import { computed, inject, ref, type InjectionKey } from 'vue'
import type { Router } from 'vue-router'
import type { AuthAccess, CartAccess, CatalogueAccess } from '../model/dao/access'
import type { Cart, ClientName } from '../model/entities'

export const price = (amount: number) => amount.toLocaleString('fr-BE', { style: 'currency', currency: 'EUR' })
export const message = (error: unknown) => error instanceof Error ? error.message : 'Une erreur est survenue.'

export function createShop(catalogue: CatalogueAccess, auth: AuthAccess, carts: CartAccess, router: Router) {
  const name = ref(sessionStorage.getItem('firstName') || '')
  const connected = ref(Boolean(sessionStorage.getItem('token')))
  const cart = ref<Cart>({ items: [], amount: 0 })
  const count = computed(() => cart.value.items.reduce((sum, item) => sum + item.quantity, 0))
  const pending = ref<{ id: number; title: string; quantity: number }>()
  const busy = ref(false)
  const cartError = ref('')
  const notice = ref('')
  let timer: number
  let lastRead = 0

  function notify(text: string) {
    notice.value = text
    window.clearTimeout(timer)
    timer = window.setTimeout(() => { notice.value = '' }, 6500)
  }

  function reset() {
    lastRead++
    sessionStorage.removeItem('token')
    sessionStorage.removeItem('firstName')
    sessionStorage.removeItem('lastName')
    name.value = ''
    connected.value = false
    cart.value = { items: [], amount: 0 }
    cartError.value = ''
  }

  async function refresh() {
    if (!connected.value) return
    const read = ++lastRead
    try {
      const current = await carts.load()
      if (read === lastRead) {
        cart.value = current
        cartError.value = ''
      }
    } catch (error) {
      if (read === lastRead) cartError.value = message(error)
    }
  }

  async function login(client: ClientName, id: number) {
    const { token } = await auth.login(client, id)
    sessionStorage.setItem('token', token)
    sessionStorage.setItem('firstName', client.firstName)
    name.value = client.firstName
    connected.value = true
    await refresh()
    if (!connected.value) throw new Error("Session expirée")
  }

  async function logout() {
    if (busy.value) return
    busy.value = true
    try {
      await auth.logout()
      reset()
      await router.push('/')
      notice.value = ''
    } catch (error) {
      notify(message(error))
    } finally {
      busy.value = false
    }
  }

  // Les écritures HTTP renvoient 204. Une nouvelle lecture donne les montants calculés par MySQL.
  async function mutate(operation: () => Promise<void>, success?: string) {
    if (busy.value) return false
    busy.value = true
    try {
      await operation()
      if (success) notify(success)
      await refresh()
      return true
    } catch (error) {
      notify(message(error))
      await refresh()
      return false
    } finally {
      busy.value = false
    }
  }

  function validQuantity(quantity: number) {
    if (Number.isInteger(quantity) && quantity > 0) return true
    notify("La quantité doit être un entier positif.")
    return false
  }

  async function add(id: number, title: string, quantity = 1) {
    if (!validQuantity(quantity)) return false
    if (!connected.value) {
      pending.value = { id, title, quantity }
      await router.push({ name: 'login' })
      return false
    }
    return mutate(() => carts.add(id, quantity), 'Ajouté au panier.')
  }

  return { catalogue, auth, pending, name, connected, cart, count, cartError, busy, notice,
    notify, login, logout, reset, refresh, add,
    update: (id: number, quantity: number) => validQuantity(quantity) && mutate(() => carts.update(id, quantity)),
    remove: (id: number) => mutate(() => carts.remove(id), 'Livre retiré du panier.'),
    clear: () => mutate(() => carts.clear(), 'Panier vidé.'),
    purchase: () => mutate(() => carts.purchase())
  }
}

export const shopKey: InjectionKey<ReturnType<typeof createShop>> = Symbol('librairie')
export function useShop() {
  const shop = inject(shopKey)
  if (!shop) throw new Error('Librairie non initialisée')
  return shop
}
