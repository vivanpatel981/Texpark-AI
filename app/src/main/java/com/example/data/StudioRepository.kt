package com.example.data

import android.content.Context
import com.example.R
import com.example.ads.AdConfig
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

class StudioRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun generateReferralCode(uid: String): String {
        val alphaNum = uid.uppercase(Locale.US).filter { it in 'A'..'Z' || it in '0'..'9' }
        val suffix = (alphaNum.take(6)).padEnd(6, '7')
        return "TP-$suffix"
    }

    private fun <T> safeSnapshotFlow(
        userId: String,
        path: String,
        upstream: Flow<T>
    ): Flow<T> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        emitAll(
            upstream.catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                }
                throw error
            }
        )
    }

    fun observeProfile(userId: String): Flow<UserProfile?> =
        safeSnapshotFlow(
            userId = userId,
            path = "users/$userId",
            upstream = db.collection("users").document(userId)
                .snapshots()
                .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        )

    fun observeGallery(userId: String): Flow<List<GalleryAsset>> =
        safeSnapshotFlow(
            userId = userId,
            path = "users/$userId/gallery",
            upstream = db.collection("users").document(userId).collection("gallery")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(GalleryAsset::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        )

    fun observeNotes(userId: String): Flow<List<StudioNote>> =
        safeSnapshotFlow(
            userId = userId,
            path = "users/$userId/notes",
            upstream = db.collection("users").document(userId).collection("notes")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(StudioNote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        )

    fun observeBrandKit(userId: String): Flow<BrandKit?> =
        safeSnapshotFlow(
            userId = userId,
            path = "users/$userId/brandKit/default",
            upstream = db.collection("users").document(userId).collection("brandKit")
                .document("default")
                .snapshots()
                .map { it.toObject(BrandKit::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        )

    fun observeCustomStyles(userId: String): Flow<List<CustomFontStyle>> =
        safeSnapshotFlow(
            userId = userId,
            path = "users/$userId/customStyles",
            upstream = db.collection("users").document(userId).collection("customStyles")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(CustomFontStyle::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        )

    fun observeHistory(userId: String): Flow<List<GenerationHistoryItem>> =
        safeSnapshotFlow(
            userId = userId,
            path = "users/$userId/history",
            upstream = db.collection("users").document(userId).collection("history")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(GenerationHistoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        )

    fun observeDecks(userId: String): Flow<List<SlideDeck>> =
        safeSnapshotFlow(
            userId = userId,
            path = "users/$userId/decks",
            upstream = db.collection("users").document(userId).collection("decks")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(SlideDeck::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        )

    fun observeRebelsLedger(userId: String): Flow<List<RebelsLedgerEntry>> =
        safeSnapshotFlow(
            userId = userId,
            path = "users/$userId/rebelsLedger",
            upstream = db.collection("users").document(userId).collection("rebelsLedger")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { it.toObjects(RebelsLedgerEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        )

    fun observeChatThreads(userId: String): Flow<List<ChatThread>> =
        safeSnapshotFlow(
            userId = userId,
            path = "users/$userId/chatThreads",
            upstream = db.collection("users").document(userId).collection("chatThreads")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(40)
                .snapshots()
                .map { it.toObjects(ChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        )

    fun observeChatMessages(userId: String, threadId: String): Flow<List<ChatMessageDoc>> =
        safeSnapshotFlow(
            userId = userId,
            path = "users/$userId/chatThreads/$threadId/messages",
            upstream = db.collection("users").document(userId)
                .collection("chatThreads").document(threadId)
                .collection("messages")
                .orderBy("sequence", Query.Direction.ASCENDING)
                .snapshots()
                .map { it.toObjects(ChatMessageDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        )

    suspend fun ensureUserProfile(displayName: String, photoUrl: String?): Result<DailyStreakRewardResult?> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val today = DailyStreakCatalog.todayDateString()
            val snap = docRef.get().await()
            val cleanName = displayName.trim().ifBlank { "Creator" }.take(100)
            val cleanPhoto = photoUrl?.trim()?.take(500)?.takeIf { it.isNotEmpty() }
            val defaultCode = generateReferralCode(uid)

            val activeCode: String
            if (!snap.exists()) {
                activeCode = defaultCode
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "darkTheme" to true,
                    "themeAccent" to "indigo_cyan",
                    "appLanguage" to "en",
                    "rebelsBalance" to 100L,
                    "referralCode" to activeCode,
                    "totalReferrals" to 0L,
                    "streakCount" to 1L,
                    "bestStreak" to 1L,
                    "lastActiveDate" to today,
                    "lastStreakBonusRebels" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanPhoto != null) payload["photoUrl"] = cleanPhoto
                docRef.set(payload).await()
                docRef.collection("rebelsLedger").document().set(
                    mapOf(
                        "delta" to 100L,
                        "balanceAfter" to 100L,
                        "actionLabel" to "Welcome Starter Bonus",
                        "toolType" to "STARTER_BONUS",
                        "entryType" to "CREDIT",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                activeCode = snap.getString("referralCode")?.takeIf { it.length >= 4 } ?: defaultCode
                val existingName = snap.getString("displayName")?.takeIf { it.isNotBlank() } ?: cleanName
                val updates = mutableMapOf<String, Any>(
                    "displayName" to existingName,
                    "themeAccent" to (snap.getString("themeAccent") ?: "indigo_cyan"),
                    "appLanguage" to (snap.getString("appLanguage") ?: "en"),
                    "rebelsBalance" to (snap.getLong("rebelsBalance") ?: 100L),
                    "referralCode" to activeCode,
                    "totalReferrals" to (snap.getLong("totalReferrals") ?: 0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanPhoto != null) updates["photoUrl"] = cleanPhoto
                docRef.update(updates).await()
            }

            // Ensure referral lookup document exists
            val refDoc = db.collection("referrals").document(activeCode)
            val refSnap = refDoc.get().await()
            if (!refSnap.exists()) {
                refDoc.set(
                    mapOf(
                        "ownerUid" to uid,
                        "code" to activeCode,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val streakReward = claimDailyStreakInternal(uid)
            Result.success(streakReward)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun claimDailyStreakBonus(): Result<DailyStreakRewardResult?> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            Result.success(claimDailyStreakInternal(uid))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun claimDailyStreakInternal(uid: String): DailyStreakRewardResult? {
        val docRef = db.collection("users").document(uid)
        val today = DailyStreakCatalog.todayDateString()
        val yesterday = DailyStreakCatalog.yesterdayDateString()

        return db.runTransaction { tx ->
            val snap = tx.get(docRef)
            if (!snap.exists()) return@runTransaction null

            val lastRewardDate = snap.getString("lastStreakRewardDate")
            val prevActiveDate = snap.getString("lastActiveDate")
            if (lastRewardDate == today) {
                if (prevActiveDate != today) {
                    tx.update(
                        docRef,
                        mapOf(
                            "lastActiveDate" to today,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                return@runTransaction null
            }

            val prevStreak = (snap.getLong("streakCount") ?: 1L).coerceAtLeast(1L)
            val prevBest = (snap.getLong("bestStreak") ?: prevStreak).coerceAtLeast(prevStreak)
            val continued = prevActiveDate == yesterday
            val nextStreak = when {
                prevActiveDate == today -> prevStreak
                continued -> (prevStreak + 1L).coerceAtMost(100000L)
                else -> 1L
            }
            val nextBest = maxOf(prevBest, nextStreak).coerceAtMost(100000L)
            val bonusRebels = DailyStreakCatalog.rewardForStreakDay(nextStreak)
            val currentBalance = snap.getLong("rebelsBalance") ?: 100L
            val updatedBalance = (currentBalance + bonusRebels).coerceAtMost(10_000_000L)

            tx.update(
                docRef,
                mapOf(
                    "streakCount" to nextStreak,
                    "bestStreak" to nextBest,
                    "lastActiveDate" to today,
                    "lastStreakRewardDate" to today,
                    "lastStreakBonusRebels" to bonusRebels,
                    "rebelsBalance" to updatedBalance,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val ledgerRef = docRef.collection("rebelsLedger").document()
            tx.set(
                ledgerRef,
                mapOf(
                    "delta" to bonusRebels,
                    "balanceAfter" to updatedBalance,
                    "actionLabel" to "Day $nextStreak Login Streak Bonus",
                    "toolType" to "DAILY_STREAK",
                    "entryType" to "CREDIT",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            DailyStreakRewardResult(
                streakDay = nextStreak,
                bestStreak = nextBest,
                bonusRebels = bonusRebels,
                newBalance = updatedBalance,
                continuedStreak = continued
            )
        }.await()
    }

    suspend fun setDarkTheme(darkTheme: Boolean): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "darkTheme" to darkTheme,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfileInfo(displayName: String, bio: String): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val cleanName = displayName.trim().ifBlank { "Creator" }.take(100)
            val cleanBio = bio.trim().take(280)
            docRef.update(
                mapOf(
                    "displayName" to cleanName,
                    "bio" to cleanBio,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setThemeAccent(accentKey: String): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "themeAccent" to accentKey.trim().ifBlank { "indigo_cyan" }.take(40),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setAppLanguage(languageCode: String): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "appLanguage" to languageCode.trim().ifBlank { "en" }.take(16),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun spendRebels(
        cost: Long,
        actionLabel: String = "Studio Action",
        toolType: String = "STUDIO"
    ): Result<Long> {
        if (cost <= 0L) return Result.success(0L)
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val cleanLabel = actionLabel.trim().ifBlank { "Studio Action" }.take(140)
            val cleanTool = toolType.trim().ifBlank { "STUDIO" }.take(64)
            val nextBalance = db.runTransaction { tx ->
                val snap = tx.get(docRef)
                val current = snap.getLong("rebelsBalance") ?: 0L
                if (current < cost) {
                    throw IllegalStateException("Need $cost Rebels, but you have $current Rebels.")
                }
                val updated = current - cost
                tx.update(
                    docRef,
                    mapOf(
                        "rebelsBalance" to updated,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val ledgerRef = docRef.collection("rebelsLedger").document()
                tx.set(
                    ledgerRef,
                    mapOf(
                        "delta" to -cost,
                        "balanceAfter" to updated,
                        "actionLabel" to cleanLabel,
                        "toolType" to cleanTool,
                        "entryType" to "SPEND",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                updated
            }.await()
            Result.success(nextBalance)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun awardAdRebels(): Result<Long> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val nextBalance = db.runTransaction { tx ->
                val snap = tx.get(docRef)
                val current = snap.getLong("rebelsBalance") ?: 0L
                val updated = (current + AdConfig.VIDEO_AD_REWARD_REBELS).coerceAtMost(10_000_000L)
                tx.update(
                    docRef,
                    mapOf(
                        "rebelsBalance" to updated,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val ledgerRef = docRef.collection("rebelsLedger").document()
                tx.set(
                    ledgerRef,
                    mapOf(
                        "delta" to AdConfig.VIDEO_AD_REWARD_REBELS,
                        "balanceAfter" to updated,
                        "actionLabel" to "Video Ad Reward",
                        "toolType" to "REWARDED_AD",
                        "entryType" to "CREDIT",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                updated
            }.await()
            Result.success(nextBalance)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun claimReferralCode(rawCode: String): Result<Long> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val cleanCode = rawCode.trim().uppercase(Locale.US)
            if (cleanCode.length !in 4..20 || !cleanCode.matches(Regex("^[A-Z0-9\\-]+$"))) {
                return Result.failure(IllegalArgumentException("Enter a valid referral code (e.g. TP-ABC123)."))
            }

            val refDoc = db.collection("referrals").document(cleanCode).get().await()
            if (!refDoc.exists()) {
                return Result.failure(IllegalArgumentException("Referral code not found."))
            }
            val ownerUid = refDoc.getString("ownerUid")
            if (ownerUid == uid) {
                return Result.failure(IllegalArgumentException("You cannot redeem your own referral code."))
            }

            val userDocRef = db.collection("users").document(uid)
            docPath = userDocRef.path
            val nextBalance = db.runTransaction { tx ->
                val snap = tx.get(userDocRef)
                val alreadyReferred = snap.getString("referredBy")
                if (!alreadyReferred.isNullOrBlank()) {
                    throw IllegalStateException("You have already redeemed referral code $alreadyReferred.")
                }
                val currentBalance = snap.getLong("rebelsBalance") ?: 100L
                val currentRefs = snap.getLong("totalReferrals") ?: 0L
                val updatedBalance = (currentBalance + AdConfig.REFERRAL_REWARD_REBELS).coerceAtMost(10_000_000L)
                tx.update(
                    userDocRef,
                    mapOf(
                        "referredBy" to cleanCode,
                        "rebelsBalance" to updatedBalance,
                        "totalReferrals" to (currentRefs + 1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val ledgerRef = userDocRef.collection("rebelsLedger").document()
                tx.set(
                    ledgerRef,
                    mapOf(
                        "delta" to AdConfig.REFERRAL_REWARD_REBELS,
                        "balanceAfter" to updatedBalance,
                        "actionLabel" to "Referral Bonus ($cleanCode)",
                        "toolType" to "REFERRAL_BONUS",
                        "entryType" to "CREDIT",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                updatedBalance
            }.await()
            Result.success(nextBalance)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveGalleryAsset(
        title: String,
        assetCategory: GalleryCategory,
        sourceForge: String,
        folderName: String = "All Creations",
        prompt: String = "",
        previewText: String = "",
        thumbnailBase64: String? = null,
        payloadJson: String? = null,
        favorite: Boolean = false
    ): Result<Unit> {
        var docPath = "users/unknown/gallery"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("users").document(uid).collection("gallery")
            val docRef = colRef.document()
            docPath = docRef.path
            val payload = mutableMapOf<String, Any>(
                "title" to title.trim().ifBlank { "Untitled Creation" }.take(200),
                "assetCategory" to assetCategory.name,
                "sourceForge" to sourceForge.trim().ifBlank { "FORGE" }.take(64),
                "folderName" to folderName.trim().ifBlank { "All Creations" }.take(60),
                "prompt" to prompt.take(4000),
                "previewText" to previewText.take(20000),
                "favorite" to favorite,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val cleanThumb = thumbnailBase64?.takeIf { it.isNotBlank() && it.length <= 350_000 }
            val cleanJson = payloadJson?.takeIf { it.isNotBlank() && it.length <= 120_000 }
            if (cleanThumb != null) payload["thumbnailBase64"] = cleanThumb
            if (cleanJson != null) payload["payloadJson"] = cleanJson

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateGalleryAsset(assetId: String, title: String, folderName: String): Result<Unit> {
        var docPath = "users/unknown/gallery/$assetId"
        return try {
            val uid = requireUserId()
            require(assetId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("gallery").document(assetId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "title" to title.trim().ifBlank { "Untitled Creation" }.take(200),
                    "folderName" to folderName.trim().ifBlank { "All Creations" }.take(60),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleGalleryFavorite(assetId: String, favorite: Boolean): Result<Unit> {
        var docPath = "users/unknown/gallery/$assetId"
        return try {
            val uid = requireUserId()
            require(assetId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("gallery").document(assetId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "favorite" to favorite,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteGalleryAsset(assetId: String): Result<Unit> {
        var docPath = "users/unknown/gallery/$assetId"
        return try {
            val uid = requireUserId()
            require(assetId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("gallery").document(assetId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveNote(
        noteId: String? = null,
        title: String,
        content: String,
        sourceTool: String = "notes",
        pinned: Boolean = false,
        tags: List<String> = emptyList()
    ): Result<Unit> {
        var docPath = "users/unknown/notes"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().ifBlank { "Untitled Note" }.take(200)
            val cleanContent = content.take(50000)
            val cleanTool = sourceTool.trim().ifBlank { "notes" }.take(64)
            val cleanTags = tags.map { it.trim() }.filter { it.isNotEmpty() }.take(10)

            val colRef = db.collection("users").document(uid).collection("notes")
            if (noteId.isNullOrBlank()) {
                val docRef = colRef.document()
                docPath = docRef.path
                docRef.set(
                    mapOf(
                        "title" to cleanTitle,
                        "content" to cleanContent,
                        "sourceTool" to cleanTool,
                        "pinned" to pinned,
                        "tags" to cleanTags,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val docRef = colRef.document(noteId)
                docPath = docRef.path
                docRef.update(
                    mapOf(
                        "title" to cleanTitle,
                        "content" to cleanContent,
                        "sourceTool" to cleanTool,
                        "pinned" to pinned,
                        "tags" to cleanTags,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleNotePin(noteId: String, pinned: Boolean): Result<Unit> {
        var docPath = "users/unknown/notes/$noteId"
        return try {
            val uid = requireUserId()
            require(noteId.isNotBlank()) { "Note ID must not be blank" }
            val docRef = db.collection("users").document(uid).collection("notes").document(noteId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "pinned" to pinned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteNote(noteId: String): Result<Unit> {
        var docPath = "users/unknown/notes/$noteId"
        return try {
            val uid = requireUserId()
            require(noteId.isNotBlank()) { "Note ID must not be blank" }
            val docRef = db.collection("users").document(uid).collection("notes").document(noteId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveBrandKit(brandKit: BrandKit): Result<Unit> {
        var docPath = "users/unknown/brandKit/default"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("brandKit").document("default")
            docPath = docRef.path
            val snap = docRef.get().await()
            val cleanName = brandKit.brandName.trim().ifBlank { "My Studio Brand" }.take(100)
            val cleanTagline = brandKit.tagline.trim().take(300)
            val cleanAudience = brandKit.audience.trim().take(500)
            val cleanVoice = brandKit.voiceTone.trim().ifBlank { "Modern & clear" }.take(100)
            val cleanPrimary = brandKit.primaryHex.trim().let { if (it.length in 4..9) it else "#4F46E5" }
            val cleanAccent = brandKit.accentHex.trim().let { if (it.length in 4..9) it else "#22D3EE" }

            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "brandName" to cleanName,
                        "tagline" to cleanTagline,
                        "audience" to cleanAudience,
                        "voiceTone" to cleanVoice,
                        "primaryHex" to cleanPrimary,
                        "accentHex" to cleanAccent,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "brandName" to cleanName,
                        "tagline" to cleanTagline,
                        "audience" to cleanAudience,
                        "voiceTone" to cleanVoice,
                        "primaryHex" to cleanPrimary,
                        "accentHex" to cleanAccent,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveCustomStyle(style: CustomFontStyle): Result<Unit> {
        var docPath = "users/unknown/customStyles"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("customStyles").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "name" to style.name.trim().ifBlank { "Custom Pairing" }.take(100),
                    "headingFontKey" to style.headingFontKey.ifBlank { "space_grotesk" }.take(50),
                    "bodyFontKey" to style.bodyFontKey.ifBlank { "plus_jakarta_sans" }.take(50),
                    "fontSizeSp" to style.fontSizeSp.coerceIn(10L, 72L),
                    "letterSpacingSp" to style.letterSpacingSp.coerceIn(-4.0, 24.0),
                    "paletteKey" to style.paletteKey.ifBlank { "indigo_cyan" }.take(40),
                    "alignment" to TextAlignmentOption.fromRaw(style.alignment).name,
                    "sampleText" to style.sampleText.take(1000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomStyle(styleId: String): Result<Unit> {
        var docPath = "users/unknown/customStyles/$styleId"
        return try {
            val uid = requireUserId()
            require(styleId.isNotBlank()) { "Style ID must not be blank" }
            val docRef = db.collection("users").document(uid).collection("customStyles").document(styleId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addHistory(
        toolType: String,
        prompt: String,
        summary: String,
        favorite: Boolean = false
    ): Result<Unit> {
        var docPath = "users/unknown/history"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("history").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "toolType" to toolType.trim().ifBlank { "AI" }.take(64),
                    "prompt" to prompt.trim().ifBlank { "Prompt" }.take(4000),
                    "summary" to summary.take(20000),
                    "favorite" to favorite,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleHistoryFavorite(historyId: String, favorite: Boolean): Result<Unit> {
        var docPath = "users/unknown/history/$historyId"
        return try {
            val uid = requireUserId()
            require(historyId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("history").document(historyId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "favorite" to favorite,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteHistory(historyId: String): Result<Unit> {
        var docPath = "users/unknown/history/$historyId"
        return try {
            val uid = requireUserId()
            require(historyId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("history").document(historyId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveDeck(
        deckId: String? = null,
        title: String,
        themeKey: String,
        slides: List<String>
    ): Result<Unit> {
        var docPath = "users/unknown/decks"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().ifBlank { "Carousel Deck" }.take(200)
            val cleanTheme = themeKey.trim().ifBlank { "indigo_cyan" }.take(40)
            val cleanSlides = slides.map { it.take(1000) }.take(20)
            val colRef = db.collection("users").document(uid).collection("decks")
            if (deckId.isNullOrBlank()) {
                val docRef = colRef.document()
                docPath = docRef.path
                docRef.set(
                    mapOf(
                        "title" to cleanTitle,
                        "themeKey" to cleanTheme,
                        "slides" to cleanSlides,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val docRef = colRef.document(deckId)
                docPath = docRef.path
                docRef.update(
                    mapOf(
                        "title" to cleanTitle,
                        "themeKey" to cleanTheme,
                        "slides" to cleanSlides,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteDeck(deckId: String): Result<Unit> {
        var docPath = "users/unknown/decks/$deckId"
        return try {
            val uid = requireUserId()
            require(deckId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("decks").document(deckId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createChatThread(
        title: String,
        preview: String = ""
    ): Result<String> {
        var docPath = "users/unknown/chatThreads"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("users").document(uid).collection("chatThreads")
            val docRef = colRef.document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "title" to title.trim().ifBlank { "New Texpark Chat" }.take(140),
                    "preview" to preview.trim().take(300),
                    "messageCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun appendChatMessage(
        threadId: String,
        role: String,
        text: String,
        hasImage: Boolean,
        sequence: Long
    ): Result<String> {
        var docPath = "users/unknown/chatThreads/$threadId/messages"
        return try {
            val uid = requireUserId()
            require(threadId.isNotBlank()) { "Thread ID must not be blank" }
            val normalizedRole = if (role == "user") "user" else "model"
            val msgCol = db.collection("users").document(uid)
                .collection("chatThreads").document(threadId)
                .collection("messages")
            val msgRef = msgCol.document()
            docPath = msgRef.path
            msgRef.set(
                mapOf(
                    "role" to normalizedRole,
                    "text" to text.take(20000),
                    "hasImage" to hasImage,
                    "sequence" to sequence.coerceIn(0L, 100000L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(msgRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateChatThreadSummary(
        threadId: String,
        title: String? = null,
        preview: String,
        messageCount: Long
    ): Result<Unit> {
        var docPath = "users/unknown/chatThreads/$threadId"
        return try {
            val uid = requireUserId()
            require(threadId.isNotBlank()) { "Thread ID must not be blank" }
            val docRef = db.collection("users").document(uid)
                .collection("chatThreads").document(threadId)
            docPath = docRef.path
            val updates = mutableMapOf<String, Any>(
                "preview" to preview.trim().take(300),
                "messageCount" to messageCount.coerceIn(0L, 10000L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!title.isNullOrBlank()) {
                updates["title"] = title.trim().take(140)
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteChatThread(threadId: String): Result<Unit> {
        var docPath = "users/unknown/chatThreads/$threadId"
        return try {
            val uid = requireUserId()
            require(threadId.isNotBlank()) { "Thread ID must not be blank" }
            val threadRef = db.collection("users").document(uid)
                .collection("chatThreads").document(threadId)
            val messagesSnap = threadRef.collection("messages").get().await()
            if (!messagesSnap.isEmpty) {
                val chunks = messagesSnap.documents.chunked(400)
                for (chunk in chunks) {
                    val batch = db.batch()
                    for (doc in chunk) {
                        batch.delete(doc.reference)
                    }
                    batch.commit().await()
                }
            }
            docPath = threadRef.path
            threadRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
