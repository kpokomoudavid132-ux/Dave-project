package com.example.data.model

enum class UserRole(
    val label: String,
    val shortDescription: String
) {
    ADMIN_PRINCIPAL(
        label = "Administrateur Principal",
        shortDescription = "Accès complet : configuration, sécurité, sauvegardes, utilisateurs et supervision"
    ),
    DIRECTION(
        label = "Direction",
        shortDescription = "Pilotage pédagogique, classes, tarifs scolaires, annonces et bulletins"
    ),
    COMPTABILITE(
        label = "Comptabilité",
        shortDescription = "Encaissements, reçus PDF, rapports financiers et rapprochements"
    ),
    SECRETARIAT(
        label = "Secrétariat",
        shortDescription = "Inscriptions, dossiers élèves, parents et délivrance de documents"
    ),
    PARENT(
        label = "Parent d'élève",
        shortDescription = "Suivi des enfants, scolarité, paiements Mobile Money et boutique"
    );

    val canAccessAdminDashboard: Boolean
        get() = this != PARENT

    val canManageSchool: Boolean
        get() = this == ADMIN_PRINCIPAL || this == DIRECTION || this == SECRETARIAT

    val canModifyFees: Boolean
        get() = this == ADMIN_PRINCIPAL || this == DIRECTION

    val canAccessAccounting: Boolean
        get() = this == ADMIN_PRINCIPAL || this == DIRECTION || this == COMPTABILITE

    val canManageUsersAndBackups: Boolean
        get() = this == ADMIN_PRINCIPAL

    val canConfigureFinancialSettings: Boolean
        get() = this == ADMIN_PRINCIPAL || this == COMPTABILITE

    val canValidateStoreDocuments: Boolean
        get() = this == ADMIN_PRINCIPAL || this == DIRECTION || this == SECRETARIAT

    companion object {
        fun safeValueOf(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: PARENT
    }
}

enum class PaymentEnvironment(val label: String, val badgeText: String) {
    TEST_DEMO("Mode Test / Démonstration", "MODE DÉMO (FICTIF)"),
    PRODUCTION("Mode Production", "MODE PRODUCTION");

    companion object {
        fun safeValueOf(raw: String?): PaymentEnvironment =
            entries.firstOrNull { it.name == raw } ?: TEST_DEMO
    }
}

enum class PaymentProvider(
    val label: String,
    val shortCode: String,
    val country: String
) {
    ORANGE_MONEY_GN("Orange Money Guinée (WebPay)", "OM-GN", "Guinée"),
    MTN_MOMO_GN("MTN Mobile Money Guinée", "MOMO-GN", "Guinée"),
    OTHER_MOBILE_MONEY("Autre Mobile Money (Guinée)", "MM-GN", "Guinée"),
    CASH_DESK("Guichet Comptabilité KPC", "GUICHET", "Boké");

    companion object {
        fun safeValueOf(raw: String?): PaymentProvider =
            entries.firstOrNull { it.name == raw } ?: ORANGE_MONEY_GN
    }
}

enum class PaymentFeeType(val label: String) {
    SCOLARITE_MENSUALITE("Mensualité de scolarité"),
    SCOLARITE_COMPLETE("Solde complet de scolarité"),
    SCOLARITE_PARTIELLE("Paiement partiel de scolarité"),
    INSCRIPTION("Frais d'inscription"),
    REINSCRIPTION("Frais de réinscription"),
    FOURNITURES("Achat de fournitures"),
    DOCUMENTS("Documents administratifs"),
    FRAIS_EXAMEN("Frais d'examen & dossier");

    companion object {
        fun safeValueOf(raw: String?): PaymentFeeType =
            entries.firstOrNull { it.name == raw } ?: SCOLARITE_MENSUALITE
    }
}

enum class TransactionStatus(val label: String) {
    EN_ATTENTE("En attente"),
    CONFIRME("Confirmé"),
    ECHOUE("Échoué"),
    ANNULE("Annulé"),
    REMBOURSE("Remboursé");

    companion object {
        fun safeValueOf(raw: String?): TransactionStatus =
            entries.firstOrNull { it.name == raw } ?: EN_ATTENTE
    }
}

enum class MerchantVerificationStatus(val label: String) {
    NON_VERIFIE("Non vérifié"),
    EN_VERIFICATION("Vérification opérateur en cours"),
    VERIFIE("Compte marchand vérifié");

    companion object {
        fun safeValueOf(raw: String?): MerchantVerificationStatus =
            entries.firstOrNull { it.name == raw } ?: EN_VERIFICATION
    }
}

enum class StoreCategory(val label: String) {
    DOCUMENTS_ADMINISTRATIFS("Documents administratifs"),
    FOURNITURES("Fournitures scolaires"),
    ARTICLES_SCOLAIRES("Articles & uniformes KPC");

    companion object {
        fun safeValueOf(raw: String?): StoreCategory =
            entries.firstOrNull { it.name == raw } ?: DOCUMENTS_ADMINISTRATIFS
    }
}

enum class OrderStatus(val label: String) {
    EN_ATTENTE_PAIEMENT("En attente de paiement"),
    EN_VALIDATION_ADMIN("En validation administrative"),
    PRET_RETRAIT("Prêt pour retrait au secrétariat"),
    TELECHARGEABLE("Document numérique disponible"),
    LIVRE("Remis / Livré"),
    ANNULE("Annulé");

    companion object {
        fun safeValueOf(raw: String?): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: EN_ATTENTE_PAIEMENT
    }
}

enum class NotificationType(val label: String) {
    PAIEMENT_CONFIRME("Paiement confirmé"),
    PAIEMENT_ECHOUE("Paiement échoué"),
    ECHEANCE("Échéance de scolarité"),
    BULLETIN("Nouveau bulletin"),
    DOCUMENT("Document disponible"),
    ANNONCE("Annonce direction"),
    REUNION("Réunion de parents");

    companion object {
        fun safeValueOf(raw: String?): NotificationType =
            entries.firstOrNull { it.name == raw } ?: ANNONCE
    }
}

enum class SyncStatus(val label: String) {
    SYNCHRONISE("Synchronisé"),
    EN_ATTENTE_SYNC("En attente de synchronisation"),
    CONFLIT("Conflit à résoudre");

    companion object {
        fun safeValueOf(raw: String?): SyncStatus =
            entries.firstOrNull { it.name == raw } ?: SYNCHRONISE
    }
}

enum class ThemePreference(val label: String) {
    SYSTEM("Système"),
    LIGHT("Mode clair"),
    DARK("Mode sombre");

    companion object {
        fun safeValueOf(raw: String?): ThemePreference =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}
