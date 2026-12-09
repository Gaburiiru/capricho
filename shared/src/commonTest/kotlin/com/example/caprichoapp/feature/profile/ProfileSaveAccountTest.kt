package com.example.caprichoapp.feature.profile

import com.example.caprichoapp.domain.repository.AccountInfo
import com.example.caprichoapp.domain.repository.AuthState
import com.example.caprichoapp.domain.repository.SaveAccountOutcome
import com.example.caprichoapp.domain.repository.SignUpOutcome
import com.example.caprichoapp.domain.repository.AuthRepository
import com.example.caprichoapp.domain.validation.EmailError
import com.example.caprichoapp.domain.validation.PasswordError
import com.example.caprichoapp.testutil.FakeProfileRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileSaveAccountTest {

    private class FakeAuth(
        var account: AccountInfo? = AccountInfo(email = null),
        var result: Result<SaveAccountOutcome> = Result.success(SaveAccountOutcome.SAVED),
    ) : AuthRepository {
        var savedWith: Pair<String, String>? = null
        override val authState: Flow<AuthState> = flowOf(AuthState.SignedIn("u1"))
        override suspend fun signInAnonymously() = Result.success(Unit)
        override suspend fun signUpWithEmail(email: String, password: String) = Result.success(SignUpOutcome.SIGNED_IN)
        override suspend fun signInWithEmail(email: String, password: String) = Result.success(Unit)
        override suspend fun signOut() = Result.success(Unit)
        override fun currentAccount() = account
        override suspend fun saveTemporaryAccount(email: String, password: String): Result<SaveAccountOutcome> {
            savedWith = email to password
            if (result.getOrNull() == SaveAccountOutcome.SAVED) account = AccountInfo(email)
            return result
        }
    }

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun vm(auth: FakeAuth) = ProfileViewModel(FakeProfileRepository(), auth).apply {
        refreshAccount()
        openSaveAccount()
    }

    @Test
    fun `una cuenta sin correo es temporal`() {
        val auth = FakeAuth()
        val vm = ProfileViewModel(FakeProfileRepository(), auth)
        vm.refreshAccount()
        assertTrue(vm.uiState.value.account!!.isTemporary)
        auth.account = AccountInfo("a@b.com")
        vm.refreshAccount()
        assertFalse(vm.uiState.value.account!!.isTemporary)
    }

    @Test
    fun `valida correo, largo de contrasena y que coincidan antes de guardar`() {
        val auth = FakeAuth()
        val vm = vm(auth)
        vm.onSaveAccountChange("mal", "123", "123")
        vm.saveAccount()
        val form = vm.uiState.value.saveAccount!!
        assertEquals(EmailError.INVALID, form.emailError)
        assertEquals(PasswordError.TOO_SHORT, form.passwordError)

        vm.onSaveAccountChange("a@b.com", "123456", "654321")
        vm.saveAccount()
        assertTrue(vm.uiState.value.saveAccount!!.passwordsDiffer)
        assertNull(auth.savedWith)
    }

    @Test
    fun `al guardar queda con correo y avisa`() {
        val auth = FakeAuth()
        val vm = vm(auth)
        vm.onSaveAccountChange("  Ana@Mail.com ", "123456", "123456")
        vm.saveAccount()
        assertEquals("ana@mail.com" to "123456", auth.savedWith)
        val state = vm.uiState.value
        assertNull(state.saveAccount)
        assertFalse(state.account!!.isTemporary)
        assertTrue(state.accountNotice!!.contains("quedó guardada"))
    }

    @Test
    fun `si hay que confirmar el correo lo avisa`() {
        val vm = vm(FakeAuth(result = Result.success(SaveAccountOutcome.EMAIL_CONFIRMATION_REQUIRED)))
        vm.onSaveAccountChange("ana@mail.com", "123456", "123456")
        vm.saveAccount()
        assertTrue(vm.uiState.value.accountNotice!!.contains("Confirmalo"))
    }

    @Test
    fun `un correo que ya tiene cuenta muestra el error en el formulario`() {
        val vm = vm(FakeAuth(result = Result.failure(Exception("A user with this email address has already been registered"))))
        vm.onSaveAccountChange("ana@mail.com", "123456", "123456")
        vm.saveAccount()
        val form = vm.uiState.value.saveAccount!!
        assertFalse(form.isSaving)
        assertEquals("Ese correo ya tiene otra cuenta en Capricho. Usá otro correo.", form.error)
    }
}
