# Progression — Laboratoire « Complément de développement mobile, sécurité et services » (2026-2027)

Source des exigences : `ressources/eno-labo-cplts-prog-reseaux-2026_2027.pdf`
Support de cours : `ressources/SMTP_POP3.pdf`

Légende : `[x]` fait (code écrit et compilé) · `[~]` partiel · `[ ]` à faire

> Note générale : les envois/réceptions mails réels ne sont pas encore testés à l'exécution —
> ils nécessitent la migration SQL et la configuration SMTP (voir « Actions immédiates »).
>
> Choix architectural du projet : **BSPPS est écarté**. La sécurité des échanges repose sur le
> protocole **BSPP inchangé** encapsulé dans une couche TLS qui implémente elle-même le
> chiffrement (SSLSocket/SSLServerSocket en Java ; librairie TCP adaptée en C), et non sur un
> protocole de sécurité dédié. Le client Achat est **unique** : une **case à cocher** permet de
> choisir entre socket TCP (défaut) et SSLSocket. Le code BSPPS existant devra être
> remplacé/retiré.

## Partie 1A — Messagerie électronique (SMTP/POP3/IMAP, Java)

### 1. Mail user agent Java (`Application_Mail_Java`) — module `client_mail/`

- [x] GUI Java de gestion d'e-mail type « mini-outlook » (boîte de réception + composition)
- [x] Envoi et réception d'un mail simple de type texte
- [x] Envoi et réception d'un mail composite avec pièces jointes (ajout, sauvegarde, ouverture)
- [x] Ticket de caisse (.txt) envoyé après chaque achat, intégré au code de l'application :
  - `api_rest` : `CartService.purchase()` (application Vue)
  - `serveurJava` : `AchatService.payer()` — point d'entrée unique du flux d'achat BSPP
    (le futur flux secure BSPP-over-TLS passera par le même service)
- [x] Message de bienvenue / confirmation d'inscription (les deux flux d'inscription)
- [ ] Mails de scénarios : promotions temporaires sur des ouvrages, code de réduction
  d'anniversaire, carton d'invitation pour les sorties d'ouvrages à succès (image)
- [ ] Démontrer au moins **deux types de fichiers attachés différents** (ex. .txt + .jpg/.gif/.pdf)
- [x] Thread de polling pour prevenir de l'arrivée d'un nouveau message
  (défaut 5 min ; minimum 10 s — **à passer à 10 s pour l'évaluation**)
- [x] Traçage d'un message reçu : liste des MTAs (en-têtes `Received`)
- [ ] Captures d'écran du trafic réseau (requêtes SMTP/POP3) pour le dossier
- [ ] Dossier : exemples de réponses obtenues pour ces requêtes dans l'application

### 2. SSL/TLS

- [ ] Client Achat **unique** (`client_achat`) avec une **case à cocher** pour choisir le mode
  de transport : socket TCP normale (défaut) ou `SSLSocket` (TLS) — le protocole **BSPP reste
  strictement identique** dans les deux modes (exigence du sujet : « rien à changer »).
  **BSPPS est écarté** : le code existant (`client_achat_securise`, `ServeurAchatSecurise`,
  classes `BSPPS*`) implémente un protocole différent (chiffrement au niveau protocole) et sera
  remplacé par ce client unique à case à cocher.
- [ ] Côté serveur : port supplémentaire à l'écoute pour les connexions SSL
  (`SSLServerSocket`), avec le **même traitement des requêtes BSPP** que le port normal
  (Plans B1/B2 du sujet)
- [~] Certificats client et serveur signés par un CA personnel (pas auto-signés) —
  `secrets/` contient client/server .p12 et .cer, à vérifier
- [ ] Application Web de mise à jour de la BD en **HTTPS** (port supplémentaire,
  sous-couche SSL/TLS) — `api_rest` + frontend Vue
- [ ] Réflexion rédigée : « Où implémenter ce chiffrement et cette authentification SSL/TLS ? »
- [ ] Captures Wireshark : initialisation SSL/TLS et données chiffrées d'une session

### 3. Option (bonus — pas de perte de point si non réalisé)

- [ ] Second mail user agent en C (`Application_Mail_C`, envoi limité au format RFC 822)

## Partie 2 — Application mobile Android (Kotlin)

- [ ] Application mobile de commande/réservation réutilisant le protocole **BSPP** transporté
  par une couche TLS (BSPPS écarté pour ce projet), avec intégration des certificats
- [ ] Application découpée en **au moins 3 activités**, usage des intents,
  fragments éventuellement
- [ ] Choix de la langue (internationalisation) — **au moins 2 langues**
- [ ] Dossier : exemples de fonctionnement (navigation, mise à jour des fenêtres,
  internationalisation) et explication de l'environnement sécurisé
- [ ] Si le serveur achat est indisponible : serveur basique monoconnexion (Java possible)
  avec affichage du contenu des messages du protocole côté serveur

## Contraintes d'évaluation (rappels du sujet)

- [ ] Chaque étudiant doit pouvoir **expliquer l'intégralité du code** (y compris le code
  généré par IA) et les notions manipulationnées : keystore SSL, structure et traitement
  des multiparts d'un mail, activités mobile, librairies utilisées…
- [ ] Des **modifications du code peuvent être demandées** à l'oral
- [ ] Polling réglé à **10 secondes** le jour de l'évaluation

## Actions immédiates (bloquantes pour les e-mails réels)

- [ ] Appliquer la migration SQL : `api_rest/sql/migration_add_client_email.sql`
  (ajoute la colonne `email` à la table `clients`)
- [ ] Renseigner les clés `smtp.*` dans `api_rest/src/main/resources/application.properties`
  et `serveurJava/src/main/resources/serveur.properties` (actuellement `CHANGE_ME` = envoi désactivé)
- [ ] Tester l'envoi réel : inscription → e-mail de bienvenue ; achat → ticket de caisse (.txt)
