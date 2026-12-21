package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.AssetStatus
import com.example.data.model.Campaign
import com.example.data.model.LibraryAsset
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class EclipseRepository(private val db: FirebaseFirestore) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        ),
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to access your Eclipse Studio workspace.")

    fun observeCampaigns(userId: String): Flow<List<Campaign>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId/campaigns"
        emitAll(
            db.collection("users").document(userId).collection("campaigns")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Campaign::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    fun observeAssets(userId: String): Flow<List<LibraryAsset>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId/assets"
        emitAll(
            db.collection("users").document(userId).collection("assets")
                .snapshots()
                .map { snap ->
                    snap.toObjects(LibraryAsset::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    suspend fun saveCampaign(campaign: Campaign): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/campaigns"
        return try {
            val uid = requireUserId()
            val col = db.collection("users").document(uid).collection("campaigns")
            if (campaign.id.isBlank() || campaign.id.startsWith("tpl_")) {
                val docRef = col.document()
                docPath = docRef.path
                docRef.set(campaign.toCreateMap(uid)).await()
                Result.success(docRef.id)
            } else {
                val docRef = col.document(campaign.id)
                docPath = docRef.path
                docRef.update(campaign.toUpdateMap()).await()
                Result.success(docRef.id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateCampaignProgress(campaignId: String, raisedAmount: Double): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/campaigns/$campaignId"
        return try {
            val uid = requireUserId()
            require(campaignId.isNotBlank()) { "Campaign ID required." }
            val docRef = db.collection("users").document(uid).collection("campaigns").document(campaignId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "raisedAmount" to raisedAmount.coerceIn(0.0, 100_000_000.0),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCampaign(campaignId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/campaigns/$campaignId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("campaigns").document(campaignId)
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

    suspend fun createAsset(asset: LibraryAsset): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/assets"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("assets").document()
            docPath = docRef.path
            docRef.set(asset.toCreateMap(uid)).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateAssetCopy(
        assetId: String,
        title: String,
        hook: String,
        caption: String,
        cta: String,
        hashtags: List<String>,
        platformPresetId: String,
        status: AssetStatus,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/assets/$assetId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("assets").document(assetId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "title" to title.trim().take(140).ifEmpty { "Untitled Asset" },
                    "hook" to hook.trim().take(400),
                    "caption" to caption.trim().take(5000),
                    "cta" to cta.trim().take(240),
                    "hashtags" to hashtags.map { it.trim().take(60) }.filter { it.isNotEmpty() }.take(20),
                    "platformPresetId" to platformPresetId.take(64),
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markAssetShared(assetId: String, platformKey: String, existingPlatforms: List<String>): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/assets/$assetId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("assets").document(assetId)
            docPath = docRef.path
            val updated = (existingPlatforms + platformKey).distinct().takeLast(8)
            docRef.update(
                mapOf(
                    "status" to AssetStatus.SHARED.name,
                    "sharedPlatforms" to updated,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAsset(assetId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/assets/$assetId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("assets").document(assetId)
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
}
