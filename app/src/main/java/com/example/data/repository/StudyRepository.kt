package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.CefrLevel
import com.example.data.model.CuratedCatalog
import com.example.data.model.EnglishSkill
import com.example.data.model.Flashcard
import com.example.data.model.ResearchMethod
import com.example.data.model.ResearchStrand
import com.example.data.model.ResourceMediaType
import com.example.data.model.ResourceStatus
import com.example.data.model.SkillGoal
import com.example.data.model.StudyResource
import com.example.data.model.StudySession
import com.example.data.model.UserProfile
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
import kotlin.math.max
import kotlin.math.roundToLong

class StudyRepository(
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

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error -> handleFlowError(error, OperationType.GET, path, uid) }
        )
    }

    fun observeSkillGoals(userId: String): Flow<List<SkillGoal>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid/skillGoals"
        emitAll(
            userDoc(uid).collection("skillGoals").snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SkillGoal::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> handleFlowError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeResources(userId: String): Flow<List<StudyResource>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid/resources"
        emitAll(
            userDoc(uid).collection("resources").snapshots()
                .map { snapshot ->
                    snapshot.toObjects(StudyResource::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> handleFlowError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeStudySessions(userId: String): Flow<List<StudySession>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid/studySessions"
        emitAll(
            userDoc(uid).collection("studySessions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(300)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(StudySession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> handleFlowError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeFlashcards(userId: String): Flow<List<Flashcard>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid/flashcards"
        emitAll(
            userDoc(uid).collection("flashcards").snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Flashcard::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> handleFlowError(error, OperationType.LIST, path, uid) }
        )
    }

    private fun handleFlowError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        uid: String
    ): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    suspend fun ensureUserWorkspaceInitialized(
        userId: String,
        displayName: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val profileSnap = userDoc(uid).get().await()
            if (profileSnap.exists()) {
                return Result.success(Unit)
            }

            val safeName = displayName.trim().ifBlank { "متعلم الإنجليزية" }.take(80)
            val batch = db.batch()
            val nowTs = FieldValue.serverTimestamp()

            batch.set(
                userDoc(uid),
                mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "cefrLevel" to CefrLevel.B1_B2.code,
                    "dailyGoalMinutes" to 45L,
                    "createdAt" to nowTs,
                    "updatedAt" to nowTs
                )
            )

            EnglishSkill.entries.forEach { skill ->
                batch.set(
                    userDoc(uid).collection("skillGoals").document(skill.docId),
                    mapOf(
                        "skillType" to skill.name,
                        "weeklyTargetMinutes" to skill.defaultWeeklyMinutes,
                        "loggedMinutes" to 0L,
                        "completedResourcesCount" to 0L,
                        "sessionsCount" to 0L,
                        "createdAt" to nowTs,
                        "updatedAt" to nowTs
                    )
                )
            }

            CuratedCatalog.seedResources.forEach { res ->
                batch.set(
                    userDoc(uid).collection("resources").document(res.docId),
                    mapOf(
                        "title" to res.title.take(120),
                        "url" to res.url.take(500),
                        "skillType" to res.skill.name,
                        "researchMethod" to res.method.name,
                        "cefrLevel" to res.cefr.code,
                        "status" to ResourceStatus.SAVED.name,
                        "notes" to res.notes.take(600),
                        "minutesSpent" to 0L,
                        "curatedFlag" to true,
                        "createdAt" to nowTs,
                        "updatedAt" to nowTs
                    )
                )
            }

            val nowMs = System.currentTimeMillis()
            CuratedCatalog.seedFlashcards.forEach { card ->
                batch.set(
                    userDoc(uid).collection("flashcards").document(card.docId),
                    mapOf(
                        "frontEnglish" to card.frontEnglish.take(160),
                        "backArabic" to card.backArabic.take(240),
                        "exampleSentence" to card.exampleSentence.take(300),
                        "skillType" to card.skill.name,
                        "intervalDays" to 0L,
                        "repetitions" to 0L,
                        "easeFactor" to 2.5,
                        "nextReviewEpochMs" to nowMs,
                        "createdAt" to nowTs,
                        "updatedAt" to nowTs
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        userId: String,
        displayName: String,
        cefrLevel: CefrLevel,
        dailyGoalMinutes: Long
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanName = displayName.trim().take(80)
            require(cleanName.isNotEmpty()) { "الاسم مطلوب" }
            val clampedGoal = dailyGoalMinutes.coerceIn(5L, 360L)
            userDoc(uid).update(
                mapOf(
                    "displayName" to cleanName,
                    "cefrLevel" to cefrLevel.code,
                    "dailyGoalMinutes" to clampedGoal,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSkillWeeklyTarget(
        userId: String,
        skill: EnglishSkill,
        weeklyTargetMinutes: Long
    ): Result<Unit> {
        val path = "users/$userId/skillGoals/${skill.docId}"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val clamped = weeklyTargetMinutes.coerceIn(10L, 2000L)
            userDoc(uid).collection("skillGoals").document(skill.docId).update(
                mapOf(
                    "weeklyTargetMinutes" to clamped,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addCustomResource(
        userId: String,
        title: String,
        url: String,
        skill: EnglishSkill,
        method: ResearchMethod,
        cefrLevel: CefrLevel,
        notes: String,
        mediaType: ResourceMediaType = ResourceMediaType.WEB_LINK,
        localUri: String = "",
        totalUnits: Long = 0L
    ): Result<Unit> {
        var path = "users/$userId/resources"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.isNotEmpty()) { "عنوان المصدر مطلوب" }
            val docRef = userDoc(uid).collection("resources").document()
            path = docRef.path
            val nowTs = FieldValue.serverTimestamp()
            docRef.set(
                mapOf(
                    "title" to cleanTitle,
                    "url" to url.trim().take(500),
                    "skillType" to skill.name,
                    "researchMethod" to method.name,
                    "cefrLevel" to cefrLevel.code,
                    "status" to ResourceStatus.SAVED.name,
                    "notes" to notes.trim().take(600),
                    "minutesSpent" to 0L,
                    "curatedFlag" to false,
                    "mediaType" to mediaType.name,
                    "localUri" to localUri.trim().take(600),
                    "currentUnit" to 0L,
                    "totalUnits" to totalUnits.coerceIn(0L, 100000L),
                    "createdAt" to nowTs,
                    "updatedAt" to nowTs
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateResourceProgress(
        userId: String,
        resourceId: String,
        currentUnit: Long,
        totalUnits: Long? = null
    ): Result<Unit> {
        val path = "users/$userId/resources/$resourceId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(resourceId.isNotBlank())
            val clampedCurrent = currentUnit.coerceIn(0L, 100000L)
            val updates = mutableMapOf<String, Any>(
                "currentUnit" to clampedCurrent,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (totalUnits != null) {
                updates["totalUnits"] = totalUnits.coerceIn(0L, 100000L)
            }
            userDoc(uid).collection("resources").document(resourceId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateResourceStatus(
        userId: String,
        resource: StudyResource,
        newStatus: ResourceStatus
    ): Result<Unit> {
        val path = "users/$userId/resources/${resource.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(resource.id.isNotBlank())

            val oldStatus = ResourceStatus.fromRaw(resource.status)
            if (oldStatus == newStatus) return Result.success(Unit)

            val skill = EnglishSkill.fromRaw(resource.skillType)
            val deltaCompleted = when {
                oldStatus != ResourceStatus.COMPLETED && newStatus == ResourceStatus.COMPLETED -> 1L
                oldStatus == ResourceStatus.COMPLETED && newStatus != ResourceStatus.COMPLETED -> -1L
                else -> 0L
            }

            val nowTs = FieldValue.serverTimestamp()
            val batch = db.batch()
            val resRef = userDoc(uid).collection("resources").document(resource.id)
            batch.update(
                resRef,
                mapOf(
                    "status" to newStatus.name,
                    "updatedAt" to nowTs
                )
            )
            if (deltaCompleted != 0L) {
                val goalRef = userDoc(uid).collection("skillGoals").document(skill.docId)
                batch.update(
                    goalRef,
                    mapOf(
                        "completedResourcesCount" to FieldValue.increment(deltaCompleted),
                        "updatedAt" to nowTs
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteResource(
        userId: String,
        resource: StudyResource
    ): Result<Unit> {
        val path = "users/$userId/resources/${resource.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(resource.id.isNotBlank())

            val batch = db.batch()
            val resRef = userDoc(uid).collection("resources").document(resource.id)
            batch.delete(resRef)
            if (ResourceStatus.fromRaw(resource.status) == ResourceStatus.COMPLETED) {
                val skill = EnglishSkill.fromRaw(resource.skillType)
                val goalRef = userDoc(uid).collection("skillGoals").document(skill.docId)
                batch.update(
                    goalRef,
                    mapOf(
                        "completedResourcesCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun logStudySession(
        userId: String,
        skill: EnglishSkill,
        strand: ResearchStrand,
        durationMinutes: Long,
        resourceId: String?,
        resourceTitle: String,
        takeaway: String
    ): Result<Unit> {
        var path = "users/$userId/studySessions"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val clampedMinutes = durationMinutes.coerceIn(1L, 360L)
            val nowTs = FieldValue.serverTimestamp()
            val batch = db.batch()

            val sessionRef = userDoc(uid).collection("studySessions").document()
            path = sessionRef.path
            batch.set(
                sessionRef,
                mapOf(
                    "skillType" to skill.name,
                    "strandType" to strand.name,
                    "durationMinutes" to clampedMinutes,
                    "resourceTitle" to resourceTitle.trim().take(120),
                    "takeaway" to takeaway.trim().take(400),
                    "createdAt" to nowTs,
                    "updatedAt" to nowTs
                )
            )

            val goalRef = userDoc(uid).collection("skillGoals").document(skill.docId)
            batch.update(
                goalRef,
                mapOf(
                    "loggedMinutes" to FieldValue.increment(clampedMinutes),
                    "sessionsCount" to FieldValue.increment(1L),
                    "updatedAt" to nowTs
                )
            )

            if (!resourceId.isNullOrBlank()) {
                val resRef = userDoc(uid).collection("resources").document(resourceId)
                batch.update(
                    resRef,
                    mapOf(
                        "minutesSpent" to FieldValue.increment(clampedMinutes),
                        "updatedAt" to nowTs
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addFlashcard(
        userId: String,
        frontEnglish: String,
        backArabic: String,
        exampleSentence: String,
        skill: EnglishSkill
    ): Result<Unit> {
        var path = "users/$userId/flashcards"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanFront = frontEnglish.trim().take(160)
            val cleanBack = backArabic.trim().take(240)
            require(cleanFront.isNotEmpty() && cleanBack.isNotEmpty()) {
                "يرجى إدخال العبارة الإنجليزية والمعنى"
            }
            val docRef = userDoc(uid).collection("flashcards").document()
            path = docRef.path
            val nowTs = FieldValue.serverTimestamp()
            docRef.set(
                mapOf(
                    "frontEnglish" to cleanFront,
                    "backArabic" to cleanBack,
                    "exampleSentence" to exampleSentence.trim().take(300),
                    "skillType" to skill.name,
                    "intervalDays" to 0L,
                    "repetitions" to 0L,
                    "easeFactor" to 2.5,
                    "nextReviewEpochMs" to System.currentTimeMillis(),
                    "createdAt" to nowTs,
                    "updatedAt" to nowTs
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * SM-2 Spaced Repetition review scheduling:
     * quality = 1 (Hard / Reset), 3 (Good), 5 (Easy)
     */
    suspend fun reviewFlashcard(
        userId: String,
        card: Flashcard,
        quality: Int
    ): Result<Unit> {
        val path = "users/$userId/flashcards/${card.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(card.id.isNotBlank())

            val q = quality.coerceIn(0, 5)
            val currentEase = card.easeFactor.coerceIn(1.3, 4.0)
            val nextEase = (currentEase + (0.1 - (5 - q) * (0.08 + (5 - q) * 0.02))).coerceIn(1.3, 4.0)

            val (nextReps, nextIntervalDays) = if (q < 3) {
                0L to 1L
            } else {
                val reps = (card.repetitions + 1L).coerceAtMost(1000L)
                val interval = when (reps) {
                    1L -> 1L
                    2L -> 3L
                    else -> max(1L, (card.intervalDays * nextEase).roundToLong()).coerceAtMost(3650L)
                }
                reps to interval
            }

            val nextReviewMs = System.currentTimeMillis() + nextIntervalDays * 86_400_000L

            userDoc(uid).collection("flashcards").document(card.id).update(
                mapOf(
                    "intervalDays" to nextIntervalDays,
                    "repetitions" to nextReps,
                    "easeFactor" to nextEase,
                    "nextReviewEpochMs" to nextReviewMs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteFlashcard(userId: String, cardId: String): Result<Unit> {
        val path = "users/$userId/flashcards/$cardId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(cardId.isNotBlank())
            userDoc(uid).collection("flashcards").document(cardId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
