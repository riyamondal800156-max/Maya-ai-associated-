package com.example.data

import android.content.Context
import com.example.ai.MayaDepthStyle
import com.example.ai.MayaLanguageStyle
import com.example.ai.MayaPersona
import com.example.ai.MayaRuleConfig
import com.example.ai.MayaToneStyle
import com.example.ui.theme.MayaThemePreset
import com.example.ui.theme.ThemeMode
import com.example.voice.VoiceInputMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class MayaPreferences(
    val themePreset: MayaThemePreset = MayaThemePreset.AURORA,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val ambientGlowEnabled: Boolean = true,
    val offlineOnlyMode: Boolean = false,
    val preferOfflineSpeech: Boolean = true,
    val handsFreeContinuous: Boolean = false,
    val voiceInputMode: VoiceInputMode = VoiceInputMode.LIVE_TYPE,
    val ttsEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val showQuickSuggestions: Boolean = true,
    val mayaPersona: MayaPersona = MayaPersona.ALL_ROUNDER,
    val customPersonaInstruction: String = "",
    val ruleConfig: MayaRuleConfig = MayaRuleConfig()
)

class PreferencesRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "maya_preferences",
        Context.MODE_PRIVATE
    )

    private val _preferences = MutableStateFlow(readFromDisk())
    val preferences: StateFlow<MayaPreferences> = _preferences.asStateFlow()

    private fun readFromDisk(): MayaPreferences = MayaPreferences(
        themePreset = MayaThemePreset.fromId(prefs.getString(KEY_THEME_PRESET, null)),
        themeMode = ThemeMode.fromId(prefs.getString(KEY_THEME_MODE, null)),
        ambientGlowEnabled = prefs.getBoolean(KEY_AMBIENT_GLOW, true),
        offlineOnlyMode = prefs.getBoolean(KEY_OFFLINE_ONLY, false),
        preferOfflineSpeech = prefs.getBoolean(KEY_OFFLINE_SPEECH, true),
        handsFreeContinuous = prefs.getBoolean(KEY_HANDS_FREE, false),
        voiceInputMode = VoiceInputMode.fromId(prefs.getString(KEY_VOICE_MODE, null)),
        ttsEnabled = prefs.getBoolean(KEY_TTS_ENABLED, true),
        hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, true),
        showQuickSuggestions = prefs.getBoolean(KEY_SUGGESTIONS, true),
        mayaPersona = MayaPersona.fromId(prefs.getString(KEY_PERSONA, null)),
        customPersonaInstruction = prefs.getString(KEY_CUSTOM_PERSONA, "").orEmpty(),
        ruleConfig = MayaRuleConfig(
            toneStyle = MayaToneStyle.fromId(prefs.getString(KEY_RULE_TONE, null)),
            depthStyle = MayaDepthStyle.fromId(prefs.getString(KEY_RULE_DEPTH, null)),
            languageStyle = MayaLanguageStyle.fromId(prefs.getString(KEY_RULE_LANG, null)),
            ruleSafety = prefs.getBoolean(KEY_RULE_SAFETY, true),
            ruleTruthClarity = prefs.getBoolean(KEY_RULE_TRUTH, true),
            ruleFormattingPacing = prefs.getBoolean(KEY_RULE_FORMAT, true),
            ruleActionFollowThrough = prefs.getBoolean(KEY_RULE_ACTION, true),
            ruleAppActions = prefs.getBoolean(KEY_RULE_APP_ACTIONS, true),
            customScriptOverride = prefs.getString(KEY_RULE_SCRIPT_OVERRIDE, "").orEmpty()
        )
    )

    private fun update(transform: (MayaPreferences) -> MayaPreferences) {
        val next = transform(_preferences.value)
        _preferences.value = next
        prefs.edit()
            .putString(KEY_THEME_PRESET, next.themePreset.id)
            .putString(KEY_THEME_MODE, next.themeMode.id)
            .putBoolean(KEY_AMBIENT_GLOW, next.ambientGlowEnabled)
            .putBoolean(KEY_OFFLINE_ONLY, next.offlineOnlyMode)
            .putBoolean(KEY_OFFLINE_SPEECH, next.preferOfflineSpeech)
            .putBoolean(KEY_HANDS_FREE, next.handsFreeContinuous)
            .putString(KEY_VOICE_MODE, next.voiceInputMode.id)
            .putBoolean(KEY_TTS_ENABLED, next.ttsEnabled)
            .putBoolean(KEY_HAPTICS, next.hapticsEnabled)
            .putBoolean(KEY_SUGGESTIONS, next.showQuickSuggestions)
            .putString(KEY_PERSONA, next.mayaPersona.id)
            .putString(KEY_CUSTOM_PERSONA, next.customPersonaInstruction)
            .putString(KEY_RULE_TONE, next.ruleConfig.toneStyle.id)
            .putString(KEY_RULE_DEPTH, next.ruleConfig.depthStyle.id)
            .putString(KEY_RULE_LANG, next.ruleConfig.languageStyle.id)
            .putBoolean(KEY_RULE_SAFETY, next.ruleConfig.ruleSafety)
            .putBoolean(KEY_RULE_TRUTH, next.ruleConfig.ruleTruthClarity)
            .putBoolean(KEY_RULE_FORMAT, next.ruleConfig.ruleFormattingPacing)
            .putBoolean(KEY_RULE_ACTION, next.ruleConfig.ruleActionFollowThrough)
            .putBoolean(KEY_RULE_APP_ACTIONS, next.ruleConfig.ruleAppActions)
            .putString(KEY_RULE_SCRIPT_OVERRIDE, next.ruleConfig.customScriptOverride)
            .apply()
    }

    fun setThemePreset(preset: MayaThemePreset) = update { it.copy(themePreset = preset) }
    fun setThemeMode(mode: ThemeMode) = update { it.copy(themeMode = mode) }
    fun setAmbientGlow(enabled: Boolean) = update { it.copy(ambientGlowEnabled = enabled) }
    fun setOfflineOnlyMode(enabled: Boolean) = update { it.copy(offlineOnlyMode = enabled) }
    fun setPreferOfflineSpeech(enabled: Boolean) = update { it.copy(preferOfflineSpeech = enabled) }
    fun setHandsFreeContinuous(enabled: Boolean) = update {
        it.copy(
            handsFreeContinuous = enabled,
            voiceInputMode = if (enabled) VoiceInputMode.HANDS_FREE else VoiceInputMode.COMMAND
        )
    }
    fun setVoiceInputMode(mode: VoiceInputMode) = update {
        it.copy(
            voiceInputMode = mode,
            handsFreeContinuous = mode == VoiceInputMode.HANDS_FREE
        )
    }
    fun setTtsEnabled(enabled: Boolean) = update { it.copy(ttsEnabled = enabled) }
    fun setHapticsEnabled(enabled: Boolean) = update { it.copy(hapticsEnabled = enabled) }
    fun setShowQuickSuggestions(enabled: Boolean) = update { it.copy(showQuickSuggestions = enabled) }
    fun setMayaPersona(persona: MayaPersona) = update { it.copy(mayaPersona = persona) }
    fun setCustomPersonaInstruction(instruction: String) = update {
        it.copy(customPersonaInstruction = instruction.take(400))
    }
    fun setRuleTone(tone: MayaToneStyle) = update { it.copy(ruleConfig = it.ruleConfig.copy(toneStyle = tone)) }
    fun setRuleDepth(depth: MayaDepthStyle) = update { it.copy(ruleConfig = it.ruleConfig.copy(depthStyle = depth)) }
    fun setRuleLanguage(lang: MayaLanguageStyle) = update { it.copy(ruleConfig = it.ruleConfig.copy(languageStyle = lang)) }
    fun setRuleSafety(enabled: Boolean) = update { it.copy(ruleConfig = it.ruleConfig.copy(ruleSafety = enabled)) }
    fun setRuleTruthClarity(enabled: Boolean) = update { it.copy(ruleConfig = it.ruleConfig.copy(ruleTruthClarity = enabled)) }
    fun setRuleFormattingPacing(enabled: Boolean) = update { it.copy(ruleConfig = it.ruleConfig.copy(ruleFormattingPacing = enabled)) }
    fun setRuleActionFollowThrough(enabled: Boolean) = update { it.copy(ruleConfig = it.ruleConfig.copy(ruleActionFollowThrough = enabled)) }
    fun setRuleAppActions(enabled: Boolean) = update { it.copy(ruleConfig = it.ruleConfig.copy(ruleAppActions = enabled)) }
    fun setCustomRuleScript(script: String) = update {
        it.copy(ruleConfig = it.ruleConfig.copy(customScriptOverride = script.take(2_500)))
    }
    fun resetCustomRuleScript() = update {
        it.copy(ruleConfig = it.ruleConfig.copy(customScriptOverride = ""))
    }

    companion object {
        private const val KEY_THEME_PRESET = "theme_preset"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_AMBIENT_GLOW = "ambient_glow"
        private const val KEY_OFFLINE_ONLY = "offline_only"
        private const val KEY_OFFLINE_SPEECH = "offline_speech"
        private const val KEY_HANDS_FREE = "hands_free"
        private const val KEY_VOICE_MODE = "voice_input_mode"
        private const val KEY_TTS_ENABLED = "tts_enabled"
        private const val KEY_HAPTICS = "haptics"
        private const val KEY_SUGGESTIONS = "suggestions"
        private const val KEY_PERSONA = "maya_persona"
        private const val KEY_CUSTOM_PERSONA = "custom_persona_instruction"
        private const val KEY_RULE_TONE = "rule_tone"
        private const val KEY_RULE_DEPTH = "rule_depth"
        private const val KEY_RULE_LANG = "rule_language"
        private const val KEY_RULE_SAFETY = "rule_safety"
        private const val KEY_RULE_TRUTH = "rule_truth_clarity"
        private const val KEY_RULE_FORMAT = "rule_formatting_pacing"
        private const val KEY_RULE_ACTION = "rule_action_follow"
        private const val KEY_RULE_APP_ACTIONS = "rule_app_actions"
        private const val KEY_RULE_SCRIPT_OVERRIDE = "rule_script_override"
    }
}
