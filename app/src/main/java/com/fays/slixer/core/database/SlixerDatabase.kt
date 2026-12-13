package com.fays.slixer.core.database

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "cached_messages", indices = [
    Index(value = ["accountId", "conversationId", "createdAtEpochMillis"]),
    Index(value = ["accountId", "conversationId", "messageId"], unique = true),
])
data class CachedMessageEntity(
    @PrimaryKey val storageKey: String,
    val accountId: String,
    val conversationId: String,
    val messageId: String,
    val senderId: String,
    val senderLabel: String,
    val body: String,
    val createdAtEpochMillis: Long,
    val replyToId: String?,
    val editedAtEpochMillis: Long?,
    val pendingSend: Boolean,
)

@Dao
interface CachedMessageDao {
    @Query("SELECT * FROM cached_messages WHERE accountId = :accountId AND conversationId = :conversationId ORDER BY createdAtEpochMillis ASC")
    fun observe(accountId: String, conversationId: String): Flow<List<CachedMessageEntity>>

    @Query("SELECT * FROM cached_messages WHERE accountId = :accountId AND conversationId = :conversationId ORDER BY createdAtEpochMillis DESC LIMIT :limit")
    suspend fun latest(accountId: String, conversationId: String, limit: Int): List<CachedMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(messages: List<CachedMessageEntity>)

    @Query("DELETE FROM cached_messages WHERE accountId = :accountId")
    suspend fun clearAccount(accountId: String)

    @Query("DELETE FROM cached_messages WHERE accountId = :accountId AND conversationId = :conversationId")
    suspend fun clearConversation(accountId: String, conversationId: String)
}

@Database(entities = [CachedMessageEntity::class], version = 1, exportSchema = true)
abstract class SlixerDatabase : RoomDatabase() {
    abstract fun cachedMessageDao(): CachedMessageDao
}
