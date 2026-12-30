package com.example.data

import android.content.Context
import android.content.SharedPreferences

/**
 * Persists extended trainer appearance preferences (gender, skin tone, eye color,
 * hairstyle cut, outfit style) locally per Firebase UID so the deployed strict
 * Firestore user document rules remain completely untouched.
 */
class TrainerAppearanceStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(userId: String): TrainerAppearance {
        val prefix = "u_${userId}_"
        val genderName = prefs.getString(prefix + KEY_GENDER, TrainerGender.MALE.name)
        val gender = runCatching { TrainerGender.valueOf(genderName ?: TrainerGender.MALE.name) }
            .getOrDefault(TrainerGender.MALE)
        return TrainerAppearance(
            gender = gender,
            skinToneIdx = prefs.getInt(prefix + KEY_SKIN, 1).coerceIn(0, GameCatalog.skinTones.lastIndex),
            eyeColorIdx = prefs.getInt(prefix + KEY_EYE, 0).coerceIn(0, GameCatalog.eyeColors.lastIndex),
            hairCutIdx = prefs.getInt(prefix + KEY_HAIR_CUT, 0).coerceIn(0, GameCatalog.hairCutLabels.lastIndex),
            outfitStyleIdx = prefs.getInt(prefix + KEY_OUTFIT_STYLE, 0).coerceIn(0, GameCatalog.outfitStyleLabels.lastIndex)
        )
    }

    fun save(userId: String, appearance: TrainerAppearance) {
        val prefix = "u_${userId}_"
        prefs.edit()
            .putString(prefix + KEY_GENDER, appearance.gender.name)
            .putInt(prefix + KEY_SKIN, appearance.skinToneIdx)
            .putInt(prefix + KEY_EYE, appearance.eyeColorIdx)
            .putInt(prefix + KEY_HAIR_CUT, appearance.hairCutIdx)
            .putInt(prefix + KEY_OUTFIT_STYLE, appearance.outfitStyleIdx)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "pokerealm_trainer_appearance"
        private const val KEY_GENDER = "gender"
        private const val KEY_SKIN = "skin_idx"
        private const val KEY_EYE = "eye_idx"
        private const val KEY_HAIR_CUT = "hair_cut_idx"
        private const val KEY_OUTFIT_STYLE = "outfit_style_idx"
    }
}
