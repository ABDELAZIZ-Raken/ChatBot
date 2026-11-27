package org.ldv.chatbot.model.dao

import org.ldv.chatbot.model.entity.Conversation
import org.ldv.chatbot.model.entity.ModeleIA
import org.ldv.chatbot.model.entity.Utilisateur
import org.springframework.data.jpa.repository.JpaRepository

interface ConversationDAO : JpaRepository<Conversation, Long> {

    // Les conversations d'un utilisateur, la plus récente en premier
    fun findAllByUtilisateurOrderByDateDerniereModificationDesc(utilisateur: Utilisateur): List<Conversation>

    // Une conversation seulement si elle appartient à cet utilisateur (protection IDOR)
    fun findByIdAndUtilisateur(id: Long, utilisateur: Utilisateur): Conversation?

    // Utilisé par l'administration
    fun countByModele(modele: ModeleIA): Long fun existsByModele(modele: ModeleIA): Boolean

}