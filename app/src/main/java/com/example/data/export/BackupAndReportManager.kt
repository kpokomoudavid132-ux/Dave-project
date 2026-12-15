package com.example.data.export

import com.example.data.local.*
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BackupPayload(
    val settings: SchoolSettingsEntity?,
    val users: List<UserEntity>,
    val schoolYears: List<SchoolYearEntity>,
    val classrooms: List<ClassroomEntity>,
    val staff: List<StaffMemberEntity>,
    val students: List<StudentEntity>,
    val gradeReports: List<GradeReportEntity>,
    val transactions: List<PaymentTransactionEntity>,
    val products: List<StoreProductEntity>,
    val orders: List<StoreOrderEntity>,
    val announcements: List<AnnouncementEntity>
)

object BackupAndReportManager {

    fun buildTransactionsCsv(transactions: List<PaymentTransactionEntity>): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.FRANCE)
        val sb = StringBuilder()
        sb.appendLine("Reference;Date;Eleve;Classe;TypeFrais;MontantGNF;Prestataire;Telephone;Beneficiaire;Environnement;Statut;RecuOperateur")
        transactions.forEach { tx ->
            val dateStr = sdf.format(Date(tx.confirmedAt ?: tx.createdAt))
            sb.appendLine(
                listOf(
                    tx.reference,
                    dateStr,
                    tx.studentName,
                    tx.className,
                    tx.feeType,
                    tx.amountGnf.toString(),
                    tx.provider,
                    tx.payerPhone,
                    tx.receivingNumber,
                    tx.environment,
                    tx.status,
                    tx.providerReceiptId
                ).joinToString(";") { it.replace(";", ",") }
            )
        }
        return sb.toString()
    }

    fun serializeBackupJson(payload: BackupPayload): String {
        val root = JSONObject()
        root.put("schemaVersion", 1)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("platform", "KPC CONNECT")

        payload.settings?.let { s ->
            root.put("settings", JSONObject().apply {
                put("schoolName", s.schoolName)
                put("shortName", s.shortName)
                put("motto", s.motto)
                put("address", s.address)
                put("contactPhone", s.contactPhone)
                put("contactEmail", s.contactEmail)
                put("activeSchoolYear", s.activeSchoolYear)
                put("currency", s.currency)
                put("receivingNumber", s.receivingNumber)
                put("beneficiaryName", s.beneficiaryName)
                put("merchantOperator", s.merchantOperator)
                put("merchantVerificationStatus", s.merchantVerificationStatus)
                put("paymentEnvironment", s.paymentEnvironment)
                put("transactionFeePercent", s.transactionFeePercent)
                put("receiptFooterNote", s.receiptFooterNote)
            })
        }

        root.put("users", JSONArray().apply {
            payload.users.forEach { u ->
                put(JSONObject().apply {
                    put("id", u.id)
                    put("fullName", u.fullName)
                    put("email", u.email)
                    put("phone", u.phone)
                    put("passwordHash", u.passwordHash)
                    put("passwordSalt", u.passwordSalt)
                    put("role", u.role)
                    put("isActive", u.isActive)
                    put("isDemoAccount", u.isDemoAccount)
                    put("createdAt", u.createdAt)
                })
            }
        })

        root.put("schoolYears", JSONArray().apply {
            payload.schoolYears.forEach { y ->
                put(JSONObject().apply {
                    put("id", y.id)
                    put("label", y.label)
                    put("isActive", y.isActive)
                    put("startDate", y.startDate)
                    put("endDate", y.endDate)
                })
            }
        })

        root.put("classrooms", JSONArray().apply {
            payload.classrooms.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("level", c.level)
                    put("schoolYear", c.schoolYear)
                    put("tuitionAnnualGnf", c.tuitionAnnualGnf)
                    put("registrationFeeGnf", c.registrationFeeGnf)
                    put("monthlyInstallmentGnf", c.monthlyInstallmentGnf)
                    put("extraFeesGnf", c.extraFeesGnf)
                    put("teacherName", c.teacherName)
                })
            }
        })

        root.put("staff", JSONArray().apply {
            payload.staff.forEach { st ->
                put(JSONObject().apply {
                    put("id", st.id)
                    put("fullName", st.fullName)
                    put("roleTitle", st.roleTitle)
                    put("departmentOrSubject", st.departmentOrSubject)
                    put("phone", st.phone)
                    put("email", st.email)
                    put("assignedClass", st.assignedClass)
                    put("isActive", st.isActive)
                })
            }
        })

        root.put("students", JSONArray().apply {
            payload.students.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("matricule", s.matricule)
                    put("firstName", s.firstName)
                    put("lastName", s.lastName)
                    put("gender", s.gender)
                    put("birthDate", s.birthDate)
                    put("classId", s.classId)
                    put("className", s.className)
                    put("levelName", s.levelName)
                    put("schoolYear", s.schoolYear)
                    put("parentId", s.parentId)
                    put("tuitionTotalGnf", s.tuitionTotalGnf)
                    put("amountPaidGnf", s.amountPaidGnf)
                    put("enrollmentStatus", s.enrollmentStatus)
                })
            }
        })

        root.put("transactions", JSONArray().apply {
            payload.transactions.forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id)
                    put("reference", t.reference)
                    put("studentId", t.studentId)
                    put("studentName", t.studentName)
                    put("className", t.className)
                    put("parentId", t.parentId)
                    put("feeType", t.feeType)
                    put("amountGnf", t.amountGnf)
                    put("provider", t.provider)
                    put("payerPhone", t.payerPhone)
                    put("receivingNumber", t.receivingNumber)
                    put("environment", t.environment)
                    put("status", t.status)
                    put("providerReceiptId", t.providerReceiptId)
                    put("signatureVerified", t.signatureVerified)
                    put("note", t.note)
                    put("createdAt", t.createdAt)
                    t.confirmedAt?.let { put("confirmedAt", it) }
                })
            }
        })

        root.put("products", JSONArray().apply {
            payload.products.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("category", p.category)
                    put("description", p.description)
                    put("priceGnf", p.priceGnf)
                    put("stockQty", p.stockQty)
                    put("isAvailable", p.isAvailable)
                    put("requiresAdminValidation", p.requiresAdminValidation)
                    put("isDigitalDownload", p.isDigitalDownload)
                })
            }
        })

        root.put("orders", JSONArray().apply {
            payload.orders.forEach { o ->
                put(JSONObject().apply {
                    put("id", o.id)
                    put("orderNumber", o.orderNumber)
                    put("parentId", o.parentId)
                    put("studentId", o.studentId)
                    put("studentName", o.studentName)
                    put("itemsSummary", o.itemsSummary)
                    put("totalGnf", o.totalGnf)
                    put("paymentReference", o.paymentReference)
                    put("status", o.status)
                    put("requiresValidation", o.requiresValidation)
                    put("validatedBy", o.validatedBy)
                    put("downloadReady", o.downloadReady)
                    put("createdAt", o.createdAt)
                })
            }
        })

        root.put("announcements", JSONArray().apply {
            payload.announcements.forEach { a ->
                put(JSONObject().apply {
                    put("id", a.id)
                    put("title", a.title)
                    put("content", a.content)
                    put("category", a.category)
                    put("authorName", a.authorName)
                    put("targetAudience", a.targetAudience)
                    put("createdAt", a.createdAt)
                })
            }
        })

        return root.toString(2)
    }

    fun parseBackupJson(jsonText: String): BackupPayload {
        val root = JSONObject(jsonText)
        require(root.optString("platform") == "KPC CONNECT") {
            "Fichier de sauvegarde non reconnu pour KPC CONNECT."
        }

        val users = mutableListOf<UserEntity>()
        root.optJSONArray("users")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                users += UserEntity(
                    id = o.getString("id"),
                    fullName = o.getString("fullName"),
                    email = o.getString("email"),
                    phone = o.optString("phone"),
                    passwordHash = o.getString("passwordHash"),
                    passwordSalt = o.getString("passwordSalt"),
                    role = o.getString("role"),
                    isActive = o.optBoolean("isActive", true),
                    isDemoAccount = o.optBoolean("isDemoAccount", false),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }
        }

        val years = mutableListOf<SchoolYearEntity>()
        root.optJSONArray("schoolYears")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                years += SchoolYearEntity(
                    id = o.getString("id"),
                    label = o.getString("label"),
                    isActive = o.optBoolean("isActive", false),
                    startDate = o.optString("startDate"),
                    endDate = o.optString("endDate")
                )
            }
        }

        val classrooms = mutableListOf<ClassroomEntity>()
        root.optJSONArray("classrooms")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                classrooms += ClassroomEntity(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    level = o.getString("level"),
                    schoolYear = o.getString("schoolYear"),
                    tuitionAnnualGnf = o.getLong("tuitionAnnualGnf"),
                    registrationFeeGnf = o.getLong("registrationFeeGnf"),
                    monthlyInstallmentGnf = o.getLong("monthlyInstallmentGnf"),
                    extraFeesGnf = o.optLong("extraFeesGnf", 0L),
                    teacherName = o.optString("teacherName")
                )
            }
        }

        val staff = mutableListOf<StaffMemberEntity>()
        root.optJSONArray("staff")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                staff += StaffMemberEntity(
                    id = o.getString("id"),
                    fullName = o.getString("fullName"),
                    roleTitle = o.getString("roleTitle"),
                    departmentOrSubject = o.optString("departmentOrSubject"),
                    phone = o.optString("phone"),
                    email = o.optString("email"),
                    assignedClass = o.optString("assignedClass"),
                    isActive = o.optBoolean("isActive", true)
                )
            }
        }

        val students = mutableListOf<StudentEntity>()
        root.optJSONArray("students")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                students += StudentEntity(
                    id = o.getString("id"),
                    matricule = o.getString("matricule"),
                    firstName = o.getString("firstName"),
                    lastName = o.getString("lastName"),
                    gender = o.optString("gender", "M"),
                    birthDate = o.optString("birthDate"),
                    classId = o.getString("classId"),
                    className = o.getString("className"),
                    levelName = o.getString("levelName"),
                    schoolYear = o.getString("schoolYear"),
                    parentId = o.getString("parentId"),
                    tuitionTotalGnf = o.getLong("tuitionTotalGnf"),
                    amountPaidGnf = o.getLong("amountPaidGnf"),
                    enrollmentStatus = o.optString("enrollmentStatus", "Inscrit")
                )
            }
        }

        val txs = mutableListOf<PaymentTransactionEntity>()
        root.optJSONArray("transactions")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                txs += PaymentTransactionEntity(
                    id = o.getString("id"),
                    reference = o.getString("reference"),
                    studentId = o.getString("studentId"),
                    studentName = o.getString("studentName"),
                    className = o.getString("className"),
                    parentId = o.getString("parentId"),
                    feeType = o.getString("feeType"),
                    amountGnf = o.getLong("amountGnf"),
                    provider = o.getString("provider"),
                    payerPhone = o.optString("payerPhone"),
                    receivingNumber = o.optString("receivingNumber", "611928352"),
                    environment = o.optString("environment", "TEST_DEMO"),
                    status = o.getString("status"),
                    providerReceiptId = o.optString("providerReceiptId"),
                    signatureVerified = o.optBoolean("signatureVerified", false),
                    note = o.optString("note"),
                    createdAt = o.optLong("createdAt"),
                    confirmedAt = if (o.has("confirmedAt")) o.getLong("confirmedAt") else null
                )
            }
        }

        val products = mutableListOf<StoreProductEntity>()
        root.optJSONArray("products")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                products += StoreProductEntity(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    category = o.getString("category"),
                    description = o.optString("description"),
                    priceGnf = o.getLong("priceGnf"),
                    stockQty = o.optInt("stockQty", 0),
                    isAvailable = o.optBoolean("isAvailable", true),
                    requiresAdminValidation = o.optBoolean("requiresAdminValidation", false),
                    isDigitalDownload = o.optBoolean("isDigitalDownload", false)
                )
            }
        }

        val orders = mutableListOf<StoreOrderEntity>()
        root.optJSONArray("orders")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                orders += StoreOrderEntity(
                    id = o.getString("id"),
                    orderNumber = o.getString("orderNumber"),
                    parentId = o.getString("parentId"),
                    studentId = o.getString("studentId"),
                    studentName = o.getString("studentName"),
                    itemsSummary = o.getString("itemsSummary"),
                    totalGnf = o.getLong("totalGnf"),
                    paymentReference = o.optString("paymentReference"),
                    status = o.getString("status"),
                    requiresValidation = o.optBoolean("requiresValidation", false),
                    validatedBy = o.optString("validatedBy"),
                    downloadReady = o.optBoolean("downloadReady", false),
                    createdAt = o.optLong("createdAt")
                )
            }
        }

        val announcements = mutableListOf<AnnouncementEntity>()
        root.optJSONArray("announcements")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                announcements += AnnouncementEntity(
                    id = o.getString("id"),
                    title = o.getString("title"),
                    content = o.getString("content"),
                    category = o.optString("category", "Direction"),
                    authorName = o.optString("authorName", "Direction"),
                    targetAudience = o.optString("targetAudience", "Tous"),
                    createdAt = o.optLong("createdAt")
                )
            }
        }

        return BackupPayload(
            settings = null,
            users = users,
            schoolYears = years,
            classrooms = classrooms,
            staff = staff,
            students = students,
            gradeReports = emptyList(),
            transactions = txs,
            products = products,
            orders = orders,
            announcements = announcements
        )
    }
}
