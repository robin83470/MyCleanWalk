package com.example.mycleanwalk.data.remote

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.mycleanwalk.data.local.AppDatabase
import com.example.mycleanwalk.data.local.toEntity
import com.example.mycleanwalk.data.local.toPost
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.CancellationException
import java.util.concurrent.TimeUnit

class CleanWalkSyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val client = SupabaseClientProvider.create() ?: return Result.success()
        val dao = AppDatabase.getInstance(applicationContext).cleanWalkDao()

        return try {
            client.auth.awaitInitialization()
            val userId = client.auth.currentUserOrNull()?.id ?: return Result.success()

            for (entity in dao.getPendingPosts()) {
                if (entity.id.startsWith("sample-")) {
                    dao.deletePost(entity.id)
                    continue
                }
                if (entity.isDeleted) {
                    if (entity.organizerId == userId) {
                        client.from(POSTS_TABLE).delete {
                            filter { eq("id", entity.id) }
                        }
                    }
                    dao.deletePost(entity.id)
                    continue
                }

                val post = entity.toPost()
                var imageUrl = post.imageUri
                if (post.organizerId == userId) {
                    if (imageUrl?.startsWith("content://") == true) {
                        imageUrl = uploadEvidence(client, post.id, userId, Uri.parse(imageUrl))
                    }
                    client.from(POSTS_TABLE).upsert(post.toRemote(imageUrl))
                }

                val remoteParticipants = client.from(PARTICIPANTS_TABLE)
                    .select {
                        filter { eq("post_id", post.id) }
                    }
                    .decodeList<RemoteParticipant>()
                val isParticipating = userId in post.participantIds
                val isRemotelyParticipating = remoteParticipants.any { it.userId == userId }

                if (isParticipating && !isRemotelyParticipating) {
                    client.from(PARTICIPANTS_TABLE).insert(RemoteParticipant(post.id, userId))
                } else if (!isParticipating && isRemotelyParticipating) {
                    client.from(PARTICIPANTS_TABLE).delete {
                        filter {
                            eq("post_id", post.id)
                            eq("user_id", userId)
                        }
                    }
                }
                dao.markPostSynced(post.id, imageUrl)
            }

            downloadRemotePosts(client, dao)
            Result.success()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (exception: Exception) {
            Log.e(TAG, "Clean Walk synchronization failed", exception)
            Result.retry()
        }
    }

    private suspend fun uploadEvidence(
        client: io.github.jan.supabase.SupabaseClient,
        postId: String,
        userId: String,
        uri: Uri
    ): String {
        val bytes = applicationContext.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Could not read the local evidence image.")
        val path = "$userId/$postId.jpg"
        val bucket = client.storage.from(EVIDENCE_BUCKET)
        bucket.upload(path, bytes) {
            upsert = true
        }
        return bucket.publicUrl(path)
    }

    private suspend fun downloadRemotePosts(client: io.github.jan.supabase.SupabaseClient, dao: com.example.mycleanwalk.data.local.CleanWalkDao) {
        val remotePosts = client.from(POSTS_TABLE)
            .select()
            .decodeList<RemoteCleanWalk>()
        val remoteParticipants = client.from(PARTICIPANTS_TABLE)
            .select()
            .decodeList<RemoteParticipant>()
            .groupBy(RemoteParticipant::postId)

        for (remote in remotePosts) {
            val local = dao.getPostById(remote.id)
            if (local != null && !local.isSynced) continue

            val participants = remoteParticipants[remote.id].orEmpty().map(RemoteParticipant::userId)
            val post = remote.toPost(participants)
            dao.insertPost(post.toEntity().copy(isSynced = true, isDeleted = false))
        }
    }

    private fun com.example.mycleanwalk.data.model.CleanWalkPost.toRemote(
        imageUrl: String?
    ) = RemoteCleanWalk(
        id = id,
        title = title,
        description = description,
        locationName = locationName,
        latitude = latitude,
        longitude = longitude,
        date = date,
        organizerId = organizerId,
        organizerName = organizerName,
        imagePath = imageUrl,
        createdAt = createdAt
    )

    private fun RemoteCleanWalk.toPost(participantIds: List<String>) =
        com.example.mycleanwalk.data.model.CleanWalkPost(
            id = id,
            title = title,
            description = description,
            locationName = locationName,
            latitude = latitude,
            longitude = longitude,
            date = date,
            organizerId = organizerId,
            organizerName = organizerName,
            participantIds = participantIds,
            imageUri = imagePath,
            createdAt = createdAt,
            isSynced = true
        )

    companion object {
        private const val TAG = "CleanWalkSyncWorker"
        private const val POSTS_TABLE = "clean_walk_posts"
        private const val PARTICIPANTS_TABLE = "clean_walk_participants"
        private const val EVIDENCE_BUCKET = "clean-walk-evidence"
    }
}

object CleanWalkSyncScheduler {
    private const val UNIQUE_WORK_NAME = "clean-walk-synchronization"

    fun schedule(context: Context) {
        if (!SupabaseClientProvider.isConfigured) return

        val request = OneTimeWorkRequestBuilder<CleanWalkSyncWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .setInputData(workDataOf("trigger" to "local-change"))
            .build()

        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            UNIQUE_WORK_NAME,
            ExistingWorkPolicy.APPEND_OR_REPLACE,
            request
        )
    }
}
