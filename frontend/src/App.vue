<script setup lang="ts">
import { useShop } from './composables/shop'
import Account from './views/Account.vue'
const { connected, notice, busy, cartError, name, logout } = useShop()
</script>

<template>
  <div class="window">
    <header>
      <svg width="19" height="17" viewBox="0 0 19 17" aria-hidden="true">
        <path fill="#fff" stroke="#14284c" d="M1 3h7l2 2 2-2h6v12h-6l-2 1-2-1H1z"/>
        <path stroke="#5279a4" d="M10 5v10M3 6h5M3 9h5M3 12h5M12 6h4M12 9h4M12 12h4"/>
      </svg>
      Librairie en ligne
      <div class="account-actions" v-if="connected">
        <span>Bonjour, {{ name }}</span>
        <button :disabled="busy" @click="logout">Se déconnecter</button>
      </div>
      <div class="account-actions" v-else>
        <button @click="$router.push({ name: 'login' })">Se connecter</button>
        <button @click="$router.push({ name: 'register' })">Créer mon compte</button>
      </div>
    </header>
    <Account v-if="$route.name === 'login' || $route.name === 'register'"/>
    <div v-if="cartError || notice" role="status">{{ cartError || notice }}</div>
    <RouterView/>
    <footer role="status">{{ connected ? 'Connecté' : 'Déconnecté' }}</footer>
  </div>
</template>
