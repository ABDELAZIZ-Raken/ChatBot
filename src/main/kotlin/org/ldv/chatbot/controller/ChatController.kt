package org.ldv.chatbot.controller

import org.ldv.chatbot.model.dao.ConversationDAO
import org.ldv.chatbot.model.dao.MessageDAO
import org.ldv.chatbot.model.dao.ModeleIADAO
import org.ldv.chatbot.model.dao.UtilisateurDAO
import org.ldv.chatbot.model.entity.Conversation
import org.ldv.chatbot.model.entity.Message
import org.ldv.chatbot.model.entity.TypeMessage
import org.ldv.chatbot.model.entity.Utilisateur
import org.ldv.chatbot.service.IAServiceFactory
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.security.core.Authentication
import org.springframework.security.core.userdetails.UsernameNotFoundException
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.servlet.mvc.support.RedirectAttributes
import java.time.LocalDateTime

@Controller
class ChatController(
    private val conversationDAO: ConversationDAO,
    private val messageDAO: MessageDAO,
    private val modeleIADAO: ModeleIADAO,
    private val iaServiceFactory: IAServiceFactory,
    private val utilisateurDAO: UtilisateurDAO
) {

    private val logger = LoggerFactory.getLogger(ChatController::class.java)

    // Titre donné quand l'élève n'en saisit pas : il est remplacé par son 1er message
    private val titreParDefaut = "Nouvelle conversation"

    // Retrouve l'utilisateur connecté à partir de l'objet Authentication de Spring Security
    private fun getUtilisateurConnecte(authentication: Authentication): Utilisateur {
        return utilisateurDAO.findByEmailIgnoreCase(authentication.name)
            ?: throw UsernameNotFoundException("Utilisateur introuvable")
    }

    // Retrouve une conversation QUI APPARTIENT à l'utilisateur, sinon erreur 404 (protection IDOR)
    private fun getConversationDe(id: Long, utilisateur: Utilisateur): Conversation {
        return conversationDAO.findByIdAndUtilisateur(id, utilisateur)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Conversation introuvable")
    }

    // ----- Afficher le chat -----

    @GetMapping("/chat")
    fun chat(
        @RequestParam(required = false) id: Long?,
        model: Model,
        authentication: Authentication
    ): String {
        val utilisateur = getUtilisateurConnecte(authentication)
        model.addAttribute("utilisateur", utilisateur)

        // Uniquement les conversations de l'utilisateur connecté
        val conversations =
            conversationDAO.findAllByUtilisateurOrderByDateDerniereModificationDesc(utilisateur)

        // Conversation choisie dans l'URL (/chat?id=2), sinon la plus récente
        val courante = conversations.firstOrNull { it.id == id } ?: conversations.firstOrNull()

        model.addAttribute("page", "chat")
        model.addAttribute("conversations", conversations)
        model.addAttribute("courante", courante)
        model.addAttribute("modeles", modeleIADAO.findByActifTrue())
        return "utilisateur/chat"
    }

    // ----- Créer une conversation -----

    @PostMapping("/chat/nouvelle")
    fun nouvelleConversation(
        @RequestParam modeleId: Long,
        @RequestParam(defaultValue = "") titre: String,
        authentication: Authentication
    ): String {
        val utilisateur = getUtilisateurConnecte(authentication)

        // Le modèle doit exister et être actif
        val modele = modeleIADAO.findById(modeleId).orElse(null)
        if (modele == null || !modele.actif) return "redirect:/chat"

        val maintenant = LocalDateTime.now()
        val conversation = conversationDAO.save(
            Conversation(
                titre = titre.trim().ifEmpty { titreParDefaut },
                dateCreation = maintenant,
                dateDerniereModification = maintenant,
                modele = modele,
                utilisateur = utilisateur   // le propriétaire vient de la session, jamais du formulaire
            )
        )
        return "redirect:/chat?id=${conversation.id}"
    }

    // ----- Envoyer un message -----

    @PostMapping("/chat/{id}/message")
    fun envoyerMessage(
        @PathVariable id: Long,
        @RequestParam(defaultValue = "") texte: String,
        authentication: Authentication,
        redirectAttributes: RedirectAttributes
    ): String {
        val utilisateur = getUtilisateurConnecte(authentication)
        val conversation = getConversationDe(id, utilisateur)

        // Un modèle désactivé par l'administrateur ne répond plus, même dans une conversation existante
        if (!conversation.modele.actif) {
            redirectAttributes.addFlashAttribute(
                "erreur",
                "Ce modèle a été désactivé par l'administrateur : créez une nouvelle conversation avec un autre modèle."
            )
            return "redirect:/chat?id=$id"
        }

        val prompt = texte.trim()
        if (prompt.isEmpty()) return "redirect:/chat?id=$id"

        // Sans titre saisi, le titre vient du premier message (40 caractères)
        if (conversation.titre == titreParDefaut && conversation.messages.isEmpty()) {
            conversation.titre = prompt.take(40)
        }

        // 1. On enregistre le message de l'élève
        messageDAO.save(
            Message(
                contenu = prompt,
                dateCreation = LocalDateTime.now(),
                typeMessage = TypeMessage.UTILISATEUR,
                conversation = conversation
            )
        )

        // 2. On interroge l'IA du modèle de la conversation
        var reponseReussie = true
        val reponse = try {
            iaServiceFactory
                .getService(conversation.modele)
                .envoyerPrompt(prompt, conversation.modele)
        } catch (e: Exception) {
            logger.error("Erreur lors de l'appel à l'IA", e)
            reponseReussie = false
            "Désolé, le modèle n'a pas pu répondre pour le moment."
        }

        // 3. On enregistre la réponse
        messageDAO.save(
            Message(
                contenu = reponse,
                dateCreation = LocalDateTime.now(),
                typeMessage = TypeMessage.ASSISTANT,
                conversation = conversation
            )
        )

        // 4. La conversation remonte en haut de la liste
        conversation.dateDerniereModification = LocalDateTime.now()
        conversationDAO.save(conversation)

        // 5. Lecture vocale de la réponse : valable pour la page suivante seulement,
        //    et uniquement si l'IA a vraiment répondu
        if (reponseReussie) {
            redirectAttributes.addFlashAttribute("lectureAuto", true)
        }

        return "redirect:/chat?id=$id"
    }

    // ----- Supprimer une conversation -----

    @PostMapping("/chat/{id}/supprimer")
    fun supprimerConversation(
        @PathVariable id: Long,
        authentication: Authentication
    ): String {
        val utilisateur = getUtilisateurConnecte(authentication)
        val conversation = getConversationDe(id, utilisateur)   // 404 si ce n'est pas la sienne
        conversationDAO.delete(conversation)                    // ses messages sont supprimés avec elle
        return "redirect:/chat"
    }
}