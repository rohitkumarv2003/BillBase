package com.billbase

class MemberRepository(
    private val dao: MemberDao
) {
    val activeMembers = dao.observeActiveMembers()
    val allMembers = dao.observeAllMembers()

    suspend fun addMember(name: String, contact: String) {
        val cleanName = name.trim()
        val cleanContact = contact.trim()

        require(cleanName.isNotEmpty()) { "Please enter a member name." }
        require(cleanName.length <= 100) { "Please keep the name under 100 characters." }
        require(cleanContact.length <= 40) { "Please keep the contact under 40 characters." }

        dao.insert(MemberEntity(name = cleanName, contact = cleanContact))
    }

    suspend fun updateMember(id: Long, name: String, contact: String) {
        val cleanName = name.trim()
        val cleanContact = contact.trim()

        require(cleanName.isNotEmpty()) { "Please enter a member name." }
        require(cleanName.length <= 100) { "Please keep the name under 100 characters." }
        require(cleanContact.length <= 40) { "Please keep the contact under 40 characters." }

        val existing = dao.findMember(id)
            ?: error("This member no longer exists.")

        dao.update(
            existing.copy(
                name = cleanName,
                contact = cleanContact
            )
        )
    }

    suspend fun archiveMember(id: Long) {
        dao.archive(id)
    }

    suspend fun unarchiveMember(id: Long) {
        dao.unarchive(id)
    }
}