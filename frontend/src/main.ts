import { createApp } from 'vue'
import App from './App.vue'
import { router } from './router'
import { HttpClient } from './model/dao/implementation/HttpClient'
import { AuthDAO } from './model/dao/implementation/AuthDAO'
import { CartDAO } from './model/dao/implementation/CartDAO'
import { CatalogueDAO } from './model/dao/implementation/CatalogueDAO'
import { createShop, shopKey } from './composables/shop'
import './style.css'

const endpoint = import.meta.env.VITE_API_URL || 'http://localhost:8080/api'
const http = new HttpClient(endpoint.replace(/\/$/, ''), () => {
  shop.reset()
  shop.notify('Session expirée. Reconnecte-toi.')
  if (router.currentRoute.value.name === 'basket') {
    router.replace({ name: 'login' })
  }
})
const shop = createShop(new CatalogueDAO(http), new AuthDAO(http), new CartDAO(http), router)
createApp(App).provide(shopKey, shop).use(router).mount('#app')
shop.refresh()
