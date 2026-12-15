package com.example.data.export

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.data.local.PaymentTransactionEntity
import com.example.data.local.SchoolSettingsEntity
import com.example.data.local.StudentEntity
import com.example.data.model.PaymentEnvironment
import com.example.data.model.PaymentFeeType
import com.example.data.model.PaymentProvider
import com.example.data.model.TransactionStatus
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PdfReceiptGenerator(private val context: Context) {

    fun formatGnf(amount: Long): String {
        val formatter = NumberFormat.getNumberInstance(Locale.FRANCE)
        return "${formatter.format(amount)} GNF"
    }

    fun generateReceiptPdf(
        tx: PaymentTransactionEntity,
        student: StudentEntity?,
        settings: SchoolSettingsEntity
    ): File {
        val receiptsDir = File(context.filesDir, "receipts").apply { mkdirs() }
        val safeRef = tx.reference.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val file = File(receiptsDir, "Recu_${safeRef}.pdf")

        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdf.startPage(pageInfo)
        val canvas = page.canvas

        drawReceiptPage(canvas, tx, student, settings)

        pdf.finishPage(page)
        FileOutputStream(file).use { out ->
            pdf.writeTo(out)
        }
        pdf.close()
        return file
    }

    private fun drawReceiptPage(
        canvas: Canvas,
        tx: PaymentTransactionEntity,
        student: StudentEntity?,
        settings: SchoolSettingsEntity
    ) {
        val navyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(14, 40, 77) }
        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(212, 175, 55) }
        val lightBoxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(244, 247, 252) }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(203, 213, 225)
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        val whiteTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val whiteSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(230, 236, 245)
            textSize = 10.5f
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(71, 85, 105)
            textSize = 10.5f
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            textSize = 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val amountPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(14, 40, 77)
            textSize = 20f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }

        // Top Navy Banner
        canvas.drawRect(0f, 0f, 595f, 118f, navyPaint)
        canvas.drawRect(0f, 114f, 595f, 118f, goldPaint)

        canvas.drawText(settings.schoolName, 36f, 44f, whiteTitlePaint)
        canvas.drawText("${settings.address} • ${settings.contactPhone}", 36f, 68f, whiteSubPaint)
        canvas.drawText("Devise : ${settings.motto}", 36f, 88f, whiteSubPaint)

        // Environment Watermark Badge if TEST_DEMO
        val env = PaymentEnvironment.safeValueOf(tx.environment)
        if (env == PaymentEnvironment.TEST_DEMO) {
            val demoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(180, 83, 9)
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawRect(36f, 134f, 559f, 162f, Paint().apply { color = Color.rgb(254, 243, 199) })
            canvas.drawText(
                "MODE TEST / DÉMONSTRATION (TRANSACTION FICTIVE NON COMPTABILISÉE EN BANQUE)",
                46f,
                152f,
                demoPaint
            )
        }

        val startY = if (env == PaymentEnvironment.TEST_DEMO) 182f else 148f
        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(14, 40, 77)
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("REÇU OFFICIEL DE PAIEMENT", 36f, startY, headingPaint)

        val dateFormat = SimpleDateFormat("dd/MM/yyyy 'à' HH:mm", Locale.FRANCE)
        val formattedDate = dateFormat.format(Date(tx.confirmedAt ?: tx.createdAt))
        canvas.drawText("Référence : ${tx.reference}", 36f, startY + 22f, labelPaint)
        canvas.drawText("Date : $formattedDate", 360f, startY + 22f, labelPaint)

        // Amount Highlight Card
        val boxTop = startY + 38f
        canvas.drawRoundRect(36f, boxTop, 559f, boxTop + 76f, 10f, 10f, lightBoxPaint)
        canvas.drawRoundRect(36f, boxTop, 559f, boxTop + 76f, 10f, 10f, borderPaint)
        canvas.drawText("MONTANT ENCAISSÉ (${settings.currency})", 52f, boxTop + 26f, labelPaint)
        canvas.drawText(formatGnf(tx.amountGnf), 52f, boxTop + 56f, amountPaint)
        val statusEnum = TransactionStatus.safeValueOf(tx.status)
        val statusColor = when (statusEnum) {
            TransactionStatus.CONFIRME -> Color.rgb(14, 122, 86)
            TransactionStatus.EN_ATTENTE -> Color.rgb(180, 83, 9)
            else -> Color.rgb(185, 28, 28)
        }
        canvas.drawText(
            "Statut : ${statusEnum.label.uppercase(Locale.FRANCE)}",
            365f,
            boxTop + 48f,
            Paint(valuePaint).apply { color = statusColor }
        )

        // Details Rows
        var y = boxTop + 106f
        val rows = listOf(
            "Élève" to tx.studentName,
            "Matricule" to (student?.matricule ?: "N/A"),
            "Classe / Niveau" to tx.className,
            "Année scolaire" to settings.activeSchoolYear,
            "Type de frais" to PaymentFeeType.safeValueOf(tx.feeType).label,
            "Moyen de paiement" to PaymentProvider.safeValueOf(tx.provider).label,
            "Téléphone payeur" to tx.payerPhone.ifBlank { "Guichet / Non renseigné" },
            "Compte bénéficiaire" to "${settings.beneficiaryName} (${tx.receivingNumber})",
            "ID Reçu opérateur" to tx.providerReceiptId.ifBlank { "En attente de validation" },
            "Vérification signature" to if (tx.signatureVerified) "Vérifiée" else "Non vérifiée",
            "Solde restant élève" to if (student != null) formatGnf(student.remainingBalanceGnf) else "N/A"
        )

        rows.forEachIndexed { index, (label, value) ->
            if (index % 2 == 0) {
                canvas.drawRect(36f, y - 16f, 559f, y + 10f, Paint().apply { color = Color.rgb(250, 251, 253) })
            }
            canvas.drawText(label, 46f, y, labelPaint)
            canvas.drawText(value.take(48), 235f, y, valuePaint)
            y += 30f
        }

        // Footer
        canvas.drawLine(36f, 752f, 559f, 752f, borderPaint)
        canvas.drawText(settings.receiptFooterNote.take(86), 36f, 774f, labelPaint)
        canvas.drawText(
            "KPC CONNECT • Groupe Scolaire Kerfala Person Camara – Boké, Guinée",
            36f,
            794f,
            labelPaint
        )
    }

    fun getShareUri(file: File): Uri {
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun sharePdf(file: File) {
        val uri = getShareUri(file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Reçu officiel KPC CONNECT - ${file.nameWithoutExtension}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Partager ou ouvrir le reçu PDF").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    fun printPdf(activityContext: Context, file: File) {
        val printManager = activityContext.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "KPC_CONNECT_${file.nameWithoutExtension}"
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: android.os.Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(file.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                try {
                    FileInputStream(file).use { input ->
                        FileOutputStream(destination?.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.localizedMessage)
                }
            }
        }
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }
}
