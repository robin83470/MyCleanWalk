package com.example.mycleanwalk

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mycleanwalk.data.local.AppDatabase
import com.example.mycleanwalk.data.local.CleanWalkEntity
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.Assert.assertEquals

/**
 * Instrumented test, which will execute on an Android device.
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
@RunWith(AndroidJUnit4::class)
class ExampleInstrumentedTest {
    @Test
    fun useAppContext() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("com.example.mycleanwalk", appContext.packageName)
    }

    @Test
    fun localPostsSurviveDatabaseRecreation() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "clean_walk_persistence_test"
        context.deleteDatabase(databaseName)

        try {
            val firstDatabase = Room.databaseBuilder(
                context,
                AppDatabase::class.java,
                databaseName
            ).build()
            val post = CleanWalkEntity(
                id = "offline-post",
                title = "Offline cleanup",
                description = "Test local persistence",
                locationName = "Chapultepec",
                date = "Saturday",
                organizerId = "test-user",
                organizerName = "Test user",
                isSynced = false
            )
            firstDatabase.cleanWalkDao().insertPost(post)
            firstDatabase.close()

            val reopenedDatabase = Room.databaseBuilder(
                context,
                AppDatabase::class.java,
                databaseName
            ).build()
            val restoredPost = reopenedDatabase.cleanWalkDao().getPostById(post.id)

            assertEquals(post, restoredPost)
            reopenedDatabase.close()
        } finally {
            context.deleteDatabase(databaseName)
        }
    }
}