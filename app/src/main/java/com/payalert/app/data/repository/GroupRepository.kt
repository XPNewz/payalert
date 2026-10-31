package com.payalert.app.data.repository

import com.payalert.app.data.model.Group
import com.payalert.app.data.model.GroupInvitation
import com.payalert.app.data.model.GroupMemberInfo
import com.payalert.app.data.model.InvitationStatus
import com.payalert.app.data.model.User
import com.payalert.app.data.supabase.SupabaseDatabaseClient
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive
import java.security.SecureRandom
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

class GroupRepository(
    private val supabaseClient: SupabaseDatabaseClient = SupabaseDatabaseClient()
) {

    private val random = SecureRandom()
    private val CODE_CHARSET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789" // Omit ambiguous 0, O, 1, I

    private fun generateInviteCode(): String {
        val sb = StringBuilder(6)
        for (i in 0 until 6) {
            sb.append(CODE_CHARSET[random.nextInt(CODE_CHARSET.length)])
        }
        return sb.toString()
    }

    /**
     * Creates a new group and generates an initial 7-day invitation code in Supabase.
     */
    suspend fun createGroup(groupName: String, creatorUid: String): Result<Pair<Group, GroupInvitation>> {
        if (groupName.isBlank()) {
            return Result.failure(IllegalArgumentException("Group name cannot be blank"))
        }

        return try {
            val groupId = "grp_" + UUID.randomUUID().toString().replace("-", "").take(16)
            val inviteCode = generateInviteCode()
            val inviteId = "inv_" + UUID.randomUUID().toString().replace("-", "").take(16)

            val expiresAt = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, 7)
            }.time

            val group = Group(
                groupId = groupId,
                groupName = groupName.trim(),
                createdBy = creatorUid,
                memberUids = listOf(creatorUid),
                createdAt = Date()
            )

            val invitation = GroupInvitation(
                invitationId = inviteId,
                groupId = groupId,
                groupName = groupName.trim(),
                code = inviteCode,
                createdBy = creatorUid,
                status = InvitationStatus.ACTIVE.name,
                expiresAt = expiresAt,
                usedBy = emptyList(),
                createdAt = Date()
            )

            val createGroupRes = supabaseClient.createGroup(group)
            if (createGroupRes.isFailure) {
                return Result.failure(createGroupRes.exceptionOrNull()!!)
            }

            val createInviteRes = supabaseClient.createInvitation(invitation)
            if (createInviteRes.isFailure) {
                return Result.failure(createInviteRes.exceptionOrNull()!!)
            }

            Result.success(Pair(group, invitation))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Previews group info before joining via invitation code or group ID.
     */
    suspend fun getInvitationPreview(code: String): Result<GroupInvitation> {
        val trimmed = code.trim().replace(" ", "").replace("-", "")
        if (trimmed.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter a valid invitation code"))
        }

        return try {
            // 1. Try lookup by invitation code in Supabase
            val inviteRes = supabaseClient.getInvitationByCode(trimmed)
            if (inviteRes.isSuccess) {
                val invite = inviteRes.getOrNull()
                if (invite != null) {
                    if (!invite.status.equals(InvitationStatus.ACTIVE.name, ignoreCase = true)) {
                        return Result.failure(IllegalStateException("This invitation code is no longer active"))
                    }
                    if (!invite.isValid()) {
                        return Result.failure(IllegalStateException("This invitation code has expired. Ask the group admin to generate a new code."))
                    }
                    return Result.success(invite)
                }
            }

            // 2. Fallback: Check if user entered the Group ID directly in Supabase
            val groupRes = supabaseClient.getGroupById(trimmed)
            if (groupRes.isSuccess) {
                val group = groupRes.getOrNull()
                if (group != null) {
                    val directInvite = GroupInvitation(
                        invitationId = "direct_${group.groupId}",
                        groupId = group.groupId,
                        groupName = group.groupName.ifBlank { "Group" },
                        code = group.groupId,
                        createdBy = group.createdBy,
                        status = InvitationStatus.ACTIVE.name
                    )
                    return Result.success(directInvite)
                }
            }

            Result.failure(IllegalArgumentException("Invalid invitation code or Group ID. Please verify with the group admin."))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Joins an existing group using an invitation code or direct group ID.
     */
    suspend fun joinGroupWithCode(code: String, userUid: String): Result<Group> {
        val trimmed = code.trim().replace(" ", "").replace("-", "")
        if (trimmed.isBlank()) {
            return Result.failure(IllegalArgumentException("Code cannot be blank"))
        }
        if (userUid.isBlank()) {
            return Result.failure(IllegalStateException("You must be logged in to join a group"))
        }

        return try {
            val previewResult = getInvitationPreview(trimmed)
            if (previewResult.isFailure) {
                return Result.failure(previewResult.exceptionOrNull() ?: IllegalArgumentException("Invalid code"))
            }

            val invite = previewResult.getOrThrow()
            val groupRes = supabaseClient.getGroupById(invite.groupId)
            val group = groupRes.getOrNull()
                ?: return Result.failure(IllegalArgumentException("Group no longer exists"))

            if (group.memberUids.contains(userUid)) {
                return Result.success(group) // Already a member
            }

            val addRes = supabaseClient.addMemberToGroup(invite.groupId, userUid)
            if (addRes.isFailure) {
                return Result.failure(addRes.exceptionOrNull()!!)
            }

            if (!invite.invitationId.startsWith("direct_")) {
                supabaseClient.recordInvitationUsed(invite.invitationId, userUid)
            }

            val updatedGroup = group.copy(memberUids = group.memberUids + userUid)
            Result.success(updatedGroup)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Flow of all groups current user belongs to with automatic background refresh.
     */
    fun getUserGroupsFlow(userUid: String): Flow<List<Group>> = flow {
        if (userUid.isBlank()) {
            emit(emptyList())
            return@flow
        }

        while (currentCoroutineContext().isActive) {
            val res = supabaseClient.getUserGroups(userUid)
            if (res.isSuccess) {
                emit(res.getOrThrow())
            }
            delay(3000) // Poll every 3s for fast group updates without Firebase
        }
    }

    /**
     * Fetches details of all members belonging to a group.
     */
    suspend fun getGroupMembers(groupId: String, currentUid: String): Result<List<GroupMemberInfo>> {
        return try {
            val groupRes = supabaseClient.getGroupById(groupId)
            val group = groupRes.getOrNull()
                ?: return Result.failure(IllegalArgumentException("Group not found"))

            if (group.memberUids.isEmpty()) {
                return Result.success(emptyList())
            }

            val usersRes = supabaseClient.getUsersByIds(group.memberUids)
            val usersMap = usersRes.getOrDefault(emptyList()).associateBy { it.uid }

            val members = group.memberUids.map { uid ->
                val user = usersMap[uid]
                GroupMemberInfo(
                    uid = uid,
                    displayName = user?.displayName?.ifBlank { "User ${uid.take(4)}" } ?: "User ${uid.take(4)}",
                    email = user?.email ?: "",
                    isCurrentUser = uid == currentUid
                )
            }

            Result.success(members.sortedBy { if (it.isCurrentUser) 0 else 1 })
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Fetches active invitation code for a group from Supabase.
     */
    suspend fun getActiveInvitation(groupId: String): Result<GroupInvitation?> {
        return try {
            val inviteRes = supabaseClient.getActiveInvitationForGroup(groupId)
            val invite = inviteRes.getOrNull()
            if (invite != null && invite.isValid()) {
                return Result.success(invite)
            }

            // Auto-generate fresh active code if none is active or valid
            val groupRes = supabaseClient.getGroupById(groupId)
            val group = groupRes.getOrNull()
            if (group != null) {
                return refreshInvitationCode(groupId, group.createdBy, group.groupName)
            }

            Result.success(null)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Generates a fresh 7-day active invitation code for the group in Supabase.
     */
    suspend fun refreshInvitationCode(
        groupId: String,
        creatorUid: String,
        groupName: String = ""
    ): Result<GroupInvitation?> {
        return try {
            val newCode = generateInviteCode()
            val inviteId = "inv_" + UUID.randomUUID().toString().replace("-", "").take(16)
            val expiresAt = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, 7)
            }.time

            val newInvite = GroupInvitation(
                invitationId = inviteId,
                groupId = groupId,
                groupName = groupName,
                code = newCode,
                createdBy = creatorUid,
                status = InvitationStatus.ACTIVE.name,
                expiresAt = expiresAt,
                usedBy = emptyList(),
                createdAt = Date()
            )

            val res = supabaseClient.createInvitation(newInvite)
            if (res.isSuccess) {
                Result.success(newInvite)
            } else {
                Result.failure(res.exceptionOrNull()!!)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
