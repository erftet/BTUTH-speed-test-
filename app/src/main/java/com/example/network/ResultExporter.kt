package com.example.network

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.example.model.SpeedUnit
import com.example.model.TestResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ResultExporter {

    suspend fun exportCsvAndShare(context: Context, results: List<TestResult>) {
        val file = withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val out = File(dir, "speedtest_results_${System.currentTimeMillis()}.csv")
            val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
            val sb = StringBuilder()
            sb.appendLine("id,timestamp,server_name,location,provider,download_mbps,upload_mbps,ping_ms,jitter_ms,packet_loss_pct,idle_latency_ms,dl_loaded_ms,ul_loaded_ms,dns_ms,connection_type,isp")
            results.forEach { r ->
                sb.append(r.id).append(',')
                sb.append('"').append(fmt.format(Date(r.timestamp))).append('"').append(',')
                sb.append('"').append(r.serverName.replace("\"", "\"\"")).append('"').append(',')
                sb.append('"').append(r.serverLocation.replace("\"", "\"\"")).append('"').append(',')
                sb.append(r.serverProvider.name).append(',')
                sb.append(r.downloadMbps).append(',')
                sb.append(r.uploadMbps).append(',')
                sb.append(r.pingMs).append(',')
                sb.append(r.jitterMs).append(',')
                sb.append(r.packetLossPercent).append(',')
                sb.append(r.idleLatencyMs).append(',')
                sb.append(r.downloadLoadedLatencyMs).append(',')
                sb.append(r.uploadLoadedLatencyMs).append(',')
                sb.append(r.dnsResponseMs).append(',')
                sb.append('"').append(r.connectionType).append('"').append(',')
                sb.append('"').append((r.ispName ?: "").replace("\"", "\"\"")).append('"')
                sb.appendLine()
            }
            out.writeText(sb.toString())
            out
        }
        shareFile(context, file, "text/csv", "Export SpeedTest CSV")
    }

    suspend fun exportJsonAndShare(context: Context, results: List<TestResult>) {
        val file = withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val out = File(dir, "speedtest_results_${System.currentTimeMillis()}.json")
            val array = JSONArray()
            results.forEach { r ->
                array.put(JSONObject().apply {
                    put("id", r.id)
                    put("timestamp", r.timestamp)
                    put("serverName", r.serverName)
                    put("serverLocation", r.serverLocation)
                    put("provider", r.serverProvider.name)
                    put("downloadMbps", r.downloadMbps)
                    put("uploadMbps", r.uploadMbps)
                    put("pingMs", r.pingMs)
                    put("jitterMs", r.jitterMs)
                    put("packetLossPercent", r.packetLossPercent)
                    put("idleLatencyMs", r.idleLatencyMs)
                    put("downloadLoadedLatencyMs", r.downloadLoadedLatencyMs)
                    put("uploadLoadedLatencyMs", r.uploadLoadedLatencyMs)
                    put("dnsResponseMs", r.dnsResponseMs)
                    put("connectionType", r.connectionType)
                    put("ispName", r.ispName ?: "")
                })
            }
            out.writeText(array.toString(2))
            out
        }
        shareFile(context, file, "application/json", "Export SpeedTest JSON")
    }

    suspend fun shareResultAsImage(context: Context, result: TestResult, unit: SpeedUnit) {
        val file = withContext(Dispatchers.Default) {
            val width = 1080
            val height = 1350
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            // Deep Liquid Glass gradient backdrop
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, width.toFloat(), height.toFloat(),
                    intArrayOf(
                        Color.parseColor("#050D1E"),
                        Color.parseColor("#0A1F42"),
                        Color.parseColor("#071329")
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

            // Ambient cyan & indigo aura blobs
            val auraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    120f, 160f, 920f, 900f,
                    Color.argb(90, 56, 189, 248),
                    Color.argb(40, 99, 102, 241),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(260f, 260f, 340f, auraPaint)
            canvas.drawCircle(860f, 980f, 360f, auraPaint)

            // Glass card container
            val cardRect = RectF(64f, 84f, width - 64f, height - 84f)
            val cardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(56, 255, 255, 255)
            }
            canvas.drawRoundRect(cardRect, 56f, 56f, cardFill)

            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3f
                shader = LinearGradient(
                    cardRect.left, cardRect.top, cardRect.right, cardRect.bottom,
                    Color.argb(170, 255, 255, 255),
                    Color.argb(40, 56, 189, 248),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(cardRect, 56f, 56f, borderPaint)

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 52f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#7DD3FC")
                textSize = 30f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#94A3B8")
                textSize = 28f
            }
            val bigSpeedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 104f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val unitLabel = if (unit == SpeedUnit.MB_PER_SEC) "MB/s" else "Mbps"
            val dlVal = if (unit == SpeedUnit.MB_PER_SEC) result.downloadMbps / 8.0 else result.downloadMbps
            val ulVal = if (unit == SpeedUnit.MB_PER_SEC) result.uploadMbps / 8.0 else result.uploadMbps

            canvas.drawText("SpeedTest Liquid Glass", 120f, 195f, titlePaint)
            canvas.drawText("BTUTH Edition • @BTUTH", 120f, 245f, subPaint)

            val dateStr = SimpleDateFormat("MMM dd, yyyy • HH:mm", Locale.US).format(Date(result.timestamp))
            canvas.drawText("${result.serverName} (${result.serverLocation})", 120f, 330f, labelPaint)
            canvas.drawText("${result.connectionType} • $dateStr", 120f, 375f, labelPaint)

            // Download & Upload blocks
            val metricCardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(45, 255, 255, 255)
            }
            canvas.drawRoundRect(RectF(110f, 430f, 520f, 680f), 36f, 36f, metricCardPaint)
            canvas.drawRoundRect(RectF(560f, 430f, 970f, 680f), 36f, 36f, metricCardPaint)

            canvas.drawText("DOWNLOAD", 145f, 495f, subPaint)
            canvas.drawText(String.format(Locale.US, "%.1f", dlVal), 145f, 600f, bigSpeedPaint)
            canvas.drawText(unitLabel, 145f, 648f, labelPaint)

            val ulTitlePaint = Paint(subPaint).apply { color = Color.parseColor("#A5B4FC") }
            canvas.drawText("UPLOAD", 595f, 495f, ulTitlePaint)
            canvas.drawText(String.format(Locale.US, "%.1f", ulVal), 595f, 600f, bigSpeedPaint)
            canvas.drawText(unitLabel, 595f, 648f, labelPaint)

            // Secondary diagnostics rows
            val statValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 42f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val rows = listOf(
                "Ping (Idle)" to "${result.pingMs} ms",
                "Jitter" to "${result.jitterMs} ms",
                "Packet Loss" to "${result.packetLossPercent} %",
                "DL Loaded Latency" to "${result.downloadLoadedLatencyMs} ms",
                "UL Loaded Latency" to "${result.uploadLoadedLatencyMs} ms",
                "1.1.1.1 DNS Response" to "${result.dnsResponseMs} ms"
            )
            var y = 765f
            rows.forEach { (k, v) ->
                canvas.drawText(k, 120f, y, labelPaint)
                val vWidth = statValPaint.measureText(v)
                canvas.drawText(v, width - 120f - vWidth, y, statValPaint)
                y += 76f
            }

            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#64748B")
                textSize = 26f
            }
            canvas.drawText("© 2026 BTUTH. All Rights Reserved.", 120f, height - 135f, footerPaint)

            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val out = File(dir, "speedtest_card_${System.currentTimeMillis()}.png")
            FileOutputStream(out).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
            }
            bitmap.recycle()
            out
        }
        shareFile(context, file, "image/png", "Share SpeedTest Result Card")
    }

    private fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }
}
