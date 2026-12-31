package com.multidroid.core

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class UadEntry(
    val packageName: String,
    val removal: String,
    val list: String,
    val description: String,
    val neededBy: Int,
    val dependencies: Int
)

/**
 * Doc co so du lieu Universal Debloat List (UAD) dong goi trong assets.
 * Nguon: Universal-Debloater-Alliance, universal-android-debloater-next-generation,
 * resources/assets/uad_lists.json (GPL-3.0). Muc removal do UAD danh gia:
 * Recommended, Advanced, Expert, Unsafe.
 */
object UadListRepository {

    private const val ASSET = "uad_lists.json"

    @Volatile
    private var cache: Map<String, UadEntry>? = null

    fun loadedCount(): Int = cache?.size ?: 0

    suspend fun load(context: Context): Map<String, UadEntry> = withContext(Dispatchers.IO) {
        cache ?: synchronized(this) {
            cache ?: parse(context).also { cache = it }
        }
    }

    private fun parse(context: Context): Map<String, UadEntry> = runCatching {
        val raw = context.assets.open(ASSET).bufferedReader().use { it.readText() }
        val root = JSONObject(raw)
        val result = HashMap<String, UadEntry>(root.length())
        val keys = root.keys()
        while (keys.hasNext()) {
            val packageName = keys.next()
            val item = root.optJSONObject(packageName) ?: continue
            val description = item.optString("description", "")
                .lineSequence()
                .firstOrNull { it.isNotBlank() }
                ?.trim()
                ?.take(200)
                .orEmpty()
            result[packageName] = UadEntry(
                packageName = packageName,
                removal = item.optString("removal", "Unknown"),
                list = item.optString("list", "Unknown"),
                description = description,
                neededBy = item.optJSONArray("neededBy")?.length() ?: 0,
                dependencies = item.optJSONArray("dependencies")?.length() ?: 0
            )
        }
        result
    }.getOrDefault(emptyMap())

    /** Quy doi muc removal cua UAD sang muc rui ro hien thi trong app. */
    fun riskOf(removal: String): RiskTier = when (removal) {
        "Recommended" -> RiskTier.SAFE
        "Advanced" -> RiskTier.CAUTION
        else -> RiskTier.USER
    }

    fun removalLabel(removal: String): String = when (removal) {
        "Recommended" -> "Nên gỡ"
        "Advanced" -> "Cần kinh nghiệm"
        "Expert" -> "Chuyên gia"
        "Unsafe" -> "Không an toàn"
        else -> removal
    }
}
