package com.example.data.local

import com.example.data.security.PasswordHasher

object KpcSeeder {

    suspend fun seedIfEmpty(dao: KpcDao) {
        if (dao.getSettings() != null) return

        dao.upsertSettings(SchoolSettingsEntity())

        val now = System.currentTimeMillis()
        val day = 86_400_000L

        fun demoUser(
            id: String,
            fullName: String,
            email: String,
            phone: String,
            role: String,
            pass: String
        ): UserEntity {
            val salt = PasswordHasher.generateSalt()
            val hash = PasswordHasher.hashPassword(pass, salt)
            return UserEntity(
                id = id,
                fullName = fullName,
                email = email,
                phone = phone,
                passwordHash = hash,
                passwordSalt = salt,
                role = role,
                isActive = true,
                isDemoAccount = true,
                createdAt = now - 30 * day
            )
        }

        dao.upsertUsers(
            listOf(
                demoUser("u_admin", "Kerfala Camara (Admin)", "admin@kpc-boke.edu.gn", "622100001", "ADMIN_PRINCIPAL", "KpcAdmin2026!"),
                demoUser("u_dir", "Mamadou Saliou Diallo", "direction@kpc-boke.edu.gn", "622100002", "DIRECTION", "KpcDir2026!"),
                demoUser("u_compta", "Aissatou Bah (Comptable)", "compta@kpc-boke.edu.gn", "611928352", "COMPTABILITE", "KpcCompta2026!"),
                demoUser("u_sec", "Fanta Soumah (Secrétaire)", "secretariat@kpc-boke.edu.gn", "622100004", "SECRETARIAT", "KpcSec2026!"),
                demoUser("u_parent_1", "Ibrahima Kalil Condé", "parent1@kpc-boke.edu.gn", "628445566", "PARENT", "Parent2026!"),
                demoUser("u_parent_2", "Mariama Ciré Bangoura", "parent2@kpc-boke.edu.gn", "624778899", "PARENT", "Parent2026!")
            )
        )

        dao.upsertSchoolYears(
            listOf(
                SchoolYearEntity("sy_2025_2026", "2025-2026", isActive = true, startDate = "01/10/2025", endDate = "30/06/2026"),
                SchoolYearEntity("sy_2024_2025", "2024-2025", isActive = false, startDate = "02/10/2024", endDate = "28/06/2025")
            )
        )

        dao.upsertClassrooms(
            listOf(
                ClassroomEntity("c_6a", "6ème Année A", "Primaire", "2025-2026", 1_800_000L, 150_000L, 200_000L, 50_000L, "M. Ousmane Sylla"),
                ClassroomEntity("c_8b", "8ème Année B", "Collège", "2025-2026", 2_250_000L, 200_000L, 250_000L, 75_000L, "Mme Kadiatou Touré"),
                ClassroomEntity("c_10s", "10ème Année Sciences", "Collège", "2025-2026", 2_500_000L, 200_000L, 280_000L, 100_000L, "M. Sekouba Kouyaté"),
                ClassroomEntity("c_tsm", "Terminale Sciences Mathématiques", "Lycée", "2025-2026", 3_150_000L, 250_000L, 350_000L, 150_000L, "M. Alpha Oumar Barry")
            )
        )

        dao.upsertStaffMembers(
            listOf(
                StaffMemberEntity("st_1", "M. Alpha Oumar Barry", "Professeur Principal", "Mathématiques", "621334455", "a.barry@kpc-boke.edu.gn", "Terminale SM"),
                StaffMemberEntity("st_2", "Mme Kadiatou Touré", "Enseignante", "Français & Littérature", "622445566", "k.toure@kpc-boke.edu.gn", "8ème Année B"),
                StaffMemberEntity("st_3", "M. Sekouba Kouyaté", "Enseignant", "Physique-Chimie", "625667788", "s.kouyate@kpc-boke.edu.gn", "10ème Année Sciences"),
                StaffMemberEntity("st_4", "M. Ousmane Sylla", "Instituteur Titulaire", "Cycle Primaire", "620112233", "o.sylla@kpc-boke.edu.gn", "6ème Année A")
            )
        )

        dao.upsertStudents(
            listOf(
                StudentEntity(
                    id = "stu_1",
                    matricule = "KPC-BK-26-001",
                    firstName = "Mohamed Lamine",
                    lastName = "Condé",
                    gender = "M",
                    birthDate = "14/05/2010",
                    classId = "c_10s",
                    className = "10ème Année Sciences",
                    levelName = "Collège",
                    schoolYear = "2025-2026",
                    parentId = "u_parent_1",
                    tuitionTotalGnf = 2_500_000L,
                    amountPaidGnf = 1_400_000L,
                    enrollmentStatus = "Réinscrit"
                ),
                StudentEntity(
                    id = "stu_2",
                    matricule = "KPC-BK-26-002",
                    firstName = "Fatoumata Binta",
                    lastName = "Condé",
                    gender = "F",
                    birthDate = "02/11/2014",
                    classId = "c_6a",
                    className = "6ème Année A",
                    levelName = "Primaire",
                    schoolYear = "2025-2026",
                    parentId = "u_parent_1",
                    tuitionTotalGnf = 1_800_000L,
                    amountPaidGnf = 1_200_000L,
                    enrollmentStatus = "Inscrit"
                ),
                StudentEntity(
                    id = "stu_3",
                    matricule = "KPC-BK-26-014",
                    firstName = "Thierno Amadou",
                    lastName = "Bangoura",
                    gender = "M",
                    birthDate = "21/03/2008",
                    classId = "c_tsm",
                    className = "Terminale Sciences Mathématiques",
                    levelName = "Lycée",
                    schoolYear = "2025-2026",
                    parentId = "u_parent_2",
                    tuitionTotalGnf = 3_150_000L,
                    amountPaidGnf = 2_100_000L,
                    enrollmentStatus = "Réinscrit"
                ),
                StudentEntity(
                    id = "stu_4",
                    matricule = "KPC-BK-26-021",
                    firstName = "Kadiatou",
                    lastName = "Bangoura",
                    gender = "F",
                    birthDate = "09/09/2012",
                    classId = "c_8b",
                    className = "8ème Année B",
                    levelName = "Collège",
                    schoolYear = "2025-2026",
                    parentId = "u_parent_2",
                    tuitionTotalGnf = 2_250_000L,
                    amountPaidGnf = 750_000L,
                    enrollmentStatus = "Inscrit"
                )
            )
        )

        dao.upsertGradeReports(
            listOf(
                GradeReportEntity(
                    id = "gr_1",
                    studentId = "stu_1",
                    term = "1er Trimestre",
                    schoolYear = "2025-2026",
                    average = 15.65,
                    rank = 3,
                    classSize = 42,
                    mention = "Très Bien",
                    subjectsSummary = "Mathématiques: 16.5/20 • Physique: 15.0/20 • Français: 14.5/20 • SVT: 16.0/20 • Anglais: 15.5/20",
                    isPublished = true,
                    publishedAt = now - 5 * day
                ),
                GradeReportEntity(
                    id = "gr_2",
                    studentId = "stu_2",
                    term = "1er Trimestre",
                    schoolYear = "2025-2026",
                    average = 16.20,
                    rank = 2,
                    classSize = 38,
                    mention = "Félicitations",
                    subjectsSummary = "Calcul: 17.0/20 • Français: 16.0/20 • Sciences d'observation: 15.5/20 • Histoire-Géo: 16.0/20",
                    isPublished = true,
                    publishedAt = now - 5 * day
                ),
                GradeReportEntity(
                    id = "gr_3",
                    studentId = "stu_3",
                    term = "1er Trimestre",
                    schoolYear = "2025-2026",
                    average = 14.80,
                    rank = 5,
                    classSize = 36,
                    mention = "Bien",
                    subjectsSummary = "Maths: 15.5/20 • Physique-Chimie: 14.5/20 • Philosophie: 13.5/20 • Anglais: 15.0/20",
                    isPublished = true,
                    publishedAt = now - 4 * day
                )
            )
        )

        dao.upsertTransactions(
            listOf(
                PaymentTransactionEntity(
                    id = "tx_1",
                    reference = "KPC-DEMO-2601",
                    studentId = "stu_1",
                    studentName = "Mohamed Lamine Condé",
                    className = "10ème Année Sciences",
                    parentId = "u_parent_1",
                    feeType = "INSCRIPTION",
                    amountGnf = 200_000L,
                    provider = "ORANGE_MONEY_GN",
                    payerPhone = "628445566",
                    receivingNumber = "611928352",
                    environment = "TEST_DEMO",
                    status = "CONFIRME",
                    providerReceiptId = "DEMO-OMGN-9841A2",
                    signatureVerified = true,
                    note = "Inscription annuelle (Mode Démo)",
                    createdAt = now - 15 * day,
                    confirmedAt = now - 15 * day
                ),
                PaymentTransactionEntity(
                    id = "tx_2",
                    reference = "KPC-DEMO-2602",
                    studentId = "stu_1",
                    studentName = "Mohamed Lamine Condé",
                    className = "10ème Année Sciences",
                    parentId = "u_parent_1",
                    feeType = "SCOLARITE_MENSUALITE",
                    amountGnf = 1_200_000L,
                    provider = "ORANGE_MONEY_GN",
                    payerPhone = "628445566",
                    receivingNumber = "611928352",
                    environment = "TEST_DEMO",
                    status = "CONFIRME",
                    providerReceiptId = "DEMO-OMGN-3102B9",
                    signatureVerified = true,
                    note = "Tranche 1 & 2 (Mode Démo)",
                    createdAt = now - 6 * day,
                    confirmedAt = now - 6 * day
                ),
                PaymentTransactionEntity(
                    id = "tx_3",
                    reference = "KPC-DEMO-2603",
                    studentId = "stu_2",
                    studentName = "Fatoumata Binta Condé",
                    className = "6ème Année A",
                    parentId = "u_parent_1",
                    feeType = "SCOLARITE_PARTIELLE",
                    amountGnf = 1_200_000L,
                    provider = "MTN_MOMO_GN",
                    payerPhone = "664123456",
                    receivingNumber = "611928352",
                    environment = "TEST_DEMO",
                    status = "CONFIRME",
                    providerReceiptId = "DEMO-MTNGN-5520C1",
                    signatureVerified = true,
                    note = "Versement scolarité primaire (Mode Démo)",
                    createdAt = now - 2 * day,
                    confirmedAt = now - 2 * day
                ),
                PaymentTransactionEntity(
                    id = "tx_4",
                    reference = "KPC-DEMO-2604",
                    studentId = "stu_3",
                    studentName = "Thierno Amadou Bangoura",
                    className = "Terminale Sciences Mathématiques",
                    parentId = "u_parent_2",
                    feeType = "SCOLARITE_MENSUALITE",
                    amountGnf = 2_100_000L,
                    provider = "ORANGE_MONEY_GN",
                    payerPhone = "624778899",
                    receivingNumber = "611928352",
                    environment = "TEST_DEMO",
                    status = "CONFIRME",
                    providerReceiptId = "DEMO-OMGN-7741D8",
                    signatureVerified = true,
                    note = "Règlement 1er & 2ème trimestres (Mode Démo)",
                    createdAt = now - 1 * day,
                    confirmedAt = now - 1 * day
                ),
                PaymentTransactionEntity(
                    id = "tx_5",
                    reference = "KPC-DEMO-2605",
                    studentId = "stu_4",
                    studentName = "Kadiatou Bangoura",
                    className = "8ème Année B",
                    parentId = "u_parent_2",
                    feeType = "SCOLARITE_MENSUALITE",
                    amountGnf = 250_000L,
                    provider = "ORANGE_MONEY_GN",
                    payerPhone = "624778899",
                    receivingNumber = "611928352",
                    environment = "TEST_DEMO",
                    status = "EN_ATTENTE",
                    providerReceiptId = "DEMO-OMGN-PENDING1",
                    signatureVerified = false,
                    note = "En attente de confirmation opérateur",
                    createdAt = now - 3_600_000L,
                    confirmedAt = null
                )
            )
        )

        dao.upsertStoreProducts(
            listOf(
                StoreProductEntity(
                    id = "prod_1",
                    name = "Certificat de Scolarité Officiel",
                    category = "DOCUMENTS_ADMINISTRATIFS",
                    description = "Document officiel cacheté et signé par la Direction de KPC Boké (téléchargeable après validation).",
                    priceGnf = 25_000L,
                    stockQty = 999,
                    isAvailable = true,
                    requiresAdminValidation = true,
                    isDigitalDownload = true
                ),
                StoreProductEntity(
                    id = "prod_2",
                    name = "Duplicata de Bulletin Trimestriel",
                    category = "DOCUMENTS_ADMINISTRATIFS",
                    description = "Copie certifiée conforme du bulletin trimestriel disponible au format numérique et papier.",
                    priceGnf = 15_000L,
                    stockQty = 999,
                    isAvailable = true,
                    requiresAdminValidation = false,
                    isDigitalDownload = true
                ),
                StoreProductEntity(
                    id = "prod_3",
                    name = "Attestation de Fréquentation",
                    category = "DOCUMENTS_ADMINISTRATIFS",
                    description = "Attestation administrative pour dossier de bourse, voyage ou transfert.",
                    priceGnf = 30_000L,
                    stockQty = 999,
                    isAvailable = true,
                    requiresAdminValidation = true,
                    isDigitalDownload = true
                ),
                StoreProductEntity(
                    id = "prod_4",
                    name = "Lot de 10 Cahiers 200 Pages KPC",
                    category = "FOURNITURES",
                    description = "Cahiers grand format papier 80g avec couverture institutionnelle KPC CONNECT.",
                    priceGnf = 85_000L,
                    stockQty = 140,
                    isAvailable = true,
                    requiresAdminValidation = false,
                    isDigitalDownload = false
                ),
                StoreProductEntity(
                    id = "prod_5",
                    name = "Kit Géométrie & Stylos",
                    category = "FOURNITURES",
                    description = "Trousse complète : compas, règle, équerre, rapporteur et 4 stylos.",
                    priceGnf = 45_000L,
                    stockQty = 85,
                    isAvailable = true,
                    requiresAdminValidation = false,
                    isDigitalDownload = false
                ),
                StoreProductEntity(
                    id = "prod_6",
                    name = "Uniforme Complet KPC (Bleu Marine & Or)",
                    category = "ARTICLES_SCOLAIRES",
                    description = "Tenue scolaire réglementaire brodée du blason KPC (toutes tailles disponibles).",
                    priceGnf = 180_000L,
                    stockQty = 62,
                    isAvailable = true,
                    requiresAdminValidation = false,
                    isDigitalDownload = false
                ),
                StoreProductEntity(
                    id = "prod_7",
                    name = "Carte Scolaire Sécurisée PVC",
                    category = "ARTICLES_SCOLAIRES",
                    description = "Badge élève officiel avec matricule KPC et code d'identification.",
                    priceGnf = 35_000L,
                    stockQty = 200,
                    isAvailable = true,
                    requiresAdminValidation = true,
                    isDigitalDownload = false
                )
            )
        )

        dao.upsertAnnouncements(
            listOf(
                AnnouncementEntity(
                    id = "ann_1",
                    title = "Réunion Générale des Parents d'Élèves",
                    content = "La Direction du Groupe Scolaire Kerfala Person Camara invite tous les parents à la réunion bilan du 1er trimestre ce samedi à 09h30 dans la grande salle de conférence à Boké.",
                    category = "Réunion",
                    authorName = "Mamadou Saliou Diallo – Direction",
                    targetAudience = "Tous les parents",
                    createdAt = now - 2 * day
                ),
                AnnouncementEntity(
                    id = "ann_2",
                    title = "Échéance de la 2ème tranche de scolarité",
                    content = "Les parents sont informés que le règlement de la mensualité de décembre peut être effectué directement via KPC CONNECT (compte comptable 611928352) ou au guichet.",
                    category = "Échéance",
                    authorName = "Service Comptabilité KPC",
                    targetAudience = "Parents d'élèves",
                    createdAt = now - 4 * day
                ),
                AnnouncementEntity(
                    id = "ann_3",
                    title = "Publication des bulletins du 1er Trimestre",
                    content = "Les bulletins du 1er trimestre sont désormais consultables dans l'espace Parents. Les duplicatas certifiés sont disponibles dans la Boutique Scolaire.",
                    category = "Pédagogie",
                    authorName = "Secrétariat Général KPC",
                    targetAudience = "Primaire, Collège & Lycée",
                    createdAt = now - 5 * day
                )
            )
        )

        dao.insertNotifications(
            listOf(
                NotificationEntity(
                    id = "not_1",
                    userId = "u_parent_1",
                    title = "Paiement confirmé (Démo)",
                    message = "Votre règlement de 1 200 000 GNF pour Fatoumata Binta Condé a été confirmé.",
                    type = "PAIEMENT_CONFIRME",
                    isRead = false,
                    relatedRef = "KPC-DEMO-2603",
                    createdAt = now - 2 * day
                ),
                NotificationEntity(
                    id = "not_2",
                    userId = "u_parent_1",
                    title = "Bulletin du 1er Trimestre disponible",
                    message = "Le bulletin de Mohamed Lamine Condé (Moyenne 15.65/20) est en ligne.",
                    type = "BULLETIN",
                    isRead = false,
                    relatedRef = "gr_1",
                    createdAt = now - 5 * day
                ),
                NotificationEntity(
                    id = "not_3",
                    userId = "ALL",
                    title = "Réunion générale samedi à 09h30",
                    message = "Rencontre parents-professeurs à l'établissement KPC Boké.",
                    type = "REUNION",
                    isRead = false,
                    createdAt = now - 2 * day
                )
            )
        )

        dao.insertAuditLog(
            AuditLogEntity(
                id = "log_init",
                actorId = "system",
                actorName = "Système KPC CONNECT",
                actorRole = "ADMIN_PRINCIPAL",
                action = "INITIALISATION",
                targetEntity = "Base de données",
                details = "Initialisation de la base locale KPC CONNECT avec données de démonstration.",
                createdAt = now - 30 * day
            )
        )
    }
}
