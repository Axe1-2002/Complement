# Librairie DACSC · API REST et fiche de révision

Le [sujet du labo](../LaboDACSC_2026-2027_V1.2.pdf) décrit le schéma p. 4, les fonctionnalités p. 11–13 et la communication avec Vue p. 14. Le [cours 7](../7_ApiRestEnCouches_V3.17.pdf) présente l'architecture p. 2–13, les couches p. 18–69, le pool p. 78–85 et l'authentification p. 86–112.

## Lancer depuis VS Code

Ouvre le dossier du projet. Dans le terminal, place-toi dans `api_rest`. Il faut un JDK 17 ou supérieur, Maven et MySQL.

1. Vérifie `src/main/resources/application.properties` (URL JDBC, utilisateur, mot de passe, port HTTP et tailles des pools). Le modèle est [application.properties.example](src/main/resources/application.properties.example). Si le fichier local manque, copie le modèle et renseigne les valeurs.
2. Pour une démonstration isolée, importe [demo.sql](sql/demo.sql) une seule fois dans une base **vide** et configure l'URL JDBC pour cette base. Exemple avec un compte MySQL autorisé à créer une base et ses tables, en remplaçant `mon_compte` par son nom.

   ```bash
   mysql -u mon_compte -p -e 'CREATE DATABASE books_demo CHARACTER SET utf8mb4'
   mysql -u mon_compte -p books_demo < sql/demo.sql
   ```

3. Lance le main de [BookApiApplication.java](src/main/java/be/hepl/axal/books/BookApiApplication.java) avec **Run** dans VS Code. Tu peux aussi exécuter ces commandes Linux depuis `api_rest`.

   ```bash
   mvn compile org.apache.maven.plugins:maven-dependency-plugin:3.8.1:build-classpath -Dmdep.outputFile=target/classpath.txt
   java -cp "target/classes:$(cat target/classpath.txt)" be.hepl.axal.books.BookApiApplication
   ```

4. Ouvre [le catalogue](http://localhost:8080/api/books). Pour arrêter le processus lancé dans le terminal, utilise Ctrl+C.

## Les 13 routes à démontrer

Les exemples prennent `http://localhost:8080` comme base. Les corps de requête sont au format JSON avec `Content-Type: application/json`. La déconnexion et les six routes du panier exigent `Authorization: Bearer <token>`.

| Méthode et route | Corps ou paramètres | Réponse si succès |
| --- | --- | --- |
| POST /api/auth/register | `{"lastName":"Martin","firstName":"Léa","email":"lea.martin@example.com"}` | 201, par exemple `{"clientId":1}` |
| POST /api/auth/login | `{"lastName":"Martin","firstName":"Léa","clientId":1}` | 200, objet contenant `token` |
| POST /api/auth/logout | Token courant | 204 |
| GET /api/books | Filtres facultatifs `title`, `authorId`, `subjectId`, `maxPrice` | 200, liste des livres en stock |
| GET /api/books/{id} | Identifiant du livre | 200, détail incluant auteur et sujet, même si le stock est nul |
| GET /api/authors | — | 200, liste |
| GET /api/subjects | — | 200, liste |
| GET /api/cart | — | 200, panier courant ou `{"amount":0,"items":[]}` |
| POST /api/cart/items | `{"bookId":1,"quantity":2}` | 204, ajoute deux exemplaires |
| PUT /api/cart/items/{bookId} | `{"quantity":3}` | 204, fixe le total à trois |
| DELETE /api/cart/items/{bookId} | — | 204, retire la ligne entière |
| DELETE /api/cart | — | 204, restitue tout le stock réservé et supprime le panier actif |
| POST /api/cart/purchase | — | 204, marque le panier payé |

Exemple de recherche combinée avec les données de démonstration, `GET /api/books?title=Java&authorId=2&subjectId=2&maxPrice=25`. Les critères se cumulent. Le prix plafond est inclus. Un résultat vide donne 200 et `[]`.

Une réponse 204 a un corps vide. Dans Vue, attends la réussite de la modification puis relis le panier par GET. Une réponse d'erreur contient par exemple `{"status":409,"error":"Stock insuffisant"}`.

## Envoi des e-mails (SMTP)

L'API envoie des e-mails en **best-effort** via Jakarta Mail : un e-mail de bienvenue à l'inscription (`POST /api/auth/register`) et un ticket de caisse en pièce jointe `.txt` (`ticket-caisse-<numéro>.txt`) après un achat (`POST /api/cart/purchase`). Ces envois ne font jamais échouer les requêtes : si le SMTP est indisponible ou non configuré, l'inscription et l'achat réussissent quand même (l'erreur est journalisée).

La configuration se fait dans `application.properties` avec les clés `smtp.*` (modèle : [application.properties.example](src/main/resources/application.properties.example)) :

| Clé | Défaut | Rôle |
| --- | --- | --- |
| `smtp.host` | — | Serveur SMTP. Absent, vide ou `CHANGE_ME` = envoi désactivé |
| `smtp.port` | `587` | Port SMTP |
| `smtp.user` | — | Utilisateur SMTP (authentification active s'il est renseigné) |
| `smtp.password` | — | Mot de passe SMTP |
| `smtp.from` | `smtp.user` | Adresse d'expéditeur |
| `smtp.starttls` | `true` | Active STARTTLS |

L'adresse e-mail est obligatoire à l'inscription (colonne `clients.email`). Les clients legacy sans e-mail sont ignorés : le serveur journalise et passe au suivant. Pour une base existante, applique [sql/migration_add_client_email.sql](sql/migration_add_client_email.sql).

## Démonstration Postman

Importe [la collection](Librairie.postman_collection.json) et lance **Run collection** dans l'ordre, une itération, avec une base de test. Vérifie la variable `baseUrl` et les éventuelles variables d'environnement Postman qui pourraient la remplacer. Le scénario sélectionne un livre avec au moins trois exemplaires disponibles. **Chaque exécution crée deux clients et achète un exemplaire.**

La collection contient 52 requêtes et 94 assertions. Elle vérifie les six opérations du panier sans token, l’absence de panier créé après le refus d’un premier ajout, le refus de modifier une ligne absente et le refus d’un second paiement.

Le scénario mémorise les identifiants générés et les tokens. Il vérifie notamment les filtres, le refus d'une quantité nulle, l'isolation des clients, le rejet d'un dépassement de stock, la restitution après suppression et annulation, puis la révocation du token. Pour suivre l'état intermédiaire, exécute les requêtes une à une dans l'ordre et relance ces lectures MySQL.

```sql
SELECT id, title, stock_quantity, price FROM books ORDER BY id;
SELECT id, client_id, amount, payed FROM caddies ORDER BY id DESC;
SELECT caddy_id, book_id, quantity FROM caddy_items ORDER BY caddy_id DESC;
```

Avec une base de démonstration neuve, le premier livre vaut 12,95 €. Son stock suit 20 → 19 → 18 → 17 → 20 → 18 → 20 → 19. La tentative de dépassement échoue sans changer les 18 exemplaires restants. Après paiement, la ligne achetée est conservée et `payed = 1`. Le GET du panier courant renvoie une liste vide.

## Fiche pour l'oral

### Comment le serveur démarre-t-il ?

[ApiServer.start](src/main/java/be/hepl/axal/books/api/ApiServer.java) crée la base de connexions, un gestionnaire de tokens partagé et les objets de chaque couche. Chaque constructeur reçoit ses dépendances. C'est l'injection de dépendances manuelle. Le JDK fournit `HttpServer`, Gson traduit le JSON et Connector/J relie JDBC à MySQL.

Le pool HTTP limite les traitements simultanés. Le pool JDBC limite les connexions physiques. Avec dix threads HTTP et cinq connexions, cinq requêtes peuvent travailler en base simultanément. Les autres peuvent attendre dans `getConnection()`. Le pool utilise `synchronized`, `wait()` et `notify()`. Le bloc `finally` rend la connexion même après un retour ou une exception. Le bloc `try (...)` ferme automatiquement le statement et le résultat.

### Comment expliquer une requête de bout en bout ?

Prends `PUT /api/cart/items/1` avec `{"quantity":3}` alors que le panier contient deux exemplaires.

1. [ApiRouter](src/main/java/be/hepl/axal/books/router/ApiRouter.java) traite les prévols OPTIONS et traduit les exceptions. [CartRouter](src/main/java/be/hepl/axal/books/router/CartRouter.java) reconnaît PUT et lit le numéro de livre dans le chemin. Il demande au contrôleur d'authentification d'identifier le client via le token.
2. [CartController](src/main/java/be/hepl/axal/books/controller/CartController.java) reçoit un `HttpExchange`, lit le corps avec Gson et construit un `UpdateCartItemRequest`.
3. [CartService](src/main/java/be/hepl/axal/books/service/CartService.java) valide la quantité et appelle le contrat `CartRepository`. Un service dépend d'une interface. Seul l'assemblage choisit l'implémentation concrète. C'est l'inversion des dépendances de SOLID. La séparation des rôles illustre la responsabilité unique.
4. [JdbcCartRepository](src/main/java/be/hepl/axal/books/repository/jdbc/JdbcCartRepository.java) emprunte une connexion, démarre une transaction et verrouille le client puis la ligne du panier. Le calcul `3 - 2 = 1` donne un exemplaire supplémentaire à réserver. Le montant est recalculé en base et le commit valide l'ensemble.
5. Le contrôleur renvoie 204. Si le stock est insuffisant, le repository annule la transaction et retourne `ItemResult.INSUFFICIENT_STOCK`. Le service lève une `ConflictException` et le routeur renvoie 409. Dans les deux cas, la connexion revient au pool après restauration du mode auto-commit.

### Pourquoi renvoyer un résultat au service ?

Dans le cours 7 (p. 39–42), le service interprète le résultat de la suppression d’une voiture. Ici, un booléen suffit pour `purchase` car le paiement est accepté ou refusé faute de panier actif non vide. Pour modifier une ligne, [CartRepository](src/main/java/be/hepl/axal/books/repository/CartRepository.java) distingue plusieurs résultats avec `ItemResult`. Un livre absent du catalogue et un article absent du panier donnent deux messages différents en 404. Un manque de stock donne 409. Une erreur SQL imprévue remonte en 500.

La transaction suit le cours JDBC (p. 4 et 18). La vérification du stock et sa diminution se font dans un même `UPDATE` préparé. Une lecture séparée dans le service laisserait le temps à un autre client de prendre le dernier exemplaire.

### Pourquoi les opérations restent-elles cohérentes ?

- **Deux premiers ajouts simultanés** — le verrou `SELECT ... FOR UPDATE` sur le client existe même avant la création du panier. Les opérations du même client attendent leur tour.
- **Deux clients veulent le dernier livre** — la condition `stock_quantity >= ?` fait partie de la mise à jour du stock. Le nombre de lignes modifiées permet de détecter un refus. Le dernier exemplaire ne peut être réservé qu'une fois.
- **Ajout, retrait et paiement** — POST incrémente, PUT remplace, DELETE restitue. Le paiement conserve la réservation déjà déduite. Un second achat sans panier actif renvoie 409.
- **Montants** — `BigDecimal` et SQL `DECIMAL` conservent les valeurs décimales. Le serveur lit les prix depuis MySQL. `COALESCE(SUM(...), 0)` donne zéro quand la dernière ligne est retirée.
- **Échec partiel** — toutes les écritures d'une même opération partagent la connexion et la transaction InnoDB. Par exemple, un ajout impossible annule également la création éventuelle du panier.

### Quels objets manipule-t-on ?

- Une **entité** représente une donnée métier. Le livre contient ses objets `Author` et `Subject`. [JdbcBookRepository](src/main/java/be/hepl/axal/books/repository/jdbc/JdbcBookRepository.java) transforme les lignes jointes avec `mapBook`. Les alias SQL distinguent les trois identifiants.
- Un **DTO** définit les données d'un échange. Le client transmet un livre et une quantité pour l'ajout. La réponse du panier expose les titres, prix, quantités et sous-totaux.
- `Optional.empty()` exprime l'absence de résultat. Un livre inconnu produit 404. L'absence de panier produit 200 avec un panier vide.
- Une **requête préparée** lie chaque valeur à un `?`. Les positions JDBC commencent à 1. Les filtres ajoutent seulement des fragments SQL prédéfinis. Le texte saisi reste une valeur liée.
- Une date SQL peut être absente. Le repository vérifie ce cas avant `toLocalDate()`. [Json](src/main/java/be/hepl/axal/books/util/Json.java) sérialise les dates présentes au format ISO, par exemple `1802-02-26`.

### Comment sont gérés l'identité et les erreurs ?

[AuthService](src/main/java/be/hepl/axal/books/service/AuthService.java) compare l'identifiant et les deux noms après suppression des espaces aux extrémités, en respectant la casse. Le numéro de client sert de mot de passe conformément au labo. [TokenManager](src/main/java/be/hepl/axal/books/auth/TokenManager.java) associe un UUID au client dans une table en mémoire protégée par synchronisation. Chaque requête protégée présente son token. Logout révoque le token présenté. Un redémarrage invalide tous les tokens. Le panier reste en base et peut être retrouvé après reconnexion.

Le navigateur peut envoyer OPTIONS avant un appel entre ports différents. [HttpUtils](src/main/java/be/hepl/axal/books/util/HttpUtils.java) autorise les méthodes utilisées et les en-têtes Content-Type et Authorization. Le prévol se traite avant l'authentification. La requête réelle du panier exige toujours un token.

| Code | Exemple à donner à l'oral |
| --- | --- |
| 200 / 201 / 204 | Lecture réussie, client créé, opération réussie sans corps |
| 400 | JSON invalide, quantité nulle, prix maximum négatif |
| 401 | Identifiants incorrects ou token manquant, invalide ou révoqué |
| 404 | Livre, article du panier ou route introuvable |
| 405 | Méthode interdite sur une route connue |
| 409 | Stock insuffisant ou achat d'un panier vide |
| 500 | Erreur interne, par exemple une panne SQL |
