package com.example.caprichoapp.data.repository

import com.example.caprichoapp.core.util.runCatchingCancellable
import com.example.caprichoapp.data.mapper.centsToAmount
import com.example.caprichoapp.data.mapper.toDomain
import com.example.caprichoapp.data.remote.dto.InvitePreviewDto
import com.example.caprichoapp.data.remote.dto.NewGoalContributionDto
import com.example.caprichoapp.data.remote.dto.NewSharedExpenseDto
import com.example.caprichoapp.data.remote.dto.NewSharedGoalDto
import com.example.caprichoapp.data.remote.dto.SharedGroupDto
import com.example.caprichoapp.domain.model.InvitePreview
import com.example.caprichoapp.domain.model.SharedGroup
import com.example.caprichoapp.domain.repository.SharedGroupRepository
import io.github.jan.supabase.SupabaseClient
import com.example.caprichoapp.core.util.today
import kotlinx.datetime.LocalDate
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Grupos compartidos en Supabase. Qué filas ve cada uno lo decide RLS (solo los grupos donde
 * es miembro activo); crear, unirse y salir pasan por funciones de la base (RPC).
 */
class SupabaseSharedGroupRepository(
    private val supabase: SupabaseClient,
) : SharedGroupRepository {

    override fun currentUserId(): String? = supabase.auth.currentUserOrNull()?.id

    override suspend fun getGroups(): Result<List<SharedGroup>> = runCatchingCancellable {
        requireUserId()
        supabase.from(GROUPS)
            .select(GROUP_COLUMNS)
            .decodeList<SharedGroupDto>()
            .map { it.toDomain() }
            .sortedBy { it.name.lowercase() }
    }

    override suspend fun getGroup(groupId: String): Result<SharedGroup> = runCatchingCancellable {
        requireUserId()
        supabase.from(GROUPS)
            .select(GROUP_COLUMNS) { filter { eq("id", groupId) } }
            .decodeSingleOrNull<SharedGroupDto>()
            ?.toDomain()
            // Sin fila = el grupo se borró o ya no sos miembro (RLS no lo devuelve)
            ?: throw IllegalStateException(GROUP_NOT_FOUND)
    }

    override suspend fun createGroup(name: String): Result<String> = runCatchingCancellable {
        requireUserId()
        supabase.postgrest.rpc("create_shared_group", buildJsonObject { put("p_name", name.trim()) })
            .decodeAs<String>()
    }

    override suspend fun previewInvite(code: String): Result<InvitePreview?> = runCatchingCancellable {
        requireUserId()
        supabase.postgrest.rpc("preview_invite", buildJsonObject { put("p_code", code) })
            .decodeList<InvitePreviewDto>()
            .firstOrNull()
            ?.toDomain()
    }

    override suspend fun joinGroup(code: String): Result<String> = runCatchingCancellable {
        requireUserId()
        supabase.postgrest.rpc("join_shared_group", buildJsonObject { put("p_code", code) })
            .decodeAs<String>()
    }

    override suspend fun setShares(groupId: String, percents: Map<String, Int>?): Result<Unit> = runCatchingCancellable {
        requireUserId()
        supabase.postgrest.rpc(
            "set_group_shares",
            buildJsonObject {
                put("p_group_id", groupId)
                put("p_shares", buildJsonObject { percents?.forEach { (userId, percent) -> put(userId, percent) } })
            },
        )
        Unit
    }

    override suspend fun resetExpenses(groupId: String): Result<Unit> = runCatchingCancellable {
        requireUserId()
        supabase.postgrest.rpc("reset_group_expenses", buildJsonObject { put("p_group_id", groupId) })
        Unit
    }

    override suspend fun leaveGroup(groupId: String): Result<Unit> = runCatchingCancellable {
        requireUserId()
        supabase.postgrest.rpc("leave_shared_group", buildJsonObject { put("p_group_id", groupId) })
        Unit
    }

    override suspend fun addExpense(groupId: String, title: String, amountCents: Long, spentAt: LocalDate?): Result<Unit> =
        runCatchingCancellable {
            requireUserId()
            supabase.from(EXPENSES).insert(
                NewSharedExpenseDto(
                    groupId = groupId,
                    title = title.trim(),
                    amount = amountCents.centsToAmount(),
                    splitAmong = null, // la base lo reparte entre los miembros activos
                    isSettlement = false,
                    spentAt = (spentAt ?: today()).toString(),
                ),
            )
            Unit
        }

    override suspend fun settleUp(groupId: String, toUserId: String, amountCents: Long): Result<Unit> =
        runCatchingCancellable {
            requireUserId()
            supabase.from(EXPENSES).insert(
                NewSharedExpenseDto(
                    groupId = groupId,
                    title = null,
                    amount = amountCents.centsToAmount(),
                    splitAmong = listOf(toUserId),
                    isSettlement = true,
                    spentAt = today().toString(),
                ),
            )
            Unit
        }

    override suspend fun deleteExpense(expenseId: String): Result<Unit> = runCatchingCancellable {
        requireUserId()
        supabase.from(EXPENSES).delete { filter { eq("id", expenseId) } }
        Unit
    }

    override suspend fun addGoal(groupId: String, title: String, targetCents: Long): Result<Unit> =
        runCatchingCancellable {
            requireUserId()
            supabase.from(GOALS).insert(
                NewSharedGoalDto(groupId = groupId, title = title.trim(), targetAmount = targetCents.centsToAmount()),
            )
            Unit
        }

    override suspend fun deleteGoal(goalId: String): Result<Unit> = runCatchingCancellable {
        requireUserId()
        supabase.from(GOALS).delete { filter { eq("id", goalId) } }
        Unit
    }

    override suspend fun contribute(goalId: String, amountCents: Long): Result<Unit> = runCatchingCancellable {
        requireUserId()
        supabase.from(CONTRIBUTIONS).insert(
            NewGoalContributionDto(goalId = goalId, amount = amountCents.centsToAmount()),
        )
        Unit
    }

    private fun requireUserId(): String =
        currentUserId() ?: throw IllegalStateException("No hay una sesión activa")

    companion object {
        const val GROUP_NOT_FOUND = "group_not_found"

        private const val GROUPS = "shared_groups"
        private const val EXPENSES = "shared_expenses"
        private const val GOALS = "shared_goals"
        private const val CONTRIBUTIONS = "shared_goal_contributions"

        /** Todo el grupo en un solo pedido, con sus tablas hijas anidadas. */
        private val GROUP_COLUMNS = Columns.raw(
            "id,name,invite_code,created_by," +
                "group_members(user_id,display_name,left_at,share_percent)," +
                "shared_expenses(id,paid_by,title,amount,split_among,is_settlement,spent_at,created_at,archived_at)," +
                "shared_goals(id,title,target_amount,created_by,created_at," +
                "shared_goal_contributions(id,user_id,amount))",
        )
    }
}
