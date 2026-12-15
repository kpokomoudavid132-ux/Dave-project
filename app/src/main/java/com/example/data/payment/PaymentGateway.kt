package com.example.data.payment

import com.example.data.local.SchoolSettingsEntity
import com.example.data.model.MerchantVerificationStatus
import com.example.data.model.PaymentEnvironment
import com.example.data.model.PaymentFeeType
import com.example.data.model.PaymentProvider
import com.example.data.model.TransactionStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit

data class PaymentRequest(
    val reference: String,
    val studentId: String,
    val studentName: String,
    val amountGnf: Long,
    val feeType: PaymentFeeType,
    val provider: PaymentProvider,
    val payerPhone: String,
    val receivingNumber: String,
    val environment: PaymentEnvironment,
    val simulatedOutcome: TransactionStatus = TransactionStatus.CONFIRME
)

sealed interface GatewayExecutionResult {
    data class Verified(
        val providerReceiptId: String,
        val status: TransactionStatus,
        val signatureVerified: Boolean,
        val message: String
    ) : GatewayExecutionResult

    data class PendingConfirmation(
        val providerReceiptId: String,
        val message: String
    ) : GatewayExecutionResult

    data class FailedOrCancelled(
        val status: TransactionStatus,
        val message: String
    ) : GatewayExecutionResult

    data class ConfigurationRequired(
        val message: String
    ) : GatewayExecutionResult
}

interface PaymentProviderAdapter {
    val provider: PaymentProvider
    fun isConfiguredForProduction(settings: SchoolSettingsEntity): Boolean
    suspend fun execute(request: PaymentRequest, settings: SchoolSettingsEntity): GatewayExecutionResult
}

class ExtensibleMobileMoneyAdapter(
    override val provider: PaymentProvider,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
) : PaymentProviderAdapter {

    override fun isConfiguredForProduction(settings: SchoolSettingsEntity): Boolean {
        val verifiedMerchant = MerchantVerificationStatus.safeValueOf(settings.merchantVerificationStatus) ==
            MerchantVerificationStatus.VERIFIE
        return verifiedMerchant &&
            settings.receivingNumber.isNotBlank() &&
            settings.productionGatewayUrl.startsWith("https://") &&
            settings.merchantAccountCode.isNotBlank()
    }

    override suspend fun execute(
        request: PaymentRequest,
        settings: SchoolSettingsEntity
    ): GatewayExecutionResult {
        if (request.environment == PaymentEnvironment.TEST_DEMO) {
            delay(500)
            val prefix = when (provider) {
                PaymentProvider.ORANGE_MONEY_GN -> "DEMO-OMGN"
                PaymentProvider.MTN_MOMO_GN -> "DEMO-MTNGN"
                PaymentProvider.OTHER_MOBILE_MONEY -> "DEMO-MMGN"
                PaymentProvider.CASH_DESK -> "DEMO-CAISSE"
            }
            val receiptId = "$prefix-${UUID.randomUUID().toString().take(8).uppercase()}"
            return when (request.simulatedOutcome) {
                TransactionStatus.CONFIRME -> GatewayExecutionResult.Verified(
                    providerReceiptId = receiptId,
                    status = TransactionStatus.CONFIRME,
                    signatureVerified = true,
                    message = "Transaction FICTIVE confirmée en mode démonstration (${provider.label})."
                )
                TransactionStatus.EN_ATTENTE -> GatewayExecutionResult.PendingConfirmation(
                    providerReceiptId = receiptId,
                    message = "Transaction FICTIVE en attente de validation USSD sur le téléphone du payeur."
                )
                TransactionStatus.ANNULE -> GatewayExecutionResult.FailedOrCancelled(
                    status = TransactionStatus.ANNULE,
                    message = "Opération annulée par l'utilisateur (Mode Test)."
                )
                else -> GatewayExecutionResult.FailedOrCancelled(
                    status = TransactionStatus.ECHOUE,
                    message = "Échec simulé du prestataire (solde insuffisant ou délai expiré)."
                )
            }
        }

        // MODE PRODUCTION: Never pretend a payment succeeded without verified server confirmation
        val merchantStatus = MerchantVerificationStatus.safeValueOf(settings.merchantVerificationStatus)
        if (merchantStatus != MerchantVerificationStatus.VERIFIE) {
            return GatewayExecutionResult.ConfigurationRequired(
                "Le compte de réception ${settings.receivingNumber} n'est pas encore vérifié comme compte marchand actif auprès de ${settings.merchantOperator}."
            )
        }
        if (provider == PaymentProvider.CASH_DESK) {
            return GatewayExecutionResult.PendingConfirmation(
                providerReceiptId = "CAISSE-${request.reference.takeLast(6)}",
                message = "Bordereau de caisse enregistré. En attente d'encaissement et validation au guichet comptable KPC."
            )
        }
        if (!isConfiguredForProduction(settings)) {
            return GatewayExecutionResult.ConfigurationRequired(
                "Mode Production inactif : veuillez configurer l'URL HTTPS du serveur de passerelle sécurisé et le code marchand ${provider.label} dans Paramètres > Finances."
            )
        }

        return withContext(Dispatchers.IO) {
            try {
                val payload = JSONObject().apply {
                    put("reference", request.reference)
                    put("studentId", request.studentId)
                    put("amountGnf", request.amountGnf)
                    put("currency", "GNF")
                    put("feeType", request.feeType.name)
                    put("provider", provider.shortCode)
                    put("payerPhone", request.payerPhone)
                    put("receivingNumber", request.receivingNumber)
                }
                val body = payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
                val httpRequest = Request.Builder()
                    .url(settings.productionGatewayUrl.trimEnd('/') + "/payments/initiate")
                    .post(body)
                    .build()

                client.newCall(httpRequest).execute().use { response ->
                    val raw = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        return@withContext GatewayExecutionResult.FailedOrCancelled(
                            status = TransactionStatus.ECHOUE,
                            message = "Passerelle HTTP ${response.code} : impossible de confirmer la transaction."
                        )
                    }
                    val json = JSONObject(raw)
                    val verified = json.optBoolean("signatureVerified", false)
                    val remoteStatus = json.optString("status", "EN_ATTENTE")
                    val receipt = json.optString("providerReceiptId", "")
                    if (remoteStatus == "CONFIRME" && verified && receipt.isNotBlank()) {
                        GatewayExecutionResult.Verified(
                            providerReceiptId = receipt,
                            status = TransactionStatus.CONFIRME,
                            signatureVerified = true,
                            message = "Confirmation officielle reçue de ${provider.label}."
                        )
                    } else {
                        GatewayExecutionResult.PendingConfirmation(
                            providerReceiptId = receipt,
                            message = "Paiement initié sur le serveur. En attente de confirmation webhook signée par l'opérateur."
                        )
                    }
                }
            } catch (e: Exception) {
                GatewayExecutionResult.FailedOrCancelled(
                    status = TransactionStatus.ECHOUE,
                    message = "Connexion passerelle impossible (${e.localizedMessage ?: "erreur réseau"}). Aucun débit confirmé."
                )
            }
        }
    }
}

class PaymentGatewayRegistry {
    private val adapters: Map<PaymentProvider, PaymentProviderAdapter> = mapOf(
        PaymentProvider.ORANGE_MONEY_GN to ExtensibleMobileMoneyAdapter(PaymentProvider.ORANGE_MONEY_GN),
        PaymentProvider.MTN_MOMO_GN to ExtensibleMobileMoneyAdapter(PaymentProvider.MTN_MOMO_GN),
        PaymentProvider.OTHER_MOBILE_MONEY to ExtensibleMobileMoneyAdapter(PaymentProvider.OTHER_MOBILE_MONEY),
        PaymentProvider.CASH_DESK to ExtensibleMobileMoneyAdapter(PaymentProvider.CASH_DESK)
    )

    fun adapterFor(provider: PaymentProvider): PaymentProviderAdapter =
        adapters[provider] ?: adapters.getValue(PaymentProvider.ORANGE_MONEY_GN)
}
