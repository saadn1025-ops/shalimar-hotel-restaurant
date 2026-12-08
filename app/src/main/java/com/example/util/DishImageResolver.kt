package com.example.util

import android.content.Context
import android.net.Uri
import androidx.annotation.DrawableRes
import com.example.R
import java.io.File
import java.util.UUID

data class PresetDishPhoto(
    val key: String,
    val labelEn: String,
    val labelUr: String,
    @DrawableRes val resId: Int
)

object DishImageResolver {
    val presets: List<PresetDishPhoto> = listOf(
        PresetDishPhoto("chicken_karahi", "Chicken Karahi", "چکن کڑاہی", R.drawable.img_chicken_karahi_1796722754529),
        PresetDishPhoto("white_handi", "White Handi", "وائٹ ہانڈی", R.drawable.img_white_handi_1796722756452),
        PresetDishPhoto("chicken_qorma", "Chicken Qorma", "چکن قورمہ", R.drawable.img_chicken_qorma_1796722783567),
        PresetDishPhoto("chicken_tikka", "Chicken Tikka", "چکن تکہ", R.drawable.img_chicken_tikka_1796722755701),
        PresetDishPhoto("chicken_boti", "Chicken Boti", "چکن بوٹی", R.drawable.img_chicken_boti_1796722756170),
        PresetDishPhoto("daal_mash", "Daal Mash", "دال ماش", R.drawable.img_daal_mash_1796722785616),
        PresetDishPhoto("daal_chana", "Daal Chana", "دال چنا", R.drawable.img_daal_chana_1796722785994),
        PresetDishPhoto("matka_biryani", "Matka Biryani", "مٹکا بریانی", R.drawable.img_matka_biryani_1796722755780),
        PresetDishPhoto("roghni_naan", "Roghni Naan", "روغنی نان", R.drawable.img_roghni_naan_1796722786518)
    )

    @DrawableRes
    fun resolveDrawable(imageKey: String?): Int =
        presets.firstOrNull { it.key == imageKey }?.resId
            ?: R.drawable.img_hero_feast_1796722791217

    /**
     * Resolves a Coil model: prefers an owner-uploaded local photo file if it exists on disk,
     * otherwise falls back to the exact bundled dish photograph drawable.
     */
    fun resolveCoilModel(imageKey: String?, customImagePath: String?): Any {
        if (!customImagePath.isNullOrBlank()) {
            val file = File(customImagePath)
            if (file.exists() && file.length() > 0L) {
                return file
            }
        }
        return resolveDrawable(imageKey)
    }

    /**
     * Copies a zero-permission Android Photo Picker URI into app-internal storage
     * so the dish photo persists across restarts without storing large binaries in Firestore.
     */
    fun persistPickedPhoto(context: Context, uri: Uri): String? {
        return try {
            val dir = File(context.filesDir, "dish_photos").apply { if (!exists()) mkdirs() }
            val outFile = File(dir, "dish_${UUID.randomUUID().toString().take(12)}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                outFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            if (outFile.exists() && outFile.length() > 0L) outFile.absolutePath else null
        } catch (_: Exception) {
            null
        }
    }
}
