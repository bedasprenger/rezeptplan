package com.example.rezeptplan.data.remote

/** Fehler bei der KI-Generierung mit nutzerfreundlicher Meldung (Deutsch). */
sealed class AiGenerationException(
    val userMessage: String,
    cause: Throwable? = null,
) : Exception(userMessage, cause) {

    class MissingApiKey : AiGenerationException(
        "Kein Gemini-API-Schlüssel hinterlegt. Bitte GEMINI_API_KEY in local.properties " +
            "oder als GitHub-Secret setzen und die App neu bauen.",
    )

    class InvalidResponse(details: String, cause: Throwable? = null) : AiGenerationException(
        "Die KI hat keinen gültigen Wochenplan geliefert ($details). Bitte erneut versuchen.",
        cause,
    )

    class Api(code: Int, message: String?, cause: Throwable? = null) : AiGenerationException(
        when (code) {
            400 -> "Die Anfrage wurde von Gemini abgelehnt: ${message.orEmpty()}"
            401, 403 -> "Der Gemini-API-Schlüssel ist ungültig oder hat keinen Zugriff auf dieses Modell."
            404 -> "Das Gemini-Modell ist nicht verfügbar: ${message.orEmpty()}"
            429 -> "Das Gemini-Kontingent ist ausgeschöpft. Bitte später erneut versuchen."
            in 500..599 -> "Gemini ist momentan nicht erreichbar (Fehler $code). Bitte später erneut versuchen."
            else -> "Gemini-Fehler $code: ${message.orEmpty()}"
        },
        cause,
    )

    class Network(cause: Throwable) : AiGenerationException(
        "Keine Verbindung zu Gemini. Bitte Internetverbindung prüfen.",
        cause,
    )

    class NoImage(details: String) : AiGenerationException(
        "Für dieses Rezept konnte kein Bild erzeugt werden ($details).",
    )
}
