package com.shotlab.app.ui.utils

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.shotlab.app.R
import com.shotlab.app.ui.theme.DarkBackground
import com.shotlab.app.ui.theme.DarkExtendedColors
import com.shotlab.app.ui.theme.DarkOnBackground
import com.shotlab.app.ui.theme.DarkOnSurfaceVariant
import com.shotlab.app.ui.theme.DarkPrimary
import com.shotlab.app.ui.theme.DarkSecondary
import com.shotlab.app.ui.theme.DarkSurface
import com.shotlab.app.ui.theme.DarkTertiary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

/**
 * Generates a vertical 1080x1920 story-ready PNG card natively using [Bitmap] and [Canvas]
 * and shares it via [FileProvider] + [Intent.ACTION_SEND].
 */
object ShareCardGenerator {

    private const val CARD_WIDTH = 1080
    private const val CARD_HEIGHT = 1920

    suspend fun generateAndShare(
        context: Context,
        speedKmh: Double,
        forceN: Double,
        angleDeg: Double,
        isNewRecord: Boolean
    ): Boolean {
        return try {
            val file = withContext(Dispatchers.IO) {
                val bitmap = renderStoryBitmap(
                    context = context,
                    speedKmh = speedKmh,
                    forceN = forceN,
                    angleDeg = angleDeg,
                    isNewRecord = isNewRecord
                )
                val shareDir = File(context.cacheDir, "shares").apply { mkdirs() }
                val outFile = File(shareDir, "shotlab_resultado.png")
                FileOutputStream(outFile).use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                }
                bitmap.recycle()
                outFile
            }

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                Intent.createChooser(
                    shareIntent,
                    context.getString(R.string.share_card_chooser)
                )
            )
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun renderStoryBitmap(
        context: Context,
        speedKmh: Double,
        forceN: Double,
        angleDeg: Double,
        isNewRecord: Boolean
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(CARD_WIDTH, CARD_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgTop = DarkBackground.toArgb()
        val bgMid = DarkExtendedColors.canvasSkyBottom.toArgb()
        val bgBottom = DarkExtendedColors.canvasTurfBottom.toArgb()
        val neonGreen = DarkPrimary.toArgb()
        val cyan = DarkSecondary.toArgb()
        val gold = DarkTertiary.toArgb()
        val textWhite = DarkOnBackground.toArgb()
        val textMuted = DarkOnSurfaceVariant.toArgb()
        val surfaceCard = DarkSurface.toArgb()
        val gridColor = DarkExtendedColors.canvasGrid.toArgb()

        // 1. Night stadium vertical gradient background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, CARD_HEIGHT.toFloat(),
                intArrayOf(bgTop, bgMid, bgBottom),
                floatArrayOf(0f, 0.68f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, CARD_WIDTH.toFloat(), CARD_HEIGHT.toFloat(), bgPaint)

        // 2. Subtle stadium radial glow behind hero number
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                CARD_WIDTH / 2f,
                CARD_HEIGHT * 0.45f,
                560f,
                intArrayOf(DarkExtendedColors.trajectoryGlow.toArgb(), 0x00000000),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(CARD_WIDTH / 2f, CARD_HEIGHT * 0.45f, 560f, glowPaint)

        // 3. Subtle telemetry grid
        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = gridColor
            alpha = 70
            strokeWidth = 2f
        }
        for (x in 180 until CARD_WIDTH step 180) {
            canvas.drawLine(x.toFloat(), 0f, x.toFloat(), CARD_HEIGHT.toFloat(), gridPaint)
        }
        for (y in 240 until CARD_HEIGHT step 240) {
            canvas.drawLine(0f, y.toFloat(), CARD_WIDTH.toFloat(), y.toFloat(), gridPaint)
        }

        // 4. Top logo + brand title
        val logoDrawable = ContextCompat.getDrawable(context, R.drawable.ic_splash_logo)
        if (logoDrawable != null) {
            val logoSize = 220
            val left = (CARD_WIDTH - logoSize) / 2
            logoDrawable.setBounds(left, 140, left + logoSize, 140 + logoSize)
            logoDrawable.draw(canvas)
        }

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textWhite
            textSize = 62f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.14f
        }
        canvas.drawText(
            context.getString(R.string.app_name).uppercase(Locale.getDefault()),
            CARD_WIDTH / 2f,
            420f,
            brandPaint
        )

        // 5. Stylized luminous shot trail arc
        val arcPath = Path().apply {
            moveTo(110f, 1340f)
            quadTo(500f, 1020f, 940f, 1140f)
        }
        val trailGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 34f
            strokeCap = Paint.Cap.ROUND
            color = DarkExtendedColors.trajectoryGlow.toArgb()
        }
        val trailCorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 12f
            strokeCap = Paint.Cap.ROUND
            shader = LinearGradient(
                110f, 1340f, 940f, 1140f,
                cyan, neonGreen,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(arcPath, trailGlowPaint)
        canvas.drawPath(arcPath, trailCorePaint)

        val ballPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = textWhite }
        val ballStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = neonGreen
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        canvas.drawCircle(940f, 1140f, 24f, ballPaint)
        canvas.drawCircle(940f, 1140f, 24f, ballStroke)

        // 6. Optional "Nuevo récord" pill badge
        if (isNewRecord) {
            val badgeText = context.getString(R.string.result_new_record).uppercase(Locale.getDefault())
            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = gold
                style = Paint.Style.FILL
            }
            val badgeRect = RectF(CARD_WIDTH / 2f - 260f, 540f, CARD_WIDTH / 2f + 260f, 628f)
            canvas.drawRoundRect(badgeRect, 44f, 44f, badgePaint)

            val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = bgTop
                textSize = 38f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(badgeText, CARD_WIDTH / 2f, 598f, badgeTextPaint)
        }

        // 7. Giant hero speed number + unit
        val heroNumberPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = neonGreen
            textSize = 270f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            String.format(Locale.US, "%.0f", speedKmh),
            CARD_WIDTH / 2f,
            900f,
            heroNumberPaint
        )

        val heroUnitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textWhite
            textSize = 68f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            context.getString(R.string.result_unit_kmh_label),
            CARD_WIDTH / 2f,
            990f,
            heroUnitPaint
        )

        // 8. Secondary metrics card (Potencia & Ángulo)
        val cardRect = RectF(110f, 1410f, CARD_WIDTH - 110f, 1650f)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = surfaceCard
            alpha = 225
        }
        val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = neonGreen
            alpha = 90
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(cardRect, 40f, 40f, cardPaint)
        canvas.drawRoundRect(cardRect, 40f, 40f, cardBorderPaint)

        val metricLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textMuted
            textSize = 34f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        val metricValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textWhite
            textSize = 64f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        val leftColX = CARD_WIDTH * 0.31f
        val rightColX = CARD_WIDTH * 0.69f

        canvas.drawText(
            context.getString(R.string.stat_force_label),
            leftColX,
            1495f,
            metricLabelPaint
        )
        canvas.drawText(
            context.getString(R.string.unit_newton, forceN),
            leftColX,
            1585f,
            metricValuePaint
        )

        canvas.drawText(
            context.getString(R.string.video_result_angle),
            rightColX,
            1495f,
            metricLabelPaint
        )
        canvas.drawText(
            context.getString(R.string.unit_degrees, angleDeg),
            rightColX,
            1585f,
            metricValuePaint
        )

        // 9. Footer
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textMuted
            textSize = 36f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            context.getString(R.string.share_card_footer),
            CARD_WIDTH / 2f,
            1810f,
            footerPaint
        )

        return bitmap
    }
}
