package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class DailyStreakTier(
    val day: Int,
    val bonusRebels: Long
)

data class DailyStreakRewardResult(
    val streakDay: Long,
    val bestStreak: Long,
    val bonusRebels: Long,
    val newBalance: Long,
    val continuedStreak: Boolean
)

object DailyStreakCatalog {
    val tiers: List<DailyStreakTier> = listOf(
        DailyStreakTier(1, 15L),
        DailyStreakTier(2, 25L),
        DailyStreakTier(3, 35L),
        DailyStreakTier(4, 50L),
        DailyStreakTier(5, 65L),
        DailyStreakTier(6, 80L),
        DailyStreakTier(7, 100L)
    )

    fun rewardForStreakDay(streakDay: Long): Long = when {
        streakDay <= 1L -> 15L
        streakDay == 2L -> 25L
        streakDay == 3L -> 35L
        streakDay == 4L -> 50L
        streakDay == 5L -> 65L
        streakDay == 6L -> 80L
        else -> 100L
    }

    fun todayDateString(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time)

    fun yesterdayDateString(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }
}

enum class TextAlignmentOption {
    START,
    CENTER,
    END;

    companion object {
        fun fromRaw(raw: String): TextAlignmentOption =
            entries.firstOrNull { it.name == raw } ?: CENTER
    }
}

enum class GalleryCategory(val label: String) {
    MEDIA("Media"),
    ASSET_3D("3D Assets"),
    DESIGN("Designs");

    companion object {
        fun fromRaw(raw: String): GalleryCategory =
            entries.firstOrNull { it.name == raw } ?: DESIGN
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Creator",
    val bio: String = "",
    val photoUrl: String? = null,
    val darkTheme: Boolean = true,
    val themeAccent: String = "indigo_cyan",
    val appLanguage: String = "en",
    val rebelsBalance: Long = 100L,
    val referralCode: String = "",
    val referredBy: String? = null,
    val totalReferrals: Long = 0L,
    val streakCount: Long = 1L,
    val bestStreak: Long = 1L,
    val lastActiveDate: String? = null,
    val lastStreakRewardDate: String? = null,
    val lastStreakBonusRebels: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GalleryAsset(
    @DocumentId val id: String = "",
    val title: String = "",
    val assetCategory: String = GalleryCategory.DESIGN.name,
    val sourceForge: String = "IMAGE_FORGE",
    val folderName: String = "All Creations",
    val prompt: String = "",
    val previewText: String = "",
    val thumbnailBase64: String? = null,
    val payloadJson: String? = null,
    val favorite: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudioNote(
    @DocumentId val id: String = "",
    val title: String = "",
    val content: String = "",
    val sourceTool: String = "notes",
    val pinned: Boolean = false,
    val tags: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BrandKit(
    @DocumentId val id: String = "",
    val brandName: String = "Texpark Studio",
    val tagline: String = "Design faster with intelligent typography.",
    val audience: String = "Creators, designers, and indie builders",
    val voiceTone: String = "Bold, clear, modern",
    val primaryHex: String = "#4F46E5",
    val accentHex: String = "#22D3EE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomFontStyle(
    @DocumentId val id: String = "",
    val name: String = "",
    val headingFontKey: String = "space_grotesk",
    val bodyFontKey: String = "plus_jakarta_sans",
    val fontSizeSp: Long = 26L,
    val letterSpacingSp: Double = 0.0,
    val paletteKey: String = "indigo_cyan",
    val alignment: String = TextAlignmentOption.CENTER.name,
    val sampleText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GenerationHistoryItem(
    @DocumentId val id: String = "",
    val toolType: String = "",
    val prompt: String = "",
    val summary: String = "",
    val favorite: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SlideDeck(
    @DocumentId val id: String = "",
    val title: String = "",
    val themeKey: String = "indigo_cyan",
    val slides: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RebelsLedgerEntry(
    @DocumentId val id: String = "",
    val delta: Long = 0L,
    val balanceAfter: Long = 0L,
    val actionLabel: String = "",
    val toolType: String = "STUDIO",
    val entryType: String = "SPEND",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatThread(
    @DocumentId val id: String = "",
    val title: String = "",
    val preview: String = "",
    val messageCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessageDoc(
    @DocumentId val id: String = "",
    val role: String = "user",
    val text: String = "",
    val hasImage: Boolean = false,
    val sequence: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
