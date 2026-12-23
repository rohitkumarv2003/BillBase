package com.billbase

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow

class EventRepository(
    private val database: BillBaseDatabase
) {
    private val eventDao = database.eventDao()
    private val memberDao = database.memberDao()

    val events = eventDao.observeEvents()
    val memberships = eventDao.observeMemberships()

    suspend fun createEvent(
        name: String,
        description: String,
        startDate: Long,
        endDate: Long,
        memberIds: Set<Long>
    ): Long {
        val cleanName = name.trim()
        val cleanDescription = description.trim()
        require(cleanName.isNotEmpty()) { "Please enter an event name." }
        require(cleanName.length <= 100) { "Please keep the event name under 100 characters." }
        require(cleanDescription.length <= 1000) { "Please keep the description under 1,000 characters." }
        require(endDate >= startDate) { "End date cannot be before start date." }

        return database.withTransaction {
            memberIds.forEach { memberId ->
                val member = memberDao.findMember(memberId)
                require(member != null && !member.archived) {
                    "A selected member is no longer available. Close this form and try again."
                }
            }
            val id = eventDao.insertEvent(
                EventEntity(
                    name = cleanName,
                    description = cleanDescription,
                    startDate = startDate,
                    endDate = endDate
                )
            )
            memberIds.forEach { memberId ->
                eventDao.saveMembership(EventMemberEntity(id, memberId))
            }
            id
        }
    }

    suspend fun updateEvent(
        id: Long,
        name: String,
        description: String,
        startDate: Long,
        endDate: Long,
        activeMemberIds: Set<Long>
    ) {
        val cleanName = name.trim()
        val cleanDescription = description.trim()
        require(cleanName.isNotEmpty()) { "Please enter an event name." }
        require(cleanName.length <= 100) { "Please keep the event name under 100 characters." }
        require(cleanDescription.length <= 1000) { "Please keep the description under 1,000 characters." }
        require(endDate >= startDate) { "End date cannot be before start date." }

        database.withTransaction {
            val existing = eventDao.findEvent(id)
                ?: error("This event no longer exists.")
            eventDao.updateEvent(
                existing.copy(
                    name = cleanName,
                    description = cleanDescription,
                    startDate = startDate,
                    endDate = endDate
                )
            )
            activeMemberIds.forEach { memberId ->
                val member = memberDao.findMember(memberId)
                require(member != null && !member.archived) {
                    "A selected member is no longer available."
                }
                eventDao.saveMembership(EventMemberEntity(id, memberId, active = true))
            }
        }
    }

    suspend fun deleteEvent(id: Long) {
        database.withTransaction { eventDao.deleteEvent(id) }
    }

    suspend fun addExistingMember(eventId: Long, memberId: Long) {
        database.withTransaction {
            val event = eventDao.findEvent(eventId)
                ?: error("This event no longer exists.")
            val member = memberDao.findMember(memberId)
                ?: error("This member no longer exists.")
            require(!member.archived) { "This member has been archived." }
            eventDao.saveMembership(EventMemberEntity(eventId, memberId, active = true))
        }
    }

    suspend fun removeMemberFromEvent(eventId: Long, memberId: Long) {
        database.withTransaction {
            eventDao.deactivateMembership(eventId, memberId)
        }
    }
    suspend fun saveNewMemberAndAddToEvent(
        eventId: Long,
        name: String,
        contact: String
    ): Long {
        val cleanName = name.trim()
        val cleanContact = contact.trim()
        require(cleanName.isNotEmpty()) { "Please enter a member name." }
        require(cleanName.length <= 100) { "Please keep the name under 100 characters." }
        require(cleanContact.length <= 40) { "Please keep the contact under 40 characters." }

        return database.withTransaction {
            val event = eventDao.findEvent(eventId)
                ?: error("This event no longer exists.")
            val memberId = memberDao.insert(
                MemberEntity(name = cleanName, contact = cleanContact)
            )
            eventDao.saveMembership(
                EventMemberEntity(eventId = eventId, memberId = memberId, active = true)
            )
            memberId
        }
    }

    suspend fun setEventClosed(id: Long, closed: Boolean) {
        database.withTransaction {
            eventDao.setClosed(id, closed)
        }
    }

}