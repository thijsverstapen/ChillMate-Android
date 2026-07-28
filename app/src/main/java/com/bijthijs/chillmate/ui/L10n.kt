package com.bijthijs.chillmate.ui

import androidx.compose.runtime.mutableStateOf

/**
 * Lightweight in-app localization for the UI chrome (titles, subtitles, sections,
 * buttons, tab labels). Applied centrally in ScreenScaffold/SectionTitle/PrimaryButton
 * and the tab bar, so screens keep plain English source strings.
 *
 * Storage keys and logged data stay English raw values, exactly like the iOS app.
 * Long-form informational content (drug info, legal text) is not yet translated.
 */
object L10n {
    /** "en" or "nl"; set from prefs at the root of the UI. */
    val language = mutableStateOf("en")

    fun t(text: String): String = translate(text, language.value)

    /** Translate a %-placeholder template, then format it (for interpolated strings). */
    fun tf(template: String, vararg args: Any?): String =
        String.format(t(template), *args)

    /** Same, off the UI thread with an explicit language (workers). */
    fun translatef(template: String, lang: String, vararg args: Any?): String =
        String.format(translate(template, lang), *args)

    /** Plain lookup usable off the UI thread (workers pass the pref value). */
    fun translate(text: String, lang: String): String {
        val table = when (lang) {
            "nl" -> nl
            "es" -> es
            "de" -> de
            "fr" -> fr
            else -> return text
        }
        return table[text] ?: text
    }

    private val nl = mapOf(
        // Tabs
        "Home" to "Home",
        "Calendar" to "Kalender",
        "Route" to "Route",
        "Journal" to "Dagboek",
        "More" to "Meer",
        // Common
        "Settings" to "Instellingen",
        "Save" to "Opslaan",
        "Cancel" to "Annuleren",
        "Delete" to "Verwijderen",
        "Back" to "Terug",
        "Unlock" to "Ontgrendelen",
        "Retry" to "Opnieuw",
        // Screen titles & subtitles
        "Log a night" to "Nacht loggen",
        "Private reflection, not judgement." to "Privéreflectie, geen oordeel.",
        "Your months at a glance." to "Je maanden in één oogopslag.",
        "Gentle questions, honest answers." to "Zachte vragen, eerlijke antwoorden.",
        "Safe route home" to "Veilig naar huis",
        "Get home without decisions." to "Thuiskomen zonder beslissingen.",
        "Care tools" to "Zorgtools",
        "Support before, during, and after." to "Steun vóór, tijdens en na.",
        "Drug timers" to "Drugstimers",
        "Timers run in-app only — no background tracking." to "Timers lopen alleen in de app — geen tracking op de achtergrond.",
        "Drug info" to "Drugsinfo",
        "Neutral facts, Dutch sources." to "Neutrale feiten, Nederlandse bronnen.",
        "Combination risk" to "Combirisico",
        "Check a mix before it happens." to "Check een mix voordat het gebeurt.",
        "STI tests" to "Soa-testen",
        "Regular testing is self-care, not suspicion." to "Regelmatig testen is zelfzorg, geen wantrouwen.",
        "Aftercare" to "Nazorg",
        "The day after deserves care too." to "De dag erna verdient ook zorg.",
        "Emergency" to "Noodgeval",
        "When it stops being a night out." to "Als het geen avondje uit meer is.",
        "Panic support" to "Panieksteun",
        "You're not in danger from a feeling." to "Een gevoel is geen gevaar.",
        "Safer session plan" to "Veiliger sessieplan",
        "Decisions made sober are the best ones." to "Nuchtere beslissingen zijn de beste.",
        "Safety autopilot" to "Veiligheids-autopilot",
        "A calm place to see what might help next." to "Rustig zien wat nu kan helpen.",
        "Boundaries" to "Grenzen",
        "Recovery mode" to "Herstelmodus",
        "Craving delay" to "Cravingpauze",
        "A 10 minute pause before deciding." to "10 minuten pauze voor je beslist.",
        "Private insights" to "Privé-inzichten",
        "Weekly reflection" to "Wekelijkse reflectie",
        "Helper summary" to "Hulpverlener-samenvatting",
        "Checking info" to "Testinfo",
        "Emergency card" to "Noodkaart",
        "Support" to "Ondersteuning",
        "Privacy" to "Privacy",
        "Security check" to "Beveiligingscheck",
        "Privacy timeline" to "Privacytijdlijn",
        "Recently deleted" to "Onlangs verwijderd",
        "Privacy Policy" to "Privacybeleid",
        "Terms" to "Voorwaarden",
        "Feedback" to "Feedback",
        "Support the developer" to "Steun de ontwikkelaar",
        "Encrypted backup" to "Versleutelde back-up",
        "Edit profile" to "Profiel bewerken",
        "Welcome to ChillMate" to "Welkom bij ChillMate",
        "Your data, your rules." to "Jouw data, jouw regels.",
        "Everything you log stays on this phone." to "Alles wat je logt blijft op deze telefoon.",
        // Sections
        "During" to "Tijdens",
        "Before" to "Vooraf",
        "After" to "Na afloop",
        "Understand" to "Begrijpen",
        "Support & privacy" to "Steun & privacy",
        "App" to "App",
        "Sleep" to "Slaap",
        "Details" to "Details",
        "Sex" to "Seks",
        "Memory check" to "Geheugencheck",
        "When?" to "Wanneer?",
        "Where?" to "Waar?",
        "What was involved?" to "Wat was erbij?",
        "Injected anything?" to "Iets geïnjecteerd?",
        "What set the night off?" to "Waar begon de avond mee?",
        "What was going on?" to "Wat speelde er?",
        "Active timers" to "Actieve timers",
        "Recent entries" to "Recente logs",
        "Start a timer" to "Timer starten",
        "Running" to "Loopt",
        "Finished" to "Afgelopen",
        "History" to "Geschiedenis",
        "Profile" to "Profiel",
        "Privacy & lock" to "Privacy & vergrendeling",
        "About" to "Over",
        "Data" to "Data",
        "Notifications" to "Meldingen",
        "Appearance" to "Weergave",
        "Language" to "Taal",
        "Body" to "Lichaam",
        "Limits" to "Grenzen",
        "Safety net" to "Vangnet",
        "Pack" to "Inpakken",
        "Together" to "Samen",
        "Do next" to "Nu doen",
        "More support" to "Meer steun",
        "Basics" to "Basis",
        "Mood" to "Stemming",
        "Result" to "Resultaat",
        "Earlier checks" to "Eerdere checks",
        "Earlier plans" to "Eerdere plannen",
        "Past reflections" to "Eerdere reflecties",
        "Gentle prompts" to "Zachte vragen",
        "Your baseline" to "Jouw basislijn",
        "Common triggers" to "Vaak voorkomende triggers",
        // Buttons
        "Save night" to "Nacht opslaan",
        "Save plan" to "Plan opslaan",
        "Save test" to "Test opslaan",
        "Save profile" to "Profiel opslaan",
        "Save reflection" to "Reflectie opslaan",
        "Save this check" to "Check opslaan",
        "New reflection" to "Nieuwe reflectie",
        "Log a test" to "Test loggen",
        "Log night" to "Nacht loggen",
        "Log this night" to "Deze nacht loggen",
        "Start timer" to "Timer starten",
        "Call 112" to "Bel 112",
        "Call trusted contact" to "Bel vertrouwenspersoon",
        "Walking route home" to "Wandelroute naar huis",
        "Public transport home" to "Met OV naar huis",
        "Delete all data" to "Alle data verwijderen",
        "Complete aftercare" to "Nazorg afronden",
        "Start 10 min pause" to "Start 10 min pauze",
        "Restart pause" to "Pauze herstarten",
        "Open check-in" to "Check-in openen",
        "Start 10-minute craving delay" to "Start 10 minuten cravingpauze",
        "Start using ChillMate" to "Begin met ChillMate",
        "Add medication" to "Medicatie toevoegen",
        "Use my saved medication" to "Gebruik mijn opgeslagen medicatie",
        "Share private summary" to "Deel privésamenvatting",
        "Send via email" to "Verstuur via e-mail",
        "Export encrypted backup" to "Versleutelde back-up exporteren",
        "Restore from backup" to "Back-up terugzetten",
        "Clear this list" to "Lijst wissen",
        "Write it down in the journal" to "Schrijf het op in het dagboek",
        "Helper summary for a professional" to "Samenvatting voor een hulpverlener",
        "Drug-checking info" to "Drugs-testinfo",
        // Onboarding & misc buttons
        "Next" to "Volgende",
        "Full timeline" to "Volledige tijdlijn",
        "Update results" to "Resultaten bijwerken",
        "Save results" to "Resultaten opslaan",
        "Save changes" to "Wijzigingen opslaan",
        "Edit night" to "Nacht bewerken",
        "Choose backup file" to "Back-upbestand kiezen",
        "Restore automatic snapshot" to "Automatische snapshot terugzetten",
        "Text my location to trusted contact" to "Stuur mijn locatie naar vertrouwenspersoon",
        "Add medication" to "Medicatie toevoegen",
        // Log modes
        "I used" to "Ik heb gebruikt",
        "I didn't use" to "Ik heb niet gebruikt",
        // Triggers
        "Horny" to "Geil", "Lonely" to "Eenzaam", "Invited" to "Uitgenodigd",
        "App date" to "App-date", "Party" to "Feest", "Stress" to "Stress",
        "Impulsive" to "Impulsief", "Planned" to "Gepland", "Depressed" to "Somber",
        "Numb" to "Verdoofd", "Anxious" to "Angstig", "Grief" to "Rouw",
        "Trauma" to "Trauma", "Heartbreak" to "Liefdesverdriet", "Celebration" to "Viering",
        "Social pressure" to "Sociale druk", "Boredom" to "Verveling",
        // Change reasons
        "Breakup" to "Relatiebreuk", "Work pressure" to "Werkdruk", "Loneliness" to "Eenzaamheid",
        "Money" to "Geld", "Housing" to "Huisvesting", "Conflict" to "Conflict",
        "Depression" to "Depressie", "Anxiety" to "Angst", "Bereavement" to "Verlies",
        "Relationship" to "Relatie", "Health" to "Gezondheid", "Medication change" to "Medicatiewijziging",
        // Moods & symptoms
        "Grounded" to "Geaard", "Okay" to "Oké", "Tender" to "Kwetsbaar",
        "Low" to "Laag", "Overwhelmed" to "Overweldigd", "Exhausted" to "Uitgeput",
        "Overstimulated" to "Overprikkeld", "Shaky" to "Trillerig", "Dissociated" to "Gedissocieerd",
        // Routes & results
        "Nasal" to "Nasaal", "Injection" to "Injectie", "Oral" to "Oraal", "Inhaled" to "Gerookt",
        "Pending" to "In afwachting", "Negative" to "Negatief", "Positive" to "Positief",
        "Inconclusive" to "Onduidelijk",
        // Profile enums
        "Prefer not to say" to "Zeg ik liever niet", "Male" to "Man", "Female" to "Vrouw",
        "Non-binary" to "Non-binair", "Other" to "Anders", "Gay" to "Homo",
        "Bisexual" to "Biseksueel", "Straight" to "Hetero", "Queer" to "Queer",
        "Questioning" to "Zoekend", "Top" to "Top", "Versatile" to "Versatile",
        "Bottom" to "Bottom", "Side" to "Side", "Not applicable" to "Niet van toepassing",
        "Daily" to "Dagelijks", "Around sex" to "Rond seks",
        // Timing / misc chips
        "Same session" to "Zelfde sessie", "Within 6 h" to "Binnen 6 u", "Within 24 h" to "Binnen 24 u",
        "English" to "English", "Nederlands" to "Nederlands",
        "Gentle" to "Zacht", "Direct" to "Direct", "Minimal" to "Minimaal",
        "Adaptive" to "Adaptief", "Dusk" to "Schemering", "Sunrise" to "Zonsopgang",
        "Liquid purple" to "Vloeibaar paars", "Mint glass" to "Mintglas",
        "Unknown" to "Onbekend",
        // Notifications
        "Private check-in" to "Privé check-in",
        "Add sleep, reflection notes, or a skipped night when you are ready." to
            "Voeg slaap, reflectienotities of een overgeslagen nacht toe wanneer je er klaar voor bent.",
        "Maybe add a private log?" to "Misschien een privélog toevoegen?",
        "If there was a night out, a skipped night, sleep, or an aftercare moment, you can add it when you feel ready." to
            "Als er een avond uit, een overgeslagen nacht, slaap of een nazorgmoment was, kun je het toevoegen wanneer je er klaar voor bent.",
        "Gentle aftercare check-in" to "Zachte nazorg check-in",
        "How did you sleep, and how do you feel about last night?" to
            "Hoe heb je geslapen, en hoe voel je je over afgelopen nacht?",
        "48-hour check-in" to "48-uurs check-in",
        "It's been two days since your last night out. How are you really feeling: sleep, mood, energy?" to
            "Het is twee dagen geleden. Hoe voel je je echt: slaap, stemming, energie?",
        "STI results check" to "Soa-uitslagcheck",
        "If your results are in, add oral, genital, and anal results to ChillMate." to
            "Als je uitslagen binnen zijn, voeg dan orale, genitale en anale resultaten toe in ChillMate.",
        "Your week in ChillMate" to "Jouw week in ChillMate",
        "Something may have changed" to "Er is misschien iets veranderd",
        "Log now" to "Nu loggen",
        "Remind me in 1 h" to "Herinner me over 1 uur",
        "Add sleep, reflection notes, or a skipped night now if you can." to
            "Voeg nu slaap, reflectienotities of een overgeslagen nacht toe als het lukt.",
        // Drug info summaries (Substance.informationSummary)
        "Can affect memory, coordination, anxiety, and sleep. Effects vary strongly by route and strength." to
            "Kan geheugen, coördinatie, angst en slaap beïnvloeden. Effecten verschillen sterk per manier van gebruik en sterkte.",
        "Can lower boundaries and coordination. Mixing with sedatives, GHB/GBL, or other depressants can be dangerous." to
            "Kan grenzen en coördinatie verlagen. Mengen met kalmeringsmiddelen, GHB/GBL of andere verdovende middelen kan gevaarlijk zijn.",
        "Stimulant/empathogen effects can include warmth, jaw tension, overheating, and a next-day dip." to
            "Stimulerende/empathogene effecten: warmte, kaakspanning, oververhitting en een dip de dag erna.",
        "A stimulant cathinone. Can raise heart rate, reduce sleep, and make it harder to pause." to
            "Een stimulerend cathinon. Kan hartslag verhogen, slaap verminderen en pauzeren moeilijker maken.",
        "Dissociative effects can affect balance, memory, and consent clarity." to
            "Dissociatieve effecten kunnen balans, geheugen en helderheid over consent beïnvloeden.",
        "Effects can become unpredictable quickly. Mixing with alcohol or sedatives can cause unconsciousness or breathing problems." to
            "Effecten worden snel onvoorspelbaar. Mengen met alcohol of kalmeringsmiddelen kan bewusteloosheid of ademhalingsproblemen veroorzaken.",
        "Converts to GHB in the body and carries similar risks, especially with alcohol or sedatives." to
            "Wordt in het lichaam omgezet in GHB, met vergelijkbare risico's — vooral met alcohol of kalmeringsmiddelen.",
        "Stimulant effects can strain the heart, reduce sleep, and increase impulsive decisions." to
            "Stimulerende effecten kunnen het hart belasten, slaap verminderen en impulsieve beslissingen vergroten.",
        "Short-acting vasodilator. Avoid with erectile dysfunction medication because blood pressure can drop sharply." to
            "Kortwerkende vaatverwijder. Vermijd combinatie met erectiemedicatie: de bloeddruk kan sterk dalen.",
        "Often contains sildenafil. Avoid with poppers or nitrates because blood pressure can drop dangerously." to
            "Bevat vaak sildenafil. Vermijd poppers of nitraten: de bloeddruk kan gevaarlijk dalen.",
        "Sildenafil for erections. Avoid with poppers or nitrates because blood pressure can drop dangerously." to
            "Sildenafil voor erecties. Vermijd poppers of nitraten: de bloeddruk kan gevaarlijk dalen.",
        "Can strongly change perception and emotions. Setting, support, and mental state matter." to
            "Kan waarneming en emoties sterk veranderen. Setting, steun en mentale toestand doen ertoe.",
        "Unknown substances are harder to predict. Avoid mixing and seek help if something feels wrong." to
            "Onbekende middelen zijn moeilijker te voorspellen. Vermijd mengen en zoek hulp als iets niet goed voelt.",
        "Use this only for private reflection when something is not listed." to
            "Gebruik dit alleen voor privéreflectie als iets er niet tussen staat.",
        // Seek-help signs
        "Chest pain, seizure, fainting, or cannot be woken" to
            "Pijn op de borst, toeval, flauwvallen of niet wakker te krijgen",
        "Blue lips, slow breathing, overheating, or severe confusion" to
            "Blauwe lippen, trage ademhaling, oververhitting of ernstige verwardheid",
        "Severe panic, hallucinations, or feeling unsafe with people nearby" to
            "Hevige paniek, hallucinaties of je onveilig voelen bij mensen in de buurt",
        // Emergency & panic body copy
        "Call 112 now if someone" to "Bel nu 112 als iemand",
        "is unconscious or cannot be woken" to "bewusteloos is of niet wakker te krijgen",
        "has a seizure, chest pain, or blue lips" to "een toeval, pijn op de borst of blauwe lippen heeft",
        "is breathing slowly or strangely" to "traag of vreemd ademt",
        "is severely overheated or very confused" to "ernstig oververhit of erg verward is",
        "Stay with them. Keep them on their side (recovery position)." to
            "Blijf erbij. Leg diegene op de zij (stabiele zijligging).",
        "Keep the airway free; don't give food or water." to
            "Houd de luchtweg vrij; geef geen eten of drinken.",
        "Cool them down if they're overheated; keep them warm if cold." to
            "Koel af bij oververhitting; houd warm bij kou.",
        "Collect what they took (or packaging) for the paramedics." to
            "Verzamel wat er is genomen (of de verpakking) voor de ambulance.",
        "Name 5 things you can see, 4 you can touch, 3 you can hear." to
            "Benoem 5 dingen die je ziet, 4 die je kunt aanraken, 3 die je hoort.",
        "Drink some water slowly. Feel it going down." to
            "Drink langzaam wat water. Voel het zakken.",
        "Change the setting: quieter room, less light, someone you trust." to
            "Verander de omgeving: rustigere ruimte, minder licht, iemand die je vertrouwt.",
        "Cold water on your wrists or face resets the nervous system a little." to
            "Koud water op je polsen of gezicht reset je zenuwstelsel een beetje.",
        "Repeat: \"This is the substance. It wears off. I am safe.\"" to
            "Herhaal: \"Dit is het middel. Het trekt weg. Ik ben veilig.\"",
        "Tell someone you're leaving and when you expect to be home." to
            "Vertel iemand dat je weggaat en wanneer je thuis verwacht te zijn.",
        "Drink some water and take a moment before choosing a route." to
            "Drink wat water en neem een moment voordat je een route kiest.",
        "Prefer lit streets and stations over shortcuts." to
            "Kies verlichte straten en stations boven binnendoorweggetjes.",
        "If something feels wrong, go where people are and call 112." to
            "Voelt iets niet goed? Ga naar waar mensen zijn en bel 112.",
        // Legal pages
        "What ChillMate can save" to "Wat ChillMate kan opslaan",
        "How it is used" to "Hoe het wordt gebruikt",
        "What ChillMate does not do" to "Wat ChillMate niet doet",
        "Control and deletion" to "Controle en verwijderen",
        "Age and app use" to "Leeftijd en appgebruik",
        "Safety boundaries" to "Veiligheidsgrenzen",
        "Professional support" to "Professionele hulp",
        "Information & sources" to "Informatie & bronnen",
        "Not medical advice" to "Geen medisch advies",
        "Your profile, photo, medication notes, trusted contact, home address, settings, and preferences." to
            "Je profiel, foto, medicatienotities, vertrouwenspersoon, thuisadres, instellingen en voorkeuren.",
        "Private logs, sleep notes, STI test records, plans, journal entries, risk checks, check-ins, and emergency-card details." to
            "Privélogs, slaapnotities, soa-testen, plannen, dagboek, risicochecks, check-ins en noodkaartgegevens.",
        "Optional information you choose to add from your photo library or location." to
            "Optionele informatie die je zelf toevoegt vanuit je fotobibliotheek of locatie.",
        "To show your private overview, reminders, aftercare prompts, STI follow-ups, emergency shortcuts, and wellbeing reflections." to
            "Om je privéoverzicht, herinneringen, nazorgvragen, soa-opvolging, noodsnelkoppelingen en welzijnsreflecties te tonen.",
        "To create passphrase-encrypted backups only when you export one yourself." to
            "Om alleen versleutelde back-ups te maken wanneer je er zelf één exporteert.",
        "Never for ads, analytics, or profiling — ChillMate never sends your data anywhere." to
            "Nooit voor advertenties, analytics of profilering — ChillMate stuurt je gegevens nergens naartoe.",
        "No ads, no selling personal information, and no sharing health or sexual-health details for marketing." to
            "Geen advertenties, geen verkoop van persoonsgegevens en geen delen van (seksuele) gezondheidsdetails voor marketing.",
        "No connection to Health Connect or any health platform on this phone." to
            "Geen koppeling met Health Connect of enig gezondheidsplatform op deze telefoon.",
        "No medical diagnosis, treatment decisions, dosage advice, or confirmation that a substance, amount, or combination is safe." to
            "Geen medische diagnose, behandelbeslissingen, doseeradvies of bevestiging dat een middel, hoeveelheid of combinatie veilig is.",
        "Messages to contacts are created only when you choose to send them." to
            "Berichten aan contacten worden alleen gemaakt wanneer jij ze verstuurt.",
        "You can delete logs, plans, STI tests, timers, risk checks, journal entries, and all data inside the app." to
            "Je kunt logs, plannen, soa-testen, timers, risicochecks, dagboek en alle data in de app verwijderen.",
        "Android permission controls remain available in system settings for Notifications and Location." to
            "Android-toestemmingen voor Meldingen en Locatie blijven beschikbaar in de systeeminstellingen.",
        "If you need urgent help, do not wait for the app. Call local emergency services." to
            "Heb je dringend hulp nodig? Wacht niet op de app. Bel de lokale hulpdiensten.",
        "ChillMate is intended for adults only." to "ChillMate is uitsluitend bedoeld voor volwassenen.",
        "You are responsible for deciding what information you save and who you share it with." to
            "Jij bepaalt welke informatie je opslaat en met wie je die deelt.",
        "ChillMate does not encourage substance use, sex, or mixing substances." to
            "ChillMate moedigt middelengebruik, seks of het mengen van middelen niet aan.",
        "ChillMate does not provide dosing, medical, legal, or emergency-services advice." to
            "ChillMate geeft geen doseer-, medisch, juridisch of hulpdienstadvies.",
        "Emergency guidance is intentionally simple: if there is immediate danger, call local emergency services." to
            "Noodadvies is bewust simpel: bij direct gevaar bel je de lokale hulpdiensten.",
        "Use the Support directory for sexual-health, crisis, addiction-care, and practical support resources." to
            "Gebruik de Ondersteuningsgids voor seksuele gezondheid, crisis, verslavingszorg en praktische hulp.",
        "For STI, PrEP, PEP, medication, mental-health, or substance concerns, contact a GP, GGD, pharmacist, clinician, counselor, or other qualified professional." to
            "Neem voor soa, PrEP, PEP, medicatie, mentale gezondheid of middelenvragen contact op met huisarts, GGD, apotheker of andere professional.",
        "The app can help organize notes for a conversation, but it cannot replace that conversation." to
            "De app helpt je notities ordenen voor een gesprek, maar vervangt dat gesprek niet.",
        "All wellbeing and harm-reduction information in ChillMate is compiled from verified, official public-health sources." to
            "Alle welzijns- en harm-reduction-informatie in ChillMate komt uit geverifieerde, officiële volksgezondheidsbronnen.",
        "It is reviewed and updated from time to time as those sources change or new information becomes available." to
            "Deze wordt van tijd tot tijd herzien en bijgewerkt wanneer bronnen veranderen of nieuwe informatie beschikbaar komt.",
        "ChillMate and its maker are not liable in any way for any decision, action, or outcome based on the app. Always confirm anything important with a qualified professional or official service." to
            "ChillMate en de maker zijn op geen enkele manier aansprakelijk voor beslissingen, acties of uitkomsten op basis van de app. Bevestig alles wat belangrijk is bij een professional of officiële instantie.",
        // Interaction severity labels
        "Worth noting" to "Let op",
        "Significant risk" to "Aanzienlijk risico",
        "High-risk combination" to "Zeer riskante combinatie",
        // The 13 substance interaction warnings
        "GHB and alcohol together strongly increase the risk of unconsciousness and breathing problems. This combination has caused deaths. Seek immediate help if someone cannot be woken." to
            "GHB en alcohol samen verhogen sterk het risico op bewusteloosheid en ademhalingsproblemen. Deze combinatie heeft levens gekost. Zoek direct hulp als iemand niet wakker te krijgen is.",
        "GBL converts to GHB in the body. Combined with alcohol, the risk of losing consciousness or stopping breathing rises sharply. This is a life-threatening combination." to
            "GBL wordt in het lichaam omgezet in GHB. In combinatie met alcohol stijgt het risico op bewusteloosheid of ademstilstand sterk. Dit is een levensgevaarlijke combinatie.",
        "GHB and GBL are effectively the same substance. Combining them stacks the dose unpredictably and can cause sudden unconsciousness." to
            "GHB en GBL zijn feitelijk hetzelfde middel. Combineren stapelt de dosis onvoorspelbaar en kan plotselinge bewusteloosheid veroorzaken.",
        "Poppers and Kamagra together can cause a sudden, dangerous drop in blood pressure. This can lead to fainting, stroke, or cardiac arrest. Do not combine these." to
            "Poppers en Kamagra samen kunnen een plotselinge, gevaarlijke bloeddrukdaling veroorzaken. Dit kan leiden tot flauwvallen, een beroerte of hartstilstand. Combineer deze niet.",
        "Poppers and Viagra together can cause a dangerous blood pressure drop. This is a high-risk combination. Avoid it." to
            "Poppers en Viagra samen kunnen een gevaarlijke bloeddrukdaling veroorzaken. Dit is een zeer riskante combinatie. Vermijd dit.",
        "GHB and ketamine combine depressant and dissociative effects. This increases the risk of losing the ability to respond to problems around you." to
            "GHB en ketamine combineren verdovende en dissociatieve effecten. Dit vergroot het risico dat je niet meer kunt reageren op problemen om je heen.",
        "GBL and ketamine together carry a higher risk of losing control and difficulty getting help." to
            "GBL en ketamine samen geven een hoger risico op controleverlies en moeite om hulp te krijgen.",
        "Alcohol and ketamine together combine depressant effects and can cause deeper disorientation and breathing problems." to
            "Alcohol en ketamine samen stapelen verdovende effecten en kunnen diepere desoriëntatie en ademhalingsproblemen veroorzaken.",
        "Cocaine and MDMA both strain the heart. Combined, the risk of irregular heartbeat and overheating is significantly higher." to
            "Cocaïne en MDMA belasten allebei het hart. Gecombineerd is het risico op hartritmestoornissen en oververhitting duidelijk hoger.",
        "Cocaine and 3-MMC together stack stimulant effects on the heart and raise the risk of cardiac problems and anxiety." to
            "Cocaïne en 3-MMC samen stapelen stimulerende effecten op het hart en verhogen het risico op hartproblemen en angst.",
        "MDMA and 3-MMC together increase stimulant and serotonergic load. The combination raises heart rate, temperature, and the chance of a difficult crash." to
            "MDMA en 3-MMC samen verhogen de stimulerende en serotonerge belasting. De combinatie verhoogt hartslag, temperatuur en de kans op een zware crash.",
        "Stimulants can mask GHB effects, making it harder to notice when a dose is too high. This increases the risk of accidental overdose." to
            "Stimulantia kunnen GHB-effecten maskeren, waardoor je moeilijker merkt dat een dosis te hoog is. Dit vergroot het risico op onbedoelde overdosering.",
        "Stimulants can mask GBL effects, making it harder to notice when a dose is too high." to
            "Stimulantia kunnen GBL-effecten maskeren, waardoor je moeilijker merkt dat een dosis te hoog is.",
        // Checker result + new dashboard cards + pause cover
        "No known high-risk combination found" to "Geen bekende zeer riskante combinatie gevonden",
        "No known interaction is not the same as safe. Doses, sleep, and your own body still matter. When in doubt, wait longer and use less." to
            "Geen bekende interactie is niet hetzelfde als veilig. Dosis, slaap en je eigen lichaam blijven meetellen. Bij twijfel: wacht langer en gebruik minder.",
        "Medication interaction" to "Medicatie-interactie",
        "PEP time window" to "PEP-tijdvenster",
        "Health check-in" to "Gezondheidscheck",
        "Would you like to start talking to a professional helper?" to
            "Wil je een gesprek beginnen met een professionele hulpverlener?",
        "Yes — prepare a summary" to "Ja — maak een samenvatting",
        "A GP, sexual health clinic, or trusted counselor can help without judgment." to
            "Een huisarts, soa-poli of vertrouwde hulpverlener kan helpen zonder oordeel.",
        "Emergency info" to "Noodinfo",
        "Support directory" to "Ondersteuningsgids",
        "Screen paused" to "Scherm gepauzeerd",
        "Resume" to "Hervatten",
        "Pause" to "Pauze",
        "Daily score" to "Dagscore",
        "needs care" to "heeft zorg nodig",
        "gentle pace" to "rustig aan",
        "recovering" to "aan het herstellen",
        "steady" to "stabiel",
        // Templates for interpolated strings (used via L10n.tf/translatef)
        "%1\$s medication (%2\$s) with stimulants like MDMA or 3-MMC raises the risk of serotonin syndrome. This can be life-threatening." to "%1\$s-medicatie (%2\$s) met stimulantia zoals MDMA of 3-MMC verhoogt het risico op serotoninesyndroom. Dit kan levensbedreigend zijn.",
        "%1\$s medication (%2\$s) stacks with depressants like GHB/GBL, alcohol, or ketamine and raises the risk of unconsciousness and breathing problems." to "%1\$s-medicatie (%2\$s) stapelt met verdovende middelen zoals GHB/GBL, alcohol of ketamine en verhoogt het risico op bewusteloosheid en ademhalingsproblemen.",
        "%1\$s medication (%2\$s) with poppers or erection medication can cause a dangerous blood pressure drop." to "%1\$s-medicatie (%2\$s) met poppers of erectiemedicatie kan een gevaarlijke bloeddrukdaling veroorzaken.",
        "Stimulant medication (%1\$s) stacks with recreational stimulants and strains the heart." to "Stimulerende medicatie (%1\$s) stapelt met recreatieve stimulantia en belast het hart.",
        "Ritonavir/cobicistat (%1\$s) boosts blood levels of many recreational substances. Effects can be much stronger and last longer than expected." to "Ritonavir/cobicistat (%1\$s) verhoogt de bloedspiegels van veel recreatieve middelen. Effecten kunnen veel sterker zijn en langer duren dan verwacht.",
        "You have logged %1\$d nights involving sex and substances in the last 3 weeks. That pattern can carry physical and mental health risks." to "Je hebt %1\$d nachten met seks en middelen gelogd in de afgelopen 3 weken. Dat patroon kan lichamelijke en mentale gezondheidsrisico's meebrengen.",
        "Risky logs went from %1\$d to %2\$d in three weeks. A quiet look at what changed might help — no judgment." to "Riskante logs gingen van %1\$d naar %2\$d in drie weken. Rustig kijken naar wat er veranderde kan helpen — zonder oordeel.",
        "You're at %1\$s without logged substance use, weekly score %2\$d. Check in when ready." to "Je zit op %1\$s zonder gelogd middelengebruik, weekscore %2\$d. Check in wanneer je er klaar voor bent.",
        "1 day" to "1 dag",
        "%1\$d days" to "%1\$d dagen",
        "How are %1\$s doing after last night? Water, food, sleep — for all of you." to "Hoe gaat het met %1\$s na afgelopen nacht? Water, eten, slaap — voor jullie allemaal.",
        "How is everyone doing after last night? Water, food, sleep — for all of you." to "Hoe gaat het met iedereen na afgelopen nacht? Water, eten, slaap — voor jullie allemaal.",
        "It has been less than 72 hours since a log that may include HIV exposure. Contact a sexual-health service, your doctor, an out-of-hours clinic, or a hospital now. About %1\$d hours remain." to "Het is minder dan 72 uur geleden sinds een log met mogelijke hiv-blootstelling. Neem nu contact op met GGD, huisarts, huisartsenpost of ziekenhuis. Nog ongeveer %1\$d uur.",
        "%1\$s check-in is %2\$d%% through. Check water, food, body temperature, support, and whether you still feel safe." to "%1\$s-check-in is voor %2\$d%% voorbij. Check water, eten, lichaamstemperatuur, steun en of je je nog veilig voelt.",
        "Risky logs increased from %1\$d to %2\$d. Look at stress, loneliness, money, housing, conflict, boredom, or breakup patterns." to "Riskante logs stegen van %1\$d naar %2\$d. Kijk naar patronen rond stress, eenzaamheid, geld, wonen, conflict, verveling of een breuk.",
        "Affects serotonin" to "Werkt op serotonine",
        "Stimulant medication" to "Stimulerende medicatie",
        "Ritonavir/cobicistat" to "Ritonavir/cobicistat",
        "MAOI" to "MAO-remmer",
        "Sedative" to "Kalmeringsmiddel",
        "Opioid" to "Opioïde",
        "Nitrate-like" to "Nitraatachtig",
        "Alpha blocker" to "Alfablokker",
        "Group check-in" to "Groepscheck-in",
        "Quick round: is everyone okay? Water, air, and an honest look at each other." to "Rondje: is iedereen oké? Water, frisse lucht en een eerlijke blik op elkaar.",
        "Quick round: are %1\$s okay? Water, air, and an honest look at each other." to "Rondje: zijn %1\$s oké? Water, frisse lucht en een eerlijke blik op elkaar.",
        "Nights" to "Nachten",
        "Skipped" to "Overgeslagen",
        "With substances" to "Met middelen",
        "Streak" to "Reeks",
        // ── settings iOS-parity additions ──
        "Fingerprint, PIN, and local protection" to "Vingerafdruk, pincode en lokale bescherming",
        "What is stored, exported, and never shared" to "Wat wordt opgeslagen, geëxporteerd en nooit gedeeld",
        "System access" to "Systeemtoegang",
        "Check-ins and affirmations" to "Check-ins en affirmaties",
        "Encrypted backup and restore" to "Versleutelde back-up en herstel",
        "Readable, calm, and one-handed app behavior" to "Leesbaar, rustig en eenhandig gebruik",
        "Adaptive background and photos" to "Adaptieve achtergrond en foto's",
        "Companion preferences" to "Voorkeuren voor de metgezel-app",
        "Max sessions per month and reduction tracking" to "Max. sessies per maand en minderen bijhouden",
        "Medical wording, evidence limits, and review status" to "Medische bewoording, bewijsgrenzen en reviewstatus",
        "Export backup, delete account, and stored data" to "Back-up exporteren, account verwijderen en opgeslagen gegevens",
        "Permissions" to "Toestemmingen",
        "Backup" to "Back-up",
        "Wear OS" to "Wear OS",
        "Account data" to "Accountgegevens",
        // ── settings-reorg additions ──
        "Reminders, tone, times, and safety check-ins" to "Herinneringen, toon, tijden en veiligheidscheck-ins",
        "App lock, auto-lock, screen shield, dashboard" to "App-vergrendeling, auto-lock, schermschild, dashboard",
        "Themes and photo background" to "Thema's en fotoachtergrond",
        "High contrast and reduced motion" to "Hoog contrast en minder beweging",
        "Interface language" to "Interfacetaal",
        "Your data" to "Jouw gegevens",
        "Backup, export, retention, delete" to "Back-up, export, bewaren, verwijderen",
        "An optional monthly session limit" to "Een optionele maandelijkse sessielimiet",
        "How ChillMate handles risk and care" to "Hoe ChillMate omgaat met risico en zorg",
        "About & help" to "Over & hulp",
        "Data handling, version, policy, feedback" to "Gegevensbeheer, versie, beleid, feedback",
        "When set, a monthly-goal progress card appears on Home." to "Indien ingesteld verschijnt er een maanddoel-kaart op Home.",
        // ── notification audit additions ──
        "PEP time window is open" to "PEP-tijdvenster is open",
        "PEP window still open" to "PEP-venster nog open",
        "PrEP reminder" to "PrEP-herinnering",
        "PrEP follow-up" to "PrEP-vervolg",
        "If around-sex PrEP is prescribed for you, follow the schedule your clinician gave you." to "Als PrEP rond seks voor je is voorgeschreven, volg dan het schema van je arts.",
        "Follow your prescribed PrEP follow-up instructions at the planned time." to "Volg je voorgeschreven PrEP-vervolginstructies op het geplande tijdstip.",
        "Use your prescribed PrEP plan. Contact a clinician or sexual-health service if you are unsure." to "Gebruik je voorgeschreven PrEP-plan. Neem contact op met een arts of soa-poli bij twijfel.",
        "Pause before adding more" to "Pauzeer voor je meer neemt",
        "Your planned ending time has passed. Pause first: are you safe, supported, and still choosing what protects you tomorrow?" to "Je geplande eindtijd is voorbij. Pauzeer eerst: ben je veilig, gesteund en kies je nog wat je morgen beschermt?",
        "Good recovery sleep" to "Goede herstelslaap",
        // ── audit-pass additions ──
        "Track privately" to "Privé bijhouden",
        "Your last 3 months, in one place" to "Je laatste 3 maanden, op één plek",
        "Log the parts you want to remember, like sleep, substances, and aftercare. Then see your Chills, patterns, and wellbeing score in one private overview." to "Log wat je wilt onthouden, zoals slaap, middelen en nazorg. Zie daarna je Chills, patronen en welzijnsscore in één privé-overzicht.",
        "Timer running" to "Timer loopt",
        "Plan in progress" to "Plan loopt",
        "STI results due" to "Soa-uitslagen verwacht",
        "Morning-after check-in" to "Ochtend-check-in",
        "Today is saved" to "Vandaag is opgeslagen",
        "Ready when you are" to "Klaar wanneer jij het bent",
        "Open your timeline" to "Open je tijdlijn",
        "Reality check mode" to "Reality-check-modus",
        "A calmer layout is available because recent inputs suggest extra load. No judgment — a slower pace can help when decisions feel noisy." to "Er is een rustigere weergave omdat recente invoer op extra belasting wijst. Geen oordeel — een lager tempo helpt als beslissingen luidruchtig voelen.",
        "Open calming mode" to "Open rustmodus",
        "Monthly goal" to "Maanddoel",
        "sessions this month" to "sessies deze maand",
        "substance sessions this month" to "middelensessies deze maand",
        "You've reached your limit for this month. Consider pausing." to "Je hebt je limiet voor deze maand bereikt. Overweeg te pauzeren.",
        "%1\$d sessions remaining this month." to "Nog %1\$d sessies deze maand.",
        "Type DELETE to confirm." to "Typ DELETE om te bevestigen.",
        "Small check, future-you says thanks." to "Kleine check, je toekomstige zelf zegt bedankt.",
        "This app can support safer decisions, but it cannot diagnose, treat, or replace emergency or professional medical care." to "Deze app ondersteunt veiligere keuzes, maar kan geen diagnose stellen, behandelen of spoedeisende of professionele medische zorg vervangen.",
        "Risk wording uses caution levels instead of claiming a combination is safe." to "Risicoteksten gebruiken voorzichtigheidsniveaus in plaats van te beweren dat een combinatie veilig is.",
        "Substance, STI, PrEP, and emergency content includes source links where practical." to "Inhoud over middelen, soa, PrEP en noodgevallen bevat waar mogelijk bronlinks.",
        "ChillMate supports safer decisions, but it is not a substitute for medical, legal, or emergency care." to "ChillMate ondersteunt veiligere keuzes, maar is geen vervanging voor medische, juridische of spoedeisende zorg.",
        // ── 4.2.0 additions ──
        "Skip" to "Overslaan",
        "Tap the one you're in right now" to "Tik op het moment waarin je nu zit",
        "The moment you're in rises to the top" to "Het moment waarin je zit komt bovenaan",
        "Reduce motion" to "Beweging beperken",
        "Stills the onboarding parallax, orbiting dots, and other decorative animation." to "Zet de parallax, draaiende stippen en andere decoratieve animatie stil.",
        "Risk dimensions" to "Risicodimensies",
        "Serotonin syndrome" to "Serotoninesyndroom",
        "Dehydration" to "Uitdroging",
        "Stimulant overload" to "Stimulantia-overbelasting",
        "Serotonin" to "Serotonine",
        "Hydration" to "Hydratatie",
        "Stimulant" to "Stimulant",
        // ── 4.0.0 / 4.1.0 additions ──
        "Get help now" to "Hulp nu",
        "Now" to "Nu",
        "Show details" to "Details tonen",
        "Hide details" to "Details verbergen",
        "Before you go" to "Voor je gaat",
        "Plan · combos · substances · boundaries" to "Plan · combi's · middelen · grenzen",
        "While you're out" to "Terwijl je uit bent",
        "Check-in timers · safe route home" to "Check-in-timers · veilig naar huis",
        "Aftercare & health" to "Nazorg & gezondheid",
        "Morning check-in · STI tests" to "Ochtendcheck-in · soa-tests",
        "Your patterns" to "Jouw patronen",
        "Insights · recovery · weekly reflection" to "Inzichten · herstel · weekreflectie",
        "A dose timer is running" to "Er loopt een dosistimer",
        "Check in on last night" to "Check in over gisternacht",
        "Heading out? Set up first" to "Ga je uit? Bereid je eerst voor",
        "Recovery streak" to "Herstelreeks",
        "Today's score" to "Score van vandaag",
        "Log to activate" to "Log om te activeren",
        "Logged" to "Gelogd",
        "with sex or substances" to "met seks of middelen",
        "all-clear check-ins" to "alles-oké check-ins",
        "tags across logs" to "tags in je logs",
        "average logged" to "gemiddeld gelogd",
        "Before-Chill checklist" to "Checklist vóór de Chill",
        "Risk checker" to "Risicochecker",
        "Safety signals" to "Veiligheidssignalen",
        "Substance info" to "Middeleninfo",
        "Safety reference" to "Veiligheidsnaslag",
        "Consent and exit plan" to "Consent en exitplan",
        "Where to test your drugs" to "Waar je je drugs kunt laten testen",
        "Recovery reminders" to "Herstelherinneringen",
        "Plan transport and share location" to "Plan vervoer en deel je locatie",
        "Emergency Information" to "Noodinformatie",
        "Numbers, contact, and location message" to "Nummers, contact en locatiebericht",
        "Check in tomorrow" to "Check morgen in",
        "Dates and results" to "Data en uitslagen",
        "Private patterns" to "Privépatronen",
        "Goals and cravings" to "Doelen en cravings",
        "A private, on-device summary" to "Een privésamenvatting op je toestel",
        "Share with a professional" to "Deel met een professional",
        "Your setup" to "Jouw instellingen",
        "Help & safety" to "Hulp & veiligheid",
        "More tools" to "Meer tools",
        "About the app" to "Over de app",
        "Your setup, help, and everything else." to "Jouw instellingen, hulp en al het andere.",
        "Your details and score factors" to "Je gegevens en scorefactoren",
        "Locks, alerts, look, and your data" to "Vergrendeling, meldingen, uiterlijk en je data",
        "Help lines for your country" to "Hulplijnen voor jouw land",
        "Get help" to "Hulp zoeken",
        "I'm safe" to "Ik ben veilig",
        "Safety check-in" to "Veiligheidscheck-in",
        "Gentle safety check" to "Zachte veiligheidscheck",
        "Are you okay?" to "Gaat het met je?",
        "Your session timer has ended. Tap Get help to reach your trusted contact or emergency services, or I'm safe to dismiss." to "Je sessietimer is afgelopen. Tik op Hulp zoeken om je vertrouwde contact of hulpdiensten te bereiken, of op Ik ben veilig om te sluiten.",
        "Pause before redosing" to "Pauzeer voor je bijneemt",
        "You are partway through the effect window. If more is on your mind, pause first: are you safe, hydrated, and still choosing what protects tomorrow?" to "Je bent halverwege het effectvenster. Denk je aan meer? Pauzeer eerst: ben je veilig, gehydrateerd en kies je nog wat morgen beschermt?",
        "Pause for a second. How's your body doing right now?" to "Sta even stil. Hoe voelt je lichaam nu?",
        "Water. Food. Air. Which one do you need?" to "Water. Eten. Lucht. Wat heb je nodig?",
        "You don't have to be doing great. How are you actually feeling?" to "Het hoeft niet super te gaan. Hoe voel je je echt?",
        "Check in with yourself. Are the people around you still feeling safe to you?" to "Check bij jezelf in. Voelen de mensen om je heen nog veilig?",
        "This is just a quiet check. You can close this and everything stays private." to "Dit is een stille check. Je kunt dit sluiten en alles blijft privé.",
        "If you need to step outside, that is always okay." to "Even naar buiten stappen mag altijd.",
        "Would hearing a familiar voice help? You can call someone without explaining why." to "Zou een bekende stem helpen? Je mag iemand bellen zonder uitleg.",
        "How is your breathing? Try taking one slow breath before anything else." to "Hoe is je ademhaling? Neem eerst één langzame ademteug.",
        "No rush. Take a moment, then take the next small step." to "Geen haast. Neem een moment en zet dan de volgende kleine stap.",
        "If there is chest pain, blue lips, seizure, or someone cannot be woken: call emergency services now." to "Bij pijn op de borst, blauwe lippen, een aanval of iemand die niet wakker wordt: bel nu de hulpdiensten.",
        "Your boundaries are still yours right now. Nothing has changed that." to "Je grenzen zijn nu nog steeds van jou. Daar is niets aan veranderd.",
        "Check your temperature. Are you warm enough? Too warm? Drink something." to "Check je temperatuur. Warm genoeg? Te warm? Drink iets.",
        "Checking in" to "Even checken",
        "Out tonight? Tap if you want support, or let us know you're safe." to "Vanavond uit? Tik als je steun wilt, of laat weten dat je veilig bent.",
        "Time for a routine STI test" to "Tijd voor een routine-soa-test",
        "Regular testing is self-care, not suspicion. Book a test when you are ready." to "Regelmatig testen is zelfzorg, geen wantrouwen. Plan een test wanneer je er klaar voor bent.",
        "Watch check-in" to "Horloge-check-in",
        "You pinged your phone from your watch. Tap Get help to reach your trusted contact or emergency services." to "Je hebt je telefoon vanaf je horloge gepingd. Tik op Hulp zoeken om je vertrouwde contact of hulpdiensten te bereiken.",
        "Safety check-ins during sessions" to "Veiligheidscheck-ins tijdens sessies",
        "While a dose timer is running, send more noticeable check-ins with a one-tap way to reach your trusted contact or emergency services if something feels wrong." to "Terwijl een dosistimer loopt, sturen we duidelijkere check-ins met één tik naar je vertrouwde contact of de hulpdiensten als iets niet goed voelt.",
        "Weekend night check-ins" to "Weekendnacht-check-ins",
        "On weekend nights (12 to 6 am), a discreet \"you okay?\" with one-tap help." to "In weekendnachten (0 tot 6 uur) een discrete \"gaat het?\" met hulp in één tik.",
        "Weekly summary" to "Weekoverzicht",
        "Sunday evening digest of your streak, score, and recent logs." to "Zondagavond een overzicht van je reeks, score en recente logs.",
        "STI test reminders" to "Soa-testherinneringen",
        "Remind you to get tested on a regular schedule." to "Herinnert je eraan om je regelmatig te laten testen.",
        "Every month" to "Elke maand",
        "Every 2 months" to "Elke 2 maanden",
        "Every 3 months" to "Elke 3 maanden",
        "Every 6 months" to "Elke 6 maanden",
        "Once a year" to "Eén keer per jaar",
        "Night safety check-ins" to "Nachtveiligheidscheck-ins",
        "Session safety check-ins" to "Sessieveiligheidscheck-ins",
        "A Sunday-evening digest of your streak and score." to "Een zondagavondoverzicht van je reeks en score.",
        "A gentle reminder to test on a regular schedule." to "Een zachte herinnering om je regelmatig te laten testen.",
        "While a dose timer runs, more noticeable check-ins with fast help." to "Terwijl een dosistimer loopt: duidelijkere check-ins met snelle hulp.",
        "Reminders (optional)" to "Herinneringen (optioneel)",
        "Never a live timer — only dismissible check-ins you chose." to "Nooit een live timer — alleen wegveegbare check-ins die jij koos.",
        "Your tools" to "Jouw tools",
        "Grouped by the moment" to "Gegroepeerd per moment",
        "30 days" to "30 dagen",
        "90 days" to "90 dagen",
        "Current clear streak" to "Huidige cleane reeks",
        "Personal best" to "Persoonlijk record",
        "Recent nights" to "Recente nachten",
        "Clear" to "Zonder middelen",
        "Used" to "Gebruikt",
        "Sex + substances" to "Seks + middelen",
        "Sleep patterns" to "Slaappatronen",
        "After substance nights" to "Na nachten met middelen",
        "After clear nights" to "Na cleane nachten",
        "You tend to sleep about %1\$s hours more after a clear night." to "Je slaapt gemiddeld zo'n %1\$s uur langer na een cleane nacht.",
        "Patterns are shown as neutral signals, never as judgment. Everything here is calculated locally from your logs." to "Patronen zijn neutrale signalen, nooit een oordeel. Alles hier wordt lokaal berekend uit je logs.",
        "This week, in a few words" to "Deze week, in een paar woorden",
        "Generated on this phone from this week's counts only. Nothing leaves your device." to "Op deze telefoon gemaakt, alleen uit de tellingen van deze week. Niets verlaat je toestel.",
        "Writing your private reflection…" to "Je privéreflectie wordt geschreven…",
        "+ Add a photo of the result (optional)" to "+ Voeg een foto van de uitslag toe (optioneel)",
        "Replace photo" to "Foto vervangen",
        "Tap the photo to remove it." to "Tik op de foto om te verwijderen.",
    )

    // ── Chrome tier for Spanish, German, French ──────────────────────────────
    // Tabs, common buttons, and the main screen titles/subtitles. Deeper
    // content falls back to English in these languages.

    private val es = com.bijthijs.chillmate.ui.l10n.EsStrings.map

    private val de = com.bijthijs.chillmate.ui.l10n.DeStrings.map

    private val fr = com.bijthijs.chillmate.ui.l10n.FrStrings.map
}
