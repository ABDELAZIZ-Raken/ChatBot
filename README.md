<div align="center">

<img src="src/main/resources/static/img/logo_sinj_tounsi.png" width="130" alt="Logo de Tunis'IA">

# Tunis'IA

**Un chat web où tu choisis ton IA : Mistral ou Gemini.**

Kotlin · Spring Boot · Spring Security · Thymeleaf · MariaDB

</div>

![Une conversation dans Tunis'IA : une question sur les jointures SQL et la réponse mise en forme](docs/images/chat.png)

<p align="center"><sub>Exemple de conversation, avec une réponse de démonstration.</sub></p>

J'ai développé Tunis'IA pendant mon BTS SIO, option SLAM. L'idée : discuter avec plusieurs IA depuis un seul site, retrouver ses conversations, et laisser un administrateur gérer les modèles sans toucher au code.

## Ce que fait l'application

**Côté utilisateur**
- Choisir un modèle d'IA pour chaque conversation
- Retrouver et supprimer ses conversations
- Lire des réponses mises en forme (titres, listes, code)
- Écouter la réponse : elle est lue à voix haute par le navigateur

**Côté administrateur**
- Ajouter, modifier, désactiver ou supprimer un modèle, avec son logo
- Rechercher et filtrer les modèles par fournisseur
- Voir les comptes et supprimer un utilisateur

| Choix du modèle | Administration | Accueil |
|---|---|---|
| ![Fenêtre de choix du modèle](docs/images/choix-du-modele.png) | ![Gestion des modèles d'IA](docs/images/administration.png) | ![Page d'accueil](docs/images/accueil.png) |

## Comment ça marche

```mermaid
flowchart LR
    A[Navigateur] --> B[ChatController]
    B --> C[IAServiceFactory]
    C --> D[MistralService] --> F[API Mistral]
    C --> E[GeminiService] --> G[API Gemini]
    B --> H[(MariaDB)]
```

Chaque fournisseur a son service, et tous respectent la même interface, `IAService`. `IAServiceFactory` choisit le bon selon le modèle de la conversation. Pour ajouter un fournisseur, il suffit donc d'écrire un nouveau service et d'enregistrer le fournisseur en base : le contrôleur ne change pas.

## Ce que j'ai appris

Le plus dur a été de comprendre comment toutes les parties d'une application Spring Boot travaillent ensemble : DTO, DAO, services, JPA. Je les ai comprises en suivant le trajet d'un message :

| Partie | Son rôle | Dans Tunis'IA |
|---|---|---|
| **Contrôleur** | Reçoit la demande du navigateur et choisit la page à afficher | `ChatController` |
| **Entité (JPA)** | Une classe qui correspond à une table de la base | `Message`, `Conversation` |
| **DAO** | Lit et enregistre les entités, sans écrire tout le SQL | `MessageDAO` |
| **Service** | Fait le travail, ici appeler l'API de l'IA | `MistralService` |
| **DTO** | Donne aux données la forme attendue par l'API | `MistralChatRequest` |

## Sécurité

- **Mots de passe** hachés avec BCrypt
- **Pages d'administration** réservées au rôle administrateur
- **Conversations privées** : ouvrir celle de quelqu'un d'autre renvoie une erreur 404
- **Réponses des IA** nettoyées avec DOMPurify avant l'affichage, contre les failles XSS
- **Clés API** dans un fichier ignoré par Git

## Installation

Il te faut **Java 25**, un serveur **MariaDB**, et une clé API [Mistral](https://console.mistral.ai) et [Gemini](https://aistudio.google.com).

1. Récupère le projet :
   ```bash
   git clone https://github.com/ABDELAZIZ-Raken/ChatBot.git
   cd ChatBot
   ```
2. Dans `src/main/resources`, copie `application-copy.properties` en `application.properties`, puis remplis l'accès à la base et tes deux clés API.
3. Lance l'application :
   ```bash
   ./gradlew bootRun
   ```
   Sous Windows : `gradlew.bat bootRun`
4. Ouvre http://localhost:8080. Des comptes de démonstration sont affichés sur la page de connexion.

> [!WARNING]
> Avec la configuration fournie (`ddl-auto=create-drop`), la base est vidée à chaque arrêt. Pour garder tes données, remplace `create-drop` par `update`.

## Pistes d'amélioration

- Envoyer tout l'historique à l'IA : pour l'instant, elle ne reçoit que le dernier message.
- Ajouter l'inscription en ligne : pour l'instant, les comptes sont créés au démarrage.

---

Projet réalisé par [Abdelaziz Raken](https://github.com/ABDELAZIZ-Raken)
