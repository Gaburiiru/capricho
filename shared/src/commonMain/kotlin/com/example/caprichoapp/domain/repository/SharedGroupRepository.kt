package com.example.caprichoapp.domain.repository

import kotlinx.datetime.LocalDate
import com.example.caprichoapp.domain.model.InvitePreview
import com.example.caprichoapp.domain.model.SharedGroup

/** Grupos compartidos del usuario actual. Los montos van en centavos. */
interface SharedGroupRepository {
    /** Id del usuario con sesión, para saber cuáles son "mis" gastos y saldos. */
    fun currentUserId(): String?

    suspend fun getGroups(): Result<List<SharedGroup>>
    suspend fun getGroup(groupId: String): Result<SharedGroup>

    /** Crea el grupo con el usuario actual como primer miembro. Devuelve el id. */
    suspend fun createGroup(name: String): Result<String>

    /** A qué grupo lleva un código; null si el código no existe. */
    suspend fun previewInvite(code: String): Result<InvitePreview?>

    /** Se suma al grupo del código. Devuelve el id del grupo. */
    suspend fun joinGroup(code: String): Result<String>
    suspend fun leaveGroup(groupId: String): Result<Unit>

    /** Gasto pagado por el usuario actual, repartido entre todos los miembros activos. */
    /** [spentAt] es la fecha del gasto; null = hoy. */
    suspend fun addExpense(groupId: String, title: String, amountCents: Long, spentAt: LocalDate? = null): Result<Unit>

    /** El usuario actual le pagó [amountCents] a [toUserId] para saldar cuentas. */
    suspend fun settleUp(groupId: String, toUserId: String, amountCents: Long): Result<Unit>
    suspend fun deleteExpense(expenseId: String): Result<Unit>

    suspend fun addGoal(groupId: String, title: String, targetCents: Long): Result<Unit>
    suspend fun deleteGoal(goalId: String): Result<Unit>
    suspend fun contribute(goalId: String, amountCents: Long): Result<Unit>

    /**
     * Porcentaje de cada integrante activo (tienen que sumar 100). null = volver a partes iguales.
     * Solo lo puede hacer quien creó el grupo.
     */
    /**
     * Limpia el grupo: sus gastos dejan de contar (saldos, lista, gráfico) y quedan los integrantes y
     * las metas. La parte de cada uno sigue en sus gastos personales. Solo quien creó el grupo.
     */
    suspend fun resetExpenses(groupId: String): Result<Unit> = Result.failure(UnsupportedOperationException())

    suspend fun setShares(groupId: String, percents: Map<String, Int>?): Result<Unit> =
        Result.failure(UnsupportedOperationException())
}
