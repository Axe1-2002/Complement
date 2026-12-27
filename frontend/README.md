# Librairie en ligne · Vue 3

Le catalogue et le panier restent visibles ensemble. La connexion et l’inscription s’ouvrent à la demande. Le navigateur communique uniquement avec l’API REST.

## Lancement dans VS Code

1. Lance [BookApiApplication.java](../api_rest/src/main/java/be/hepl/axal/books/BookApiApplication.java) avec **Run**. Vérifie que [le catalogue JSON](http://localhost:8080/api/books) s’affiche.
2. Depuis la racine du dépôt, exécute les commandes suivantes. La première installation utilise les versions du fichier de verrouillage.

   ```bash
   cd frontend
   npm ci
   npm run dev
   ```

3. Ouvre http://localhost:5173. Pour chaque lancement suivant, utilise simplement `npm run dev` dans le dossier du frontend.
4. Si l’API est sur une autre machine, crée `.env.local` dans ce dossier avec `VITE_API_URL=http://adresse:8080/api`, puis redémarre Vite.

La commande `npm run build` vérifie les types TypeScript et génère le site dans `dist`. Pour tester cette version localement, exécute `npm run preview`. Un hébergement avec Vue Router en mode historique doit servir `index.html` lors d’un accès direct aux routes du site.

## Démonstration

- Clique sur **Créer mon compte**, saisis ton nom et ton prénom, puis valide. Note le numéro retourné et clique sur **Se connecter**. Si tu as déjà sélectionné un livre avant de te connecter, **Se connecter et ajouter** confirme aussi son ajout. Pour un compte existant, utilise les trois champs avec la même casse.
- Combine titre, auteur, sujet et prix maximum avec **Rechercher**. Clique sur un en-tête pour trier les résultats. Un double-clic sur une ligne ou **Détails** ouvre la fiche.
- Sélectionne une ligne, règle la quantité et clique sur **Ajouter au panier**. La quantité dans le tableau du panier se modifie directement avec Entrée ou en quittant le champ.
- Compare le stock avant et après ajout, modification, retrait et annulation. **Agrandir le panier** ouvre une vue dédiée. **Valider l’achat** demande confirmation. Sur la base habituelle, la validation enregistre réellement un achat.
- Recharge la page pour vérifier la session. Après déconnexion, le token est révoqué. La déconnexion conserve le panier impayé en base, le bouton **Vider le panier** restitue le stock.

## À expliquer à l’oral

- **Composition API** : les composants utilisent `<script setup lang="ts">`. Les valeurs `ref` pilotent l’affichage, `computed` dérive les lignes triées et le nombre d’articles. `onMounted` charge les données. Un `watch` réactualise le catalogue quand le panier change.
- **Composants** (cours Vue p. 52–54) : [Quantity](src/components/Quantity.vue) reçoit sa valeur par props et émet un événement `change`. [CartPanel](src/components/CartPanel.vue) sert à la fois dans la fenêtre principale et dans la page panier. [Modal](src/components/Modal.vue) gère les détails et les confirmations.
- **Navigation SPA** (cours Vue p. 99–104) : [router.ts](src/router.ts) gère le catalogue, les modes connexion et inscription, la fiche d’un livre et le panier agrandi. Une garde redirige les visiteurs vers la connexion pour la vue panier.
- **DAO et SOLID** : comme dans le cours Vue p. 58 et 93–96, [les interfaces](src/model/dao/access.ts) définissent les opérations par domaine. [main.ts](src/main.ts) construit les DAO et les injecte dans [la gestion partagée du panier et de la session](src/composables/shop.ts). Chaque DAO connaît ses routes. L’accès HTTP commun est regroupé dans [HttpClient](src/model/dao/implementation/HttpClient.ts).
- **HTTP** : le navigateur envoie les filtres par URLSearchParams et les corps en JSON. Le token reste dans sessionStorage pendant la session de l’onglet. Les opérations protégées ajoutent l’en-tête Authorization Bearer. Une réponse 401 protégée efface la session locale, une réponse 204 entraîne une relecture du panier. Le serveur fixe prix, stock et montants.


### Comment relier le code à l’exemple du cours ?

Dans le cours, la liste de tâches utilise `ToDoAccessLayer`. Ici, `createShop` reçoit trois interfaces spécialisées. Par exemple, `CatalogueAccess` expose `load` et `getList` pour la recherche. Les méthodes d’écriture appartiennent à `CartAccess` car un acheteur peut modifier ses articles et ne peut pas modifier le catalogue. Pour remplacer un DAO par une version en mémoire, il suffit d’implémenter son interface puis de changer l’objet fourni dans `main.ts`.

Pour suivre une recherche dans VS Code, ouvre [Catalogue.vue](src/views/Catalogue.vue), puis [CatalogueDAO.ts](src/model/dao/implementation/CatalogueDAO.ts) et [HttpClient.ts](src/model/dao/implementation/HttpClient.ts). La vue construit les critères, le DAO les encode via `URLSearchParams` et le client HTTP commun appelle `fetch`. Après le retour de `load`, la vue récupère la liste avec `getList`. Le numéro de requête évite qu’une ancienne réponse lente remplace une recherche plus récente.
