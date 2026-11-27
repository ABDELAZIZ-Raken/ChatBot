window.addEventListener("load", function () {

    // La page du chat porte l'attribut data-lecture-auto (voir chat.html)
    const page = document.querySelector("main");

    // Lecture demandée par le serveur uniquement
    if (page?.dataset.lectureAuto !== "true") {
        return;
    }

    // Navigateur compatible avec la synthèse vocale ?
    if (!("speechSynthesis" in window)) {
        return;
    }

    // Messages de l'assistant
    const messages = document.querySelectorAll(".message-assistant");
    if (messages.length === 0) {
        return;
    }

    // Dernier message de l'assistant
    const dernierMessage = messages[messages.length - 1];

    // innerText = texte affiché, sans les balises créées par le Markdown
    const lecture = new SpeechSynthesisUtterance(dernierMessage.innerText);
    lecture.lang = "fr-FR";
    lecture.rate = 1;

    // On arrête une éventuelle lecture précédente puis on lance la nouvelle
    window.speechSynthesis.cancel();
    window.speechSynthesis.speak(lecture);
});