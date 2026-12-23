package com.billbase

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MemberDao {

    @Query(
        """
        SELECT * FROM members
        WHERE archived = 0
        ORDER BY name COLLATE NOCASE, id
        """
    )
    fun observeActiveMembers(): Flow<List<MemberEntity>>

    @Query("SELECT * FROM members ORDER BY name COLLATE NOCASE, id")
    fun observeAllMembers(): Flow<List<MemberEntity>>

    @Query("SELECT * FROM members WHERE id = :memberId")
    suspend fun findMember(memberId: Long): MemberEntity?

    @Insert
    suspend fun insert(member: MemberEntity): Long

    @Update
    suspend fun update(member: MemberEntity)

    @Query("UPDATE members SET archived = 1 WHERE id = :memberId")
    suspend fun archive(memberId: Long)

    @Query("UPDATE members SET archived = 0 WHERE id = :memberId")
    suspend fun unarchive(memberId: Long)

    @Query("DELETE FROM members")
    suspend fun deleteAll()
}