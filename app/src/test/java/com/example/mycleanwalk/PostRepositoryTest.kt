package com.example.mycleanwalk

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.example.mycleanwalk.data.local.CleanWalkDao
import com.example.mycleanwalk.data.local.CleanWalkEntity
import com.example.mycleanwalk.data.local.toEntity
import com.example.mycleanwalk.data.model.Resource
import com.example.mycleanwalk.data.model.User
import com.example.mycleanwalk.data.repository.PostRepository
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PostRepositoryTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    @Test
    fun createPostStoresPostLocallyAndAddsOrganizerAsParticipant() = runBlocking {
        val dao = FakeCleanWalkDao()
        val repository = PostRepository(dao)
        repository.postsLiveData.observeForever {}
        val organizer = newUser()

        val result = repository.createPost(
            "  Cleanup  ",
            "  Bring gloves  ",
            "  Chapultepec  ",
            "  Saturday  ",
            organizer
        )

        assertTrue(result is Resource.Success)
        val post = (result as Resource.Success).data
        assertEquals("Cleanup", post.title)
        assertEquals("Bring gloves", post.description)
        assertEquals("Chapultepec", post.locationName)
        assertEquals("Saturday", post.date)
        assertEquals(organizer.id, post.organizerId)
        assertTrue(organizer.id in post.participantIds)
        assertFalse(dao.getPostById(post.id)!!.isSynced)
    }

    @Test
    fun createPostRejectsBlankRequiredFields() = runBlocking {
        val repository = PostRepository(FakeCleanWalkDao())
        val organizer = newUser()

        assertTrue(repository.createPost("", "Description", "Location", "Date", organizer) is Resource.Error)
        assertTrue(repository.createPost("Title", " ", "Location", "Date", organizer) is Resource.Error)
        assertTrue(repository.createPost("Title", "Description", "", "Date", organizer) is Resource.Error)
        assertTrue(repository.createPost("Title", "Description", "Location", " ", organizer) is Resource.Error)
        assertTrue(repository.postsLiveData.value.orEmpty().isEmpty())
    }

    @Test
    fun organizerCanUpdateAndDeleteOwnPost() = runBlocking {
        val dao = FakeCleanWalkDao()
        val repository = PostRepository(dao)
        repository.postsLiveData.observeForever {}
        val organizer = newUser()
        val post = createPost(repository, organizer)
        dao.markPostSynced(post.id)

        val updateResult = repository.updatePost(
            post.id,
            "Updated title",
            "Updated description",
            "Updated location",
            "Updated date",
            organizer
        )

        assertTrue(updateResult is Resource.Success)
        assertEquals("Updated title", repository.getPostById(post.id)?.title)
        assertFalse(dao.getPostById(post.id)!!.isSynced)
        dao.markPostSynced(post.id)

        val deleteResult = repository.deletePost(post.id, organizer)
        assertTrue(deleteResult is Resource.Success)
        assertTrue(dao.getPostById(post.id)!!.isDeleted)
        assertNull(repository.postsLiveData.value?.find { it.id == post.id })
    }

    @Test
    fun anotherUserCannotUpdateOrDeletePost() = runBlocking {
        val dao = FakeCleanWalkDao()
        val repository = PostRepository(dao)
        val organizer = newUser()
        val otherUser = newUser()
        val post = createPost(repository, organizer)

        val updateResult = repository.updatePost(
            post.id,
            "Unauthorized title",
            "Description",
            "Location",
            "Date",
            otherUser
        )
        val deleteResult = repository.deletePost(post.id, otherUser)

        assertTrue(updateResult is Resource.Error)
        assertTrue(deleteResult is Resource.Error)
        assertEquals(post.copy(isSynced = false), repository.getPostById(post.id))
    }

    @Test
    fun getPostsForUserIncludesCreatedAndJoinedPostsOnly() = runBlocking {
        val repository = PostRepository(FakeCleanWalkDao())
        repository.postsLiveData.observeForever {}
        val user = newUser()
        val otherOrganizer = newUser()
        val unrelatedOrganizer = newUser()
        val createdPost = createPost(repository, user)
        val joinedPost = createPost(repository, otherOrganizer)
        val unrelatedPost = createPost(repository, unrelatedOrganizer)
        repository.toggleParticipation(joinedPost.id, user.id)

        val userPostIds = repository.postsLiveData.value
            .orEmpty()
            .filter { it.organizerId == user.id || user.id in it.participantIds }
            .map { it.id }
            .toSet()

        assertTrue(createdPost.id in userPostIds)
        assertTrue(joinedPost.id in userPostIds)
        assertFalse(unrelatedPost.id in userPostIds)
    }

    @Test
    fun userCanCancelParticipationAndPostDisappearsFromTheirList() = runBlocking {
        val repository = PostRepository(FakeCleanWalkDao())
        repository.postsLiveData.observeForever {}
        val organizer = newUser()
        val participant = newUser()
        val post = createPost(repository, organizer)
        repository.toggleParticipation(post.id, participant.id)

        val result = repository.cancelParticipation(post.id, participant.id)

        assertTrue(result is Resource.Success)
        assertFalse(participant.id in repository.getPostById(post.id)?.participantIds.orEmpty())
    }

    @Test
    fun toggleParticipationJoinsAndLeavesPost() = runBlocking {
        val repository = PostRepository(FakeCleanWalkDao())
        val organizer = newUser()
        val participant = newUser()
        val post = createPost(repository, organizer)

        val joined = repository.toggleParticipation(post.id, participant.id)
        assertTrue(joined is Resource.Success)
        assertTrue(participant.id in (joined as Resource.Success).data.participantIds)

        val left = repository.toggleParticipation(post.id, participant.id)
        assertTrue(left is Resource.Success)
        assertFalse(participant.id in (left as Resource.Success).data.participantIds)
    }

    private suspend fun createPost(repository: PostRepository, organizer: User) =
        (repository.createPost(
            "Title",
            "Description",
            "Location",
            "Date",
            organizer
        ) as Resource.Success).data

    private fun newUser() = User(
        id = UUID.randomUUID().toString(),
        name = "Test organizer",
        email = "${UUID.randomUUID()}@example.test"
    )

    private class FakeCleanWalkDao : CleanWalkDao {
        private val entities = linkedMapOf<String, CleanWalkEntity>()
        private val allPosts = MutableLiveData<List<CleanWalkEntity>>().apply { value = emptyList() }

        override fun getAllPosts(): LiveData<List<CleanWalkEntity>> = allPosts

        override suspend fun getPostById(postId: String): CleanWalkEntity? = entities[postId]

        override fun observePostById(postId: String): LiveData<CleanWalkEntity?> {
            val post = MutableLiveData<CleanWalkEntity?>()
            post.value = entities[postId]?.takeUnless { it.isDeleted }
            return post
        }

        override suspend fun getPostCount(): Int = entities.values.count { !it.isDeleted }

        override suspend fun deleteSamplePosts() {
            entities.keys.filter { it.startsWith("sample-") }.forEach(entities::remove)
            publish()
        }

        override suspend fun getPendingPosts(): List<CleanWalkEntity> =
            entities.values.filter { !it.isSynced }

        override suspend fun insertPost(post: CleanWalkEntity) {
            entities[post.id] = post
            publish()
        }

        override suspend fun insertPosts(posts: List<CleanWalkEntity>) {
            posts.forEach { entities[it.id] = it }
            publish()
        }

        override suspend fun updatePost(post: CleanWalkEntity) {
            entities[post.id] = post
            publish()
        }

        override suspend fun markPostSynced(postId: String, imageUri: String?) {
            entities[postId]?.let { entities[postId] = it.copy(isSynced = true) }
            publish()
        }

        override suspend fun markPostDeleted(postId: String) {
            entities[postId]?.let { entities[postId] = it.copy(isDeleted = true, isSynced = false) }
            publish()
        }

        override suspend fun deletePost(postId: String) {
            entities.remove(postId)
            publish()
        }

        private fun publish() {
            allPosts.value = entities.values
                .filterNot { it.isDeleted }
                .sortedByDescending { it.createdAt }
        }
    }
}
