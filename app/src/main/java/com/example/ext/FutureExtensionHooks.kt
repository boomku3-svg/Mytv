package com.example.ext

import com.example.data.local.SavedTvEntity
import com.example.data.model.TvHealthSnapshot
import com.example.profiles.export.UnifiedTvProfile

/**
 * Future-Ready Modular Architecture Hooks (`ext/`).
 *
 * Defines clean interfaces and local default implementations for:
 * 1. Multi-TV Batch Orchestration (status sweep or profile push across saved TVs).
 * 2. Custom Automation Recipes / Macros with explicit user confirmation step previews.
 * 3. Health & Performance History Trend Store (RAM / storage / SDK snapshots over time).
 * 4. Plugin Rule Packs & Cloud/Local Sync Adapters.
 */

data class AutomationRecipeStep(
    val title: String,
    val modifiesSystemSettings: Boolean = false
)

data class AutomationRecipe(
    val id: String,
    val title: String,
    val subtitle: String,
    val emoji: String,
    val requiresConfirmation: Boolean,
    val steps: List<AutomationRecipeStep>
)

data class MultiTvBatchItemResult(
    val tvName: String,
    val ipAddress: String,
    val reachable: Boolean,
    val summary: String
)

interface MultiTvBatchRunner {
    suspend fun checkHealthAcrossSavedTvs(
        savedTvs: List<SavedTvEntity>,
        onProbe: suspend (SavedTvEntity) -> MultiTvBatchItemResult
    ): List<MultiTvBatchItemResult>
}

class DefaultMultiTvBatchRunner : MultiTvBatchRunner {
    override suspend fun checkHealthAcrossSavedTvs(
        savedTvs: List<SavedTvEntity>,
        onProbe: suspend (SavedTvEntity) -> MultiTvBatchItemResult
    ): List<MultiTvBatchItemResult> = savedTvs.map { tv -> onProbe(tv) }
}

interface AutomationRecipeEngine {
    val builtInRecipes: List<AutomationRecipe>
    fun findRecipe(id: String): AutomationRecipe?
}

class DefaultAutomationRecipeEngine : AutomationRecipeEngine {
    override val builtInRecipes: List<AutomationRecipe> = listOf(
        AutomationRecipe(
            id = "turbo_clean",
            title = "Clean & Optimize",
            subtitle = "Cache trim + AdGuard Private DNS + 0.25x animations",
            emoji = "⚡",
            requiresConfirmation = true,
            steps = listOf(
                AutomationRecipeStep("Trim all TV app caches (pm trim-caches 999G)", false),
                AutomationRecipeStep("Remove orphan temp APKs from /data/local/tmp", false),
                AutomationRecipeStep("Silence crash/dropbox diagnostic logs", true),
                AutomationRecipeStep("Enable AdGuard Private DNS", true),
                AutomationRecipeStep("Set UI animation scale to 0.25x", true)
            )
        ),
        AutomationRecipe(
            id = "movie_night",
            title = "Movie Night",
            subtitle = "Wake TV + Switch to HDMI 1 + Smooth 0.25x UI",
            emoji = "🎬",
            requiresConfirmation = true,
            steps = listOf(
                AutomationRecipeStep("Send WAKEUP keyevent to TV", false),
                AutomationRecipeStep("Switch input to HDMI 1", false),
                AutomationRecipeStep("Set smooth 0.25x transitions", true)
            )
        ),
        AutomationRecipe(
            id = "gaming_mode",
            title = "Gaming Mode",
            subtitle = "HDMI 2 + Cap background apps + Trim cache",
            emoji = "🎮",
            requiresConfirmation = true,
            steps = listOf(
                AutomationRecipeStep("Switch TV input to HDMI 2", false),
                AutomationRecipeStep("Cap cached background processes to 2", true),
                AutomationRecipeStep("Trim TV app caches to free RAM", false)
            )
        ),
        AutomationRecipe(
            id = "bedtime",
            title = "Bedtime Sleep",
            subtitle = "15m screen timeout + Mute audio + Sleep TV",
            emoji = "🌙",
            requiresConfirmation = true,
            steps = listOf(
                AutomationRecipeStep("Set TV sleep timeout to 15 minutes", true),
                AutomationRecipeStep("Mute TV audio", false),
                AutomationRecipeStep("Send SLEEP keyevent", false)
            )
        )
    )

    override fun findRecipe(id: String): AutomationRecipe? = builtInRecipes.firstOrNull { it.id == id }
}

/**
 * Rolling in-memory/session Health Trend Store (ready to back with Room or cloud sync).
 */
class TvHealthHistoryStore(private val maxEntriesPerTv: Int = 20) {
    private val historyByIp = linkedMapOf<String, MutableList<TvHealthSnapshot>>()

    fun record(snapshot: TvHealthSnapshot): List<TvHealthSnapshot> {
        val list = historyByIp.getOrPut(snapshot.tvIp) { mutableListOf() }
        list.add(0, snapshot)
        if (list.size > maxEntriesPerTv) {
            list.removeAt(list.lastIndex)
        }
        return list.toList()
    }

    fun historyFor(tvIp: String): List<TvHealthSnapshot> = historyByIp[tvIp]?.toList().orEmpty()
}

/**
 * Extension contracts ready for future Rule-Pack plugins and Cloud/Local Backup Sync.
 */
interface RulePackProvider {
    val packId: String
    val displayName: String
    suspend fun fetchCandidateBloatPackages(): List<String>
}

interface ProfileSyncAdapter {
    suspend fun exportProfile(profile: UnifiedTvProfile): Result<String>
    suspend fun importProfile(rawPayload: String): Result<UnifiedTvProfile>
}
