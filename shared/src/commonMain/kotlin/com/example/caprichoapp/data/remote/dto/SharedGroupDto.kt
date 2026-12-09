package com.example.caprichoapp.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/*
 * Espejo de las tablas de grupos compartidos (ver supabase/migrations/0003_shared_groups.sql).
 * Un grupo se lee de una sola vez, con sus miembros, gastos, metas y aportes anidados.
 *
 * Los DTO de alta (New...) no tienen valores por defecto a propósito: kotlinx.serialization
 * no envía los campos que valen su default, y acá todos tienen que viajar.
 */

@Serializable
data class SharedGroupDto(
    val id: String,
    val name: String,
    @SerialName("invite_code") val inviteCode: String,
    @SerialName("created_by") val createdBy: String? = null,
    @SerialName("group_members") val members: List<GroupMemberDto> = emptyList(),
    @SerialName("shared_expenses") val expenses: List<SharedExpenseDto> = emptyList(),
    @SerialName("shared_goals") val goals: List<SharedGoalDto> = emptyList(),
)

@Serializable
data class GroupMemberDto(
    @SerialName("user_id") val userId: String,
    @SerialName("display_name") val displayName: String,
    @SerialName("left_at") val leftAt: String? = null,
    @SerialName("share_percent") val sharePercent: Int? = null,
)

@Serializable
data class SharedExpenseDto(
    val id: String,
    @SerialName("paid_by") val paidBy: String,
    val title: String? = null,
    val amount: Double,
    @SerialName("split_among") val splitAmong: List<String> = emptyList(),
    @SerialName("is_settlement") val isSettlement: Boolean = false,
    @SerialName("spent_at") val spentAt: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    /** Fecha en que se limpió el grupo; null = el gasto sigue contando en el grupo. */
    @SerialName("archived_at") val archivedAt: String? = null,
)

@Serializable
data class SharedGoalDto(
    val id: String,
    val title: String,
    @SerialName("target_amount") val targetAmount: Double,
    @SerialName("created_by") val createdBy: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("shared_goal_contributions") val contributions: List<GoalContributionDto> = emptyList(),
)

@Serializable
data class GoalContributionDto(
    val id: String,
    @SerialName("user_id") val userId: String,
    val amount: Double,
)

@Serializable
data class InvitePreviewDto(
    @SerialName("group_id") val groupId: String,
    val name: String,
    @SerialName("member_count") val memberCount: Int,
    @SerialName("already_member") val alreadyMember: Boolean,
)

/** Alta de un gasto. [splitAmong] null = lo completa la base con los miembros activos. */
@Serializable
data class NewSharedExpenseDto(
    @SerialName("group_id") val groupId: String,
    val title: String?,
    val amount: Double,
    @SerialName("split_among") val splitAmong: List<String>?,
    @SerialName("is_settlement") val isSettlement: Boolean,
    /** "2026-12-05": la fecha del gasto (la del ticket si se escaneó). */
    @SerialName("spent_at") val spentAt: String,
)

@Serializable
data class NewSharedGoalDto(
    @SerialName("group_id") val groupId: String,
    val title: String,
    @SerialName("target_amount") val targetAmount: Double,
)

@Serializable
data class NewGoalContributionDto(
    @SerialName("goal_id") val goalId: String,
    val amount: Double,
)
