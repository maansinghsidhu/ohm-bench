package io.appfactory.ohmbench.data.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import io.appfactory.ohmbench.data.local.db.BomItemEntity
import io.appfactory.ohmbench.data.local.db.SavedCalculationEntity
import java.io.File
import java.io.FileOutputStream

object BomExporter {
    fun toCsv(items: List<BomItemEntity>): String {
        val sb = StringBuilder()
        sb.appendLine("Project,RefDes,Value,Package,Qty,Notes")
        for (item in items) {
            sb.append(escapeCsv(item.projectName)).append(',')
            sb.append(escapeCsv(item.referenceDesignator)).append(',')
            sb.append(escapeCsv(item.componentValue)).append(',')
            sb.append(escapeCsv(item.packageType)).append(',')
            sb.append(item.quantity).append(',')
            sb.appendLine(escapeCsv(item.notes))
        }
        return sb.toString()
    }

    fun writeCsvFile(context: Context, items: List<BomItemEntity>): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "ohmbench-bom.csv")
        file.writeText(toCsv(items))
        return file
    }

    fun writeJsonBackupFile(context: Context, snapshot: OhmBenchBackupSnapshot): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "ohmbench-backup.json")
        file.writeText(BackupCodec.encode(snapshot))
        return file
    }

    fun writeSchematicSpecPdf(
        context: Context,
        items: List<BomItemEntity>,
        calculations: List<SavedCalculationEntity>,
    ): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "ohmbench-schematic-spec.pdf")
        val document = PdfDocument()
        try {
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = document.startPage(pageInfo)
            drawSpecSheet(page.canvas, items, calculations)
            document.finishPage(page)
            FileOutputStream(file).use { out ->
                document.writeTo(out)
            }
        } finally {
            document.close()
        }
        return file
    }

    private fun drawSpecSheet(canvas: Canvas, items: List<BomItemEntity>, calculations: List<SavedCalculationEntity>) {
        val titlePaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(12, 26, 22)
                textSize = 18f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
        val headingPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(180, 83, 9)
                textSize = 13f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
        val monoPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(20, 35, 30)
                textSize = 10f
                typeface = Typeface.MONOSPACE
            }
        val linePaint =
            Paint().apply {
                color = Color.rgb(190, 205, 198)
                strokeWidth = 1f
            }

        var y = 48f
        canvas.drawText("OhmBench — Printable Schematic Spec & BOM", 36f, y, titlePaint)
        y += 16f
        canvas.drawLine(36f, y, 559f, y, linePaint)
        y += 24f

        canvas.drawText("Bill of Materials (${items.size} lines)", 36f, y, headingPaint)
        y += 18f
        if (items.isEmpty()) {
            canvas.drawText("No BOM items logged yet.", 36f, y, monoPaint)
            y += 16f
        } else {
            for (item in items.take(26)) {
                val line =
                    "${item.referenceDesignator.padEnd(6)} ${item.componentValue.padEnd(14)} " +
                        "${item.packageType.padEnd(10)} x${item.quantity}  [${item.projectName}]"
                canvas.drawText(line.take(78), 36f, y, monoPaint)
                y += 15f
            }
        }

        y += 16f
        canvas.drawLine(36f, y, 559f, y, linePaint)
        y += 22f
        canvas.drawText("Recent Bench Calculations (${calculations.size})", 36f, y, headingPaint)
        y += 18f
        for (calc in calculations.take(14)) {
            if (y > 800f) break
            canvas.drawText("[${calc.category}] ${calc.title}: ${calc.summary}".take(80), 36f, y, monoPaint)
            y += 15f
        }
    }

    private val formulaPrefixes = setOf('=', '+', '-', '@', '\t', '\r')

    private fun escapeCsv(value: String): String {
        val trimmedStart = value.trimStart()
        val neutralized =
            if (value.isNotEmpty() && (value[0] in formulaPrefixes || trimmedStart.firstOrNull() in formulaPrefixes)) {
                "'$value"
            } else {
                value
            }
        val escaped = neutralized.replace("\"", "\"\"")
        return if (
            escaped.contains(',') ||
            escaped.contains('"') ||
            escaped.contains('\n') ||
            escaped.contains('\r')
        ) {
            "\"$escaped\""
        } else {
            escaped
        }
    }
}
