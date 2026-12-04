package com.example.mycleanwalk.data.local

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface CleanWalkDao {

    @Query("SELECT * FROM clean_walk_posts WHERE isDeleted = 0 ORDER BY createdAt DESC")
    fun getAllPosts(): LiveData<List<CleanWalkEntity>>

    @Query("SELECT * FROM clean_walk_posts WHERE id = :postId")
    suspend fun getPostById(postId: String): CleanWalkEntity?

    @Query("SELECT * FROM clean_walk_posts WHERE id = :postId AND isDeleted = 0")
    fun observePostById(postId: String): LiveData<CleanWalkEntity?>

    @Query("SELECT COUNT(*) FROM clean_walk_posts WHERE isDeleted = 0")
    suspend fun getPostCount(): Int

    @Query("DELETE FROM clean_walk_posts WHERE id LIKE 'sample-%'")
    suspend fun deleteSamplePosts()

    @Query("SELECT * FROM clean_walk_posts WHERE isSynced = 0")
    suspend fun getPendingPosts(): List<CleanWalkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPost(post: CleanWalkEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPosts(posts: List<CleanWalkEntity>)

    @Update
    suspend fun updatePost(post: CleanWalkEntity)

    @Query(
        "UPDATE clean_walk_posts SET isSynced = 1, imageUri = COALESCE(:imageUri, imageUri) " +
            "WHERE id = :postId"
    )
    suspend fun markPostSynced(postId: String, imageUri: String? = null)

    @Query("UPDATE clean_walk_posts SET isDeleted = 1, isSynced = 0 WHERE id = :postId")
    suspend fun markPostDeleted(postId: String)

    @Query("DELETE FROM clean_walk_posts WHERE id = :postId")
    suspend fun deletePost(postId: String)
}
