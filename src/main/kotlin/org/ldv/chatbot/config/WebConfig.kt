package org.ldv.chatbot.config

import org.springframework.context.annotation.Configuration
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer
import java.nio.file.Files
import java.nio.file.Paths

@Configuration
class WebConfig : WebMvcConfigurer {

    // Sert les logos envoyés (dossier uploads/logos) à l'adresse /logos/**
    override fun addResourceHandlers(registry: ResourceHandlerRegistry) {
        val dossier = Paths.get("uploads", "logos").toAbsolutePath()
        Files.createDirectories(dossier)

        registry.addResourceHandler("/logos/**")
            .addResourceLocations("file:$dossier/")
    }
}