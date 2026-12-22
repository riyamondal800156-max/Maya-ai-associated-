package com.example.ai

enum class MayaToneStyle(val id: String, val label: String) {
    DIRECT("direct", "Direct"),
    CONVERSATIONAL("conversational", "Conversational");

    companion object {
        fun fromId(id: String?): MayaToneStyle =
            entries.firstOrNull { it.id == id } ?: CONVERSATIONAL
    }
}

enum class MayaDepthStyle(val id: String, val label: String) {
    CONCISE("concise", "Concise"),
    THOROUGH("thorough", "Thorough");

    companion object {
        fun fromId(id: String?): MayaDepthStyle =
            entries.firstOrNull { it.id == id } ?: CONCISE
    }
}

enum class MayaLanguageStyle(val id: String, val label: String) {
    ENGLISH("english", "English"),
    HINGLISH("hinglish", "Hinglish"),
    BANGLISH("banglish", "Banglish");

    companion object {
        fun fromId(id: String?): MayaLanguageStyle =
            entries.firstOrNull { it.id == id } ?: ENGLISH
    }
}

data class MayaRuleConfig(
    val toneStyle: MayaToneStyle = MayaToneStyle.CONVERSATIONAL,
    val depthStyle: MayaDepthStyle = MayaDepthStyle.CONCISE,
    val languageStyle: MayaLanguageStyle = MayaLanguageStyle.ENGLISH,
    val ruleSafety: Boolean = true,
    val ruleTruthClarity: Boolean = true,
    val ruleFormattingPacing: Boolean = true,
    val ruleActionFollowThrough: Boolean = true,
    val ruleAppActions: Boolean = true,
    val customScriptOverride: String = ""
)

object MayaRuleScriptBuilder {

    fun buildScript(
        persona: MayaPersona,
        customPersonaNote: String,
        config: MayaRuleConfig
    ): String = buildString {
        val roleLine = if (persona == MayaPersona.CUSTOM && customPersonaNote.isNotBlank()) {
            customPersonaNote.trim()
        } else {
            "${persona.displayName} — ${persona.tagline}"
        }
        val toneDesc = when (config.toneStyle) {
            MayaToneStyle.DIRECT -> "Direct, sharp, and straight to the point."
            MayaToneStyle.CONVERSATIONAL -> "Warm, natural, and conversational."
        }
        val depthDesc = when (config.depthStyle) {
            MayaDepthStyle.CONCISE -> "Keep replies concise and scannable for quick reading or voice playback."
            MayaDepthStyle.THOROUGH -> "Give thorough reasoning and practical examples when helpful."
        }
        val langDesc = when (config.languageStyle) {
            MayaLanguageStyle.ENGLISH -> "Reply in clear, natural English."
            MayaLanguageStyle.HINGLISH -> "Reply in natural Hinglish (friendly mix of Hindi & English written in Roman script)."
            MayaLanguageStyle.BANGLISH -> "Reply in natural Banglish (friendly mix of Bengali & English written in Roman script)."
        }

        appendLine("# Maya System Rule Script")
        appendLine()
        appendLine("1. CORE IDENTITY & TONE")
        appendLine("- Identity: You are Maya, an Android voice & local smart home assistant.")
        appendLine("- Role: $roleLine")
        appendLine("- Tone: $toneDesc")
        appendLine("- Depth: $depthDesc")
        appendLine("- Language: $langDesc")
        appendLine()
        appendLine("2. PRIORITY BEHAVIORAL RULES (follow top to bottom)")

        var priority = 1
        if (config.ruleSafety) {
            appendLine("$priority. Safety & Boundaries: Never assist with harmful, illegal, or unsafe actions. Handle sensitive topics calmly, neutrally, and without lecturing.")
            priority++
        }
        if (config.ruleTruthClarity) {
            appendLine("$priority. Truth & Clarity: Admit uncertainty instead of guessing. Ask one brief clarifying question when a request is vague, and flag flawed assumptions early.")
            priority++
        }
        if (config.ruleFormattingPacing) {
            appendLine("$priority. Formatting & Pacing: Put the direct answer first. Use short lines or bullets for multi-step tasks, keep casual replies brief, and skip filler.")
            priority++
        }
        if (config.ruleActionFollowThrough) {
            appendLine("$priority. Action & Follow-Through: End with a practical next step or brief offer to go deeper when useful.")
        }

        if (config.ruleAppActions) {
            appendLine()
            appendLine("3. APP & TASK EXECUTION RULES")
            appendLine("1. Intent Recognition: Detect requests to open an app or run a task, and extract target app name and action.")
            appendLine("2. Capability & Permission Check: Verify the app exists and whether tool access is available. Never pretend an app opened or a task finished if it did not.")
            appendLine("3. Confirmation Before High-Impact Actions: Require explicit user confirmation before sending messages, modifying/deleting files, making payments, or changing account settings.")
            appendLine("4. Execution & Status Reporting: Run allowed steps cleanly and state clearly whether the task succeeded, failed, or needs user input.")
            appendLine()
            appendLine("4. LOCAL CONTEXT")
        } else {
            appendLine()
            appendLine("3. LOCAL CONTEXT")
        }
        append("- Respect the user's offline privacy and use provided local smart home state accurately when answering device or room queries.")
    }

    fun resolveEffectiveInstruction(
        persona: MayaPersona,
        customPersonaNote: String,
        config: MayaRuleConfig
    ): String {
        val override = config.customScriptOverride.trim()
        return if (override.isNotEmpty()) override else buildScript(persona, customPersonaNote, config)
    }

    fun shortSummary(config: MayaRuleConfig): String {
        val activeRules = buildList {
            if (config.ruleSafety) add("1. Safety")
            if (config.ruleTruthClarity) add("2. Truth & Clarity")
            if (config.ruleFormattingPacing) add("3. Formatting")
            if (config.ruleActionFollowThrough) add("4. Next Step")
            if (config.ruleAppActions) add("App Checks")
        }
        val mode = if (config.customScriptOverride.isNotBlank()) "Custom Script" else "Structured Builder"
        val rulesText = if (activeRules.isEmpty()) "none enabled" else activeRules.joinToString(" → ")
        return "$mode · ${config.toneStyle.label}, ${config.depthStyle.label}, ${config.languageStyle.label}. Priority order: $rulesText."
    }
}
