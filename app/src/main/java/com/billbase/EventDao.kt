package com.billbase

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface EventDao {

    @Query("SELECT * FROM events ORDER BY createdAt DESC, id DESC")
    fun observeEvents(): Flow<List<EventEntity>>

    @Query("SELECT * FROM event_members")
    fun observeMemberships(): Flow<List<EventMemberEntity>>

    @Query("SELECT * FROM events WHERE id = :eventId")
    suspend fun findEvent(eventId: Long): EventEntity?

    @Insert
    suspend fun insertEvent(event: EventEntity): Long

    @Update
    suspend fun updateEvent(event: EventEntity)

    @Query("DELETE FROM events WHERE id = :id")
    suspend fun deleteEvent(id: Long)

    @Upsert
    suspend fun saveMembership(membership: EventMemberEntity)

    @Query("SELECT * FROM event_members WHERE eventId = :eventId")
    suspend fun membershipsForEvent(eventId: Long): List<EventMemberEntity>

    @Query(
        """
        UPDATE event_members
        SET active = 0
        WHERE eventId = :eventId AND memberId = :memberId
        """
    )
    suspend fun deactivateMembership(eventId: Long, memberId: Long)

    @Query("DELETE FROM events")
    suspend fun deleteAll()

    @Query("UPDATE events SET closed = :closed WHERE id = :id")
    suspend fun setClosed(id: Long, closed: Boolean)

}