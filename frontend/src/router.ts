import { createRouter, createWebHistory } from 'vue-router'
import Catalogue from './views/Catalogue.vue'
import Detail from './views/Detail.vue'
import Basket from './views/Basket.vue'

export const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', component: Catalogue, children: [
      { path: 'livres/:id', name: 'book', component: Detail },
    ] },
    { path: '/connexion', name: 'login', component: Catalogue },
    { path: '/inscription', name: 'register', component: Catalogue },
    { path: '/panier', name: 'basket', component: Basket },
    { path: '/:pathMatch(.*)*', redirect: '/' }
  ]
})

router.beforeEach(to => {
  const connected = sessionStorage.getItem('token')
  if (to.name === 'basket' && !connected) return { name: 'login' }
  if (connected && (to.name === 'login' || to.name === 'register')) return '/'
})
