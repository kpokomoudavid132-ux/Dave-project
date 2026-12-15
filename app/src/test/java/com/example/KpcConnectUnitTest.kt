package com.example

import com.example.data.export.BackupAndReportManager
import com.example.data.local.*
import com.example.data.model.*
import com.example.data.payment.GatewayExecutionResult
import com.example.data.payment.PaymentGatewayRegistry
import com.example.data.payment.PaymentRequest
import com.example.data.security.PasswordHasher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class KpcConnectUnitTest {

    @Test
    fun passwordHasher_verifiesCorrectAndRejectsWrongPassword() {
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword("KpcAdmin2026!", salt)
        assertTrue(PasswordHasher.verifyPassword("KpcAdmin2026!", salt, hash))
        assertFalse(PasswordHasher.verifyPassword("WrongPassword", salt, hash))
    }

    @Test
    fun paymentGateway_productionNeverFakesConfirmationWithoutVerifiedMerchant() = runTest {
        val registry = PaymentGatewayRegistry()
        val adapter = registry.adapterFor(PaymentProvider.ORANGE_MONEY_GN)
        val settings = SchoolSettingsEntity(
            receivingNumber = "611928352",
            merchantVerificationStatus = MerchantVerificationStatus.EN_VERIFICATION.name,
            paymentEnvironment = PaymentEnvironment.PRODUCTION.name,
            productionGatewayUrl = ""
        )
        val result = adapter.execute(
            PaymentRequest(
                reference = "KPC-TEST-001",
                studentId = "stu_1",
                studentName = "Mohamed Lamine Condé",
                amountGnf = 250_000L,
                feeType = PaymentFeeType.SCOLARITE_MENSUALITE,
                provider = PaymentProvider.ORANGE_MONEY_GN,
                payerPhone = "628445566",
                receivingNumber = "611928352",
                environment = PaymentEnvironment.PRODUCTION
            ),
            settings = settings
        )
        assertTrue(result is GatewayExecutionResult.ConfigurationRequired)
    }

    @Test
    fun paymentGateway_demoModeSimulatesAllOutcomes() = runTest {
        val registry = PaymentGatewayRegistry()
        val adapter = registry.adapterFor(PaymentProvider.ORANGE_MONEY_GN)
        val settings = SchoolSettingsEntity(paymentEnvironment = PaymentEnvironment.TEST_DEMO.name)

        val ok = adapter.execute(
            PaymentRequest("R1", "s1", "Eleve", 100_000L, PaymentFeeType.INSCRIPTION, PaymentProvider.ORANGE_MONEY_GN, "622000000", "611928352", PaymentEnvironment.TEST_DEMO, TransactionStatus.CONFIRME),
            settings
        )
        assertTrue(ok is GatewayExecutionResult.Verified)

        val fail = adapter.execute(
            PaymentRequest("R2", "s1", "Eleve", 100_000L, PaymentFeeType.INSCRIPTION, PaymentProvider.ORANGE_MONEY_GN, "622000000", "611928352", PaymentEnvironment.TEST_DEMO, TransactionStatus.ECHOUE),
            settings
        )
        assertTrue(fail is GatewayExecutionResult.FailedOrCancelled)
    }

    @Test
    fun csvReportAndRoles_enforceFinancialAndAccessRules() {
        val tx = PaymentTransactionEntity(
            id = "tx_test",
            reference = "KPC-DEMO-9999",
            studentId = "stu_test",
            studentName = "Aissata Camara",
            className = "10ème Année Sciences",
            parentId = "u_parent_1",
            feeType = "INSCRIPTION",
            amountGnf = 500_000L,
            provider = "ORANGE_MONEY_GN",
            payerPhone = "622112233",
            receivingNumber = "611928352",
            environment = "TEST_DEMO",
            status = "CONFIRME"
        )
        val csv = BackupAndReportManager.buildTransactionsCsv(listOf(tx))
        assertTrue(csv.contains("KPC-DEMO-9999"))
        assertTrue(csv.contains("611928352"))
        assertTrue(csv.contains("500000"))

        assertFalse(UserRole.PARENT.canAccessAccounting)
        assertFalse(UserRole.COMPTABILITE.canModifyFees)
        assertTrue(UserRole.ADMIN_PRINCIPAL.canManageUsersAndBackups)
        assertTrue(UserRole.DIRECTION.canModifyFees)
    }
}
