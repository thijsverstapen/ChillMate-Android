package com.bijthijs.chillmate.domain

/** Port of the multi-country support directory from CareToolsView.swift. */
data class SupportResource(
    val title: String,
    val detail: String,
    val action: String,
    val url: String?, // https:// or tel:
    val tags: List<String>
)

object SupportDirectory {
    val countries = listOf(
        "Netherlands", "Belgium", "Germany", "United Kingdom", "Ireland",
        "France", "Spain", "United States", "Australia", "Other"
    )

    private const val EMERGENCY = "Immediate danger, unconsciousness, or someone who cannot be woken. Call your local emergency number now."
    private const val CRISIS = "Free, confidential support if you might hurt yourself or cannot stay safe."
    private const val STI = "Find local STI testing, PrEP, PEP, and sexual health services."
    private const val DRUGS = "Trusted, non-judgmental drug information and harm-reduction support."
    private const val GP = "Medication interactions, sleep, mental health, substance use, referrals, and urgent medical questions."
    private const val LGBTQ = "LGBTQ+ listening ear, information, and referral support."
    private const val ASSAULT = "Support after sexual assault, coercion, or a consent concern."
    private const val GP_TITLE = "GP or family doctor"
    private const val GP_ACTION = "Call your GP"

    private val netherlands = listOf(
        SupportResource("112 emergency", "Immediate danger, unconsciousness, seizure, blue lips, chest pain, severe overheating, or cannot be woken.", "Call 112", "tel:112", listOf("crisis", "emergency", "panic")),
        SupportResource("113 Zelfmoordpreventie", "If you might hurt yourself or cannot stay safe. Call 113 or 0800-0113 in the Netherlands.", "Open 113.nl", "https://www.113.nl", listOf("crisis", "mental health", "suicide")),
        SupportResource("GGD sexual health", "STI testing, PrEP, PEP questions, vaccination, and sexual health support.", "Open ggd.nl", "https://www.ggd.nl", listOf("sti", "pep", "prep", "ggd")),
        SupportResource("Huisarts / GP", GP, GP_ACTION, null, listOf("doctor", "huisarts", "medication")),
        SupportResource("Drugs Infolijn", "Dutch drug information and harm-reduction support from Trimbos.", "Open drugsinfo.nl", "https://www.drugsinfo.nl", listOf("drugs", "harm reduction", "trimbos")),
        SupportResource("Centrum Seksueel Geweld", ASSAULT, "Open centrumseksueelgeweld.nl", "https://centrumseksueelgeweld.nl", listOf("consent", "assault", "help")),
        SupportResource("Jellinek", "Dutch addiction care and information about alcohol, drugs, and chemsex patterns.", "Open jellinek.nl", "https://www.jellinek.nl", listOf("addiction", "chemsex", "drugs")),
        SupportResource("Switchboard LGBT+", LGBTQ, "Open switchboard.nl", "https://switchboard.nl", listOf("lgbtq", "queer", "support"))
    )

    private val belgium = listOf(
        SupportResource("112", EMERGENCY, "Call 112", "tel:112", listOf("crisis", "emergency", "panic")),
        SupportResource("Zelfmoordlijn 1813", CRISIS, "Call 1813", "tel:1813", listOf("crisis", "mental health", "suicide")),
        SupportResource("Sensoa", STI, "Open sensoa.be", "https://www.sensoa.be", listOf("sti", "pep", "prep")),
        SupportResource(GP_TITLE, GP, GP_ACTION, null, listOf("doctor", "medication")),
        SupportResource("De DrugLijn", DRUGS, "Open druglijn.be", "https://www.druglijn.be", listOf("drugs", "harm reduction")),
        SupportResource("Zorgcentra na Seksueel Geweld", ASSAULT, "Open seksueelgeweld.be", "https://www.seksueelgeweld.be", listOf("consent", "assault", "help")),
        SupportResource("Lumi", LGBTQ, "Open lumi.be", "https://lumi.be", listOf("lgbtq", "queer", "support"))
    )

    private val germany = listOf(
        SupportResource("112", EMERGENCY, "Call 112", "tel:112", listOf("crisis", "emergency", "panic")),
        SupportResource("TelefonSeelsorge", CRISIS, "Call 0800 111 0 111", "tel:08001110111", listOf("crisis", "mental health", "suicide")),
        SupportResource("Deutsche Aidshilfe", STI, "Open aidshilfe.de", "https://www.aidshilfe.de", listOf("sti", "pep", "prep")),
        SupportResource(GP_TITLE, GP, GP_ACTION, null, listOf("doctor", "medication")),
        SupportResource("drugcom.de", DRUGS, "Open drugcom.de", "https://www.drugcom.de", listOf("drugs", "harm reduction")),
        SupportResource("Hilfetelefon", ASSAULT, "Call 116 016", "tel:116016", listOf("consent", "assault", "help")),
        SupportResource("LSVD+", LGBTQ, "Open lsvd.de", "https://www.lsvd.de", listOf("lgbtq", "queer", "support"))
    )

    private val unitedKingdom = listOf(
        SupportResource("999", EMERGENCY, "Call 999", "tel:999", listOf("crisis", "emergency", "panic")),
        SupportResource("Samaritans", CRISIS, "Call 116 123", "tel:116123", listOf("crisis", "mental health", "suicide")),
        SupportResource("NHS sexual health", STI, "Open nhs.uk", "https://www.nhs.uk/live-well/sexual-health/", listOf("sti", "pep", "prep")),
        SupportResource(GP_TITLE, GP, GP_ACTION, null, listOf("doctor", "medication")),
        SupportResource("FRANK", DRUGS, "Open talktofrank.com", "https://www.talktofrank.com", listOf("drugs", "harm reduction")),
        SupportResource("Rape Crisis", ASSAULT, "Open rapecrisis.org.uk", "https://rapecrisis.org.uk", listOf("consent", "assault", "help")),
        SupportResource("Switchboard LGBTQ+", LGBTQ, "Open switchboard.lgbt", "https://switchboard.lgbt", listOf("lgbtq", "queer", "support"))
    )

    private val france = listOf(
        SupportResource("112", EMERGENCY, "Call 112", "tel:112", listOf("crisis", "emergency", "panic")),
        SupportResource("3114", CRISIS, "Call 3114", "tel:3114", listOf("crisis", "mental health", "suicide")),
        SupportResource("Sida Info Service", STI, "Open sida-info-service.org", "https://www.sida-info-service.org", listOf("sti", "pep", "prep")),
        SupportResource(GP_TITLE, GP, GP_ACTION, null, listOf("doctor", "medication")),
        SupportResource("Drogues Info Service", DRUGS, "Open drogues-info-service.fr", "https://www.drogues-info-service.fr", listOf("drugs", "harm reduction")),
        SupportResource("Viols Femmes Informations", ASSAULT, "Call 0800 05 95 95", "tel:0800059595", listOf("consent", "assault", "help")),
        SupportResource("SOS homophobie", LGBTQ, "Open sos-homophobie.org", "https://www.sos-homophobie.org", listOf("lgbtq", "queer", "support"))
    )

    private val spain = listOf(
        SupportResource("112", EMERGENCY, "Call 112", "tel:112", listOf("crisis", "emergency", "panic")),
        SupportResource("024", CRISIS, "Call 024", "tel:024", listOf("crisis", "mental health", "suicide")),
        SupportResource("Sanidad (salud sexual)", STI, "Open sanidad.gob.es", "https://www.sanidad.gob.es", listOf("sti", "pep", "prep")),
        SupportResource(GP_TITLE, GP, GP_ACTION, null, listOf("doctor", "medication")),
        SupportResource("Energy Control", DRUGS, "Open energycontrol.org", "https://energycontrol.org", listOf("drugs", "harm reduction")),
        SupportResource("016 (violencia sexual)", ASSAULT, "Call 016", "tel:016", listOf("consent", "assault", "help")),
        SupportResource("FELGTBI+", LGBTQ, "Open felgtbi.org", "https://felgtbi.org", listOf("lgbtq", "queer", "support"))
    )

    private val unitedStates = listOf(
        SupportResource("911", EMERGENCY, "Call 911", "tel:911", listOf("crisis", "emergency", "panic")),
        SupportResource("988 Suicide & Crisis Lifeline", CRISIS, "Call 988", "tel:988", listOf("crisis", "mental health", "suicide")),
        SupportResource("CDC GetTested", STI, "Open gettested.cdc.gov", "https://gettested.cdc.gov", listOf("sti", "pep", "prep")),
        SupportResource(GP_TITLE, GP, GP_ACTION, null, listOf("doctor", "medication")),
        SupportResource("DanceSafe", DRUGS, "Open dancesafe.org", "https://dancesafe.org", listOf("drugs", "harm reduction")),
        SupportResource("RAINN", ASSAULT, "Open rainn.org", "https://www.rainn.org", listOf("consent", "assault", "help")),
        SupportResource("The Trevor Project", LGBTQ, "Open thetrevorproject.org", "https://www.thetrevorproject.org", listOf("lgbtq", "queer", "support"))
    )

    private val ireland = listOf(
        SupportResource("112", EMERGENCY, "Call 112", "tel:112", listOf("crisis", "emergency", "panic")),
        SupportResource("Samaritans", CRISIS, "Call 116 123", "tel:116123", listOf("crisis", "mental health", "suicide")),
        SupportResource("Sexual Wellbeing (HSE)", STI, "Open sexualwellbeing.ie", "https://www.sexualwellbeing.ie", listOf("sti", "pep", "prep")),
        SupportResource(GP_TITLE, GP, GP_ACTION, null, listOf("doctor", "medication")),
        SupportResource("Drugs.ie", DRUGS, "Open drugs.ie", "https://www.drugs.ie", listOf("drugs", "harm reduction")),
        SupportResource("Dublin Rape Crisis Centre", ASSAULT, "Open drcc.ie", "https://www.drcc.ie", listOf("consent", "assault", "help")),
        SupportResource("LGBT Ireland", LGBTQ, "Open lgbt.ie", "https://lgbt.ie", listOf("lgbtq", "queer", "support"))
    )

    private val australia = listOf(
        SupportResource("000", EMERGENCY, "Call 000", "tel:000", listOf("crisis", "emergency", "panic")),
        SupportResource("Lifeline", CRISIS, "Call 13 11 14", "tel:131114", listOf("crisis", "mental health", "suicide")),
        SupportResource("Healthdirect sexual health", STI, "Open healthdirect.gov.au", "https://www.healthdirect.gov.au/sexual-health", listOf("sti", "pep", "prep")),
        SupportResource(GP_TITLE, GP, GP_ACTION, null, listOf("doctor", "medication")),
        SupportResource("Alcohol and Drug Foundation", DRUGS, "Open adf.org.au", "https://adf.org.au", listOf("drugs", "harm reduction")),
        SupportResource("1800RESPECT", ASSAULT, "Call 1800 737 732", "tel:1800737732", listOf("consent", "assault", "help")),
        SupportResource("QLife", LGBTQ, "Open qlife.org.au", "https://qlife.org.au", listOf("lgbtq", "queer", "support"))
    )

    /** Country-neutral fallback for values outside the picker list. */
    private val international = listOf(
        SupportResource("Emergency services", "Immediate danger, unconsciousness, or someone who cannot be woken. Call your local emergency number now.", "Call 112", "tel:112", listOf("crisis", "emergency", "panic")),
        SupportResource("Crisis & suicide support", CRISIS, "Open findahelpline.com", "https://findahelpline.com", listOf("crisis", "mental health", "suicide")),
        SupportResource("Sexual health & STI testing", STI, "Find a clinic", null, listOf("sti", "pep", "prep")),
        SupportResource("Drug information & harm reduction", DRUGS, "Open tripsit.me", "https://tripsit.me", listOf("drugs", "harm reduction")),
        SupportResource(GP_TITLE, GP, GP_ACTION, null, listOf("doctor", "medication")),
        SupportResource("LGBTQ+ support", LGBTQ, "Find LGBTQ+ support", null, listOf("lgbtq", "queer", "support"))
    )

    fun resources(country: String): List<SupportResource> = when (country) {
        "Belgium" -> belgium
        "Germany" -> germany
        "United Kingdom" -> unitedKingdom
        "Ireland" -> ireland
        "France" -> france
        "Spain" -> spain
        "United States" -> unitedStates
        "Australia" -> australia
        // Netherlands and "Other" both use the Dutch resources, like on iOS.
        "Netherlands", "Other" -> netherlands
        else -> international
    }

    /** Primary emergency number (112 across the EU, 999 UK, 911 US, 000 AU). */
    fun emergencyNumber(country: String): String = when (country) {
        "United Kingdom" -> "999"
        "United States" -> "911"
        "Australia" -> "000"
        else -> "112"
    }
}
