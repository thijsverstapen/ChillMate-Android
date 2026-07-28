package com.bijthijs.chillmate.wear

import androidx.compose.ui.graphics.Color

/**
 * Tiny watch-side dictionary; the language code rides in the synced state so
 * the watch always matches the phone's in-app language setting.
 */
object WearStrings {

    fun t(text: String, lang: String): String = when (lang) {
        "nl" -> nl[text]
        "es" -> es[text]
        "de" -> de[text]
        "fr" -> fr[text]
        else -> null
    } ?: text

    private val nl = mapOf(
        "Recovery score" to "Herstelscore",
        "steady" to "stabiel",
        "recovering" to "herstellend",
        "gentle pace" to "rustig aan",
        "needs care" to "zorg nodig",
        "day streak" to "dagen streak",
        "PEP window" to "PEP-venster",
        "left" to "over",
        "Timers" to "Timers",
        "No active timers" to "Geen actieve timers",
        "New timer" to "Nieuwe timer",
        "Check-in" to "Check-in",
        "Emergency" to "Noodgeval",
        "Done" to "Klaar",
        "Stop" to "Stop",
        "remaining" to "resterend",
        "Redose check" to "Redoseer-check",
        "Logged more" to "Meer gelogd",
        "Paused or stopped" to "Gepauzeerd of gestopt",
        "How do you feel?" to "Hoe voel je je?",
        "Drank water" to "Water gedronken",
        "Ate something" to "Iets gegeten",
        "Sent to phone" to "Naar telefoon gestuurd",
        "Phone not reachable" to "Telefoon niet bereikbaar",
        "Open ChillMate on your phone to sync" to "Open ChillMate op je telefoon om te synchroniseren",
        "Sync" to "Synchroniseren",
        "typical window" to "typisch venster",
        "Trusted contact" to "Vertrouwd contact",
        "Call from your watch or phone" to "Bel via je horloge of telefoon",
        "Starts a timer on your phone too" to "Start ook een timer op je telefoon",
        "Grounded" to "Geaard", "Okay" to "Oké", "Tender" to "Kwetsbaar",
        "Anxious" to "Angstig", "Low" to "Somber", "Overwhelmed" to "Overweldigd"
    )

    private val es = mapOf(
        "Recovery score" to "Puntuación de recuperación",
        "steady" to "estable",
        "recovering" to "recuperándote",
        "gentle pace" to "ritmo suave",
        "needs care" to "necesita cuidado",
        "day streak" to "días de racha",
        "PEP window" to "Ventana PEP",
        "left" to "restante",
        "Timers" to "Temporizadores",
        "No active timers" to "Sin temporizadores activos",
        "New timer" to "Nuevo temporizador",
        "Check-in" to "Check-in",
        "Emergency" to "Emergencia",
        "Done" to "Listo",
        "Stop" to "Parar",
        "remaining" to "restante",
        "Redose check" to "Control de redosis",
        "Logged more" to "Registré más",
        "Paused or stopped" to "En pausa o paré",
        "How do you feel?" to "¿Cómo te sientes?",
        "Drank water" to "Bebí agua",
        "Ate something" to "Comí algo",
        "Sent to phone" to "Enviado al teléfono",
        "Phone not reachable" to "Teléfono no disponible",
        "Open ChillMate on your phone to sync" to "Abre ChillMate en tu teléfono para sincronizar",
        "Sync" to "Sincronizar",
        "typical window" to "ventana típica",
        "Trusted contact" to "Contacto de confianza",
        "Call from your watch or phone" to "Llama desde tu reloj o teléfono",
        "Starts a timer on your phone too" to "También inicia un temporizador en tu teléfono",
        "Grounded" to "Centrado", "Okay" to "Bien", "Tender" to "Sensible",
        "Anxious" to "Ansioso", "Low" to "Bajo de ánimo", "Overwhelmed" to "Abrumado"
    )

    private val de = mapOf(
        "Recovery score" to "Erholungswert",
        "steady" to "stabil",
        "recovering" to "erholend",
        "gentle pace" to "sanftes Tempo",
        "needs care" to "braucht Fürsorge",
        "day streak" to "Tage-Serie",
        "PEP window" to "PEP-Fenster",
        "left" to "übrig",
        "Timers" to "Timer",
        "No active timers" to "Keine aktiven Timer",
        "New timer" to "Neuer Timer",
        "Check-in" to "Check-in",
        "Emergency" to "Notfall",
        "Done" to "Fertig",
        "Stop" to "Stopp",
        "remaining" to "verbleibend",
        "Redose check" to "Nachdosis-Check",
        "Logged more" to "Mehr geloggt",
        "Paused or stopped" to "Pausiert oder gestoppt",
        "How do you feel?" to "Wie fühlst du dich?",
        "Drank water" to "Wasser getrunken",
        "Ate something" to "Etwas gegessen",
        "Sent to phone" to "An Telefon gesendet",
        "Phone not reachable" to "Telefon nicht erreichbar",
        "Open ChillMate on your phone to sync" to "Öffne ChillMate auf deinem Telefon zum Synchronisieren",
        "Sync" to "Synchronisieren",
        "typical window" to "typisches Fenster",
        "Trusted contact" to "Vertrauensperson",
        "Call from your watch or phone" to "Anruf über Uhr oder Telefon",
        "Starts a timer on your phone too" to "Startet auch einen Timer auf deinem Telefon",
        "Grounded" to "Geerdet", "Okay" to "Okay", "Tender" to "Verletzlich",
        "Anxious" to "Ängstlich", "Low" to "Niedergeschlagen", "Overwhelmed" to "Überfordert"
    )

    private val fr = mapOf(
        "Recovery score" to "Score de récupération",
        "steady" to "stable",
        "recovering" to "en récupération",
        "gentle pace" to "rythme doux",
        "needs care" to "besoin de soin",
        "day streak" to "jours de série",
        "PEP window" to "Fenêtre PEP",
        "left" to "restant",
        "Timers" to "Minuteurs",
        "No active timers" to "Aucun minuteur actif",
        "New timer" to "Nouveau minuteur",
        "Check-in" to "Check-in",
        "Emergency" to "Urgence",
        "Done" to "Terminé",
        "Stop" to "Stop",
        "remaining" to "restant",
        "Redose check" to "Contrôle redose",
        "Logged more" to "J'ai repris",
        "Paused or stopped" to "En pause ou arrêté",
        "How do you feel?" to "Comment te sens-tu ?",
        "Drank water" to "J'ai bu de l'eau",
        "Ate something" to "J'ai mangé",
        "Sent to phone" to "Envoyé au téléphone",
        "Phone not reachable" to "Téléphone injoignable",
        "Open ChillMate on your phone to sync" to "Ouvre ChillMate sur ton téléphone pour synchroniser",
        "Sync" to "Synchroniser",
        "typical window" to "fenêtre typique",
        "Trusted contact" to "Contact de confiance",
        "Call from your watch or phone" to "Appelle depuis ta montre ou ton téléphone",
        "Starts a timer on your phone too" to "Démarre aussi un minuteur sur ton téléphone",
        "Grounded" to "Ancré", "Okay" to "Ça va", "Tender" to "Fragile",
        "Anxious" to "Anxieux", "Low" to "Morose", "Overwhelmed" to "Débordé"
    )
}

/** Mirror of the phone's chill palette, trimmed to what the watch uses. */
object WearColors {
    val primary = Color(0xFF6366F1)
    val secondaryBlue = Color(0xFF60A5FA)
    val mint = Color(0xFF7EE7C7)
    val orange = Color(0xFFFF9500)
    val red = Color(0xFFFF453A)
    val indigo = Color(0xFF5E5CE6)
    val teal = Color(0xFF40C8E0)
    val gray = Color(0xFF98989D)
    val background = Color(0xFF0F1117)
    val surface = Color(0xFF1C1F2B)
    val text = Color.White
    val secondaryText = Color.White.copy(alpha = 0.68f)

    fun forSubstance(name: String): Color = when (name) {
        "Cannabis", "MDMA", "GBL", "Poppers" -> mint
        "Alcohol" -> orange
        "3MMC" -> red
        "Ketamine" -> primary
        "GHB", "Cocaine", "Kamagra" -> secondaryBlue
        "Viagra", "Psychedelics" -> indigo
        "Unknown" -> gray
        else -> teal
    }

    fun forScore(score: Int): Color = when {
        score < 35 -> red
        score < 60 -> orange
        score < 80 -> secondaryBlue
        else -> mint
    }
}
