package com.example.media

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.ui.theme.StudioCardPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object CardImageExporter {
    private fun fontResForKey(key: String): Int = when (key) {
        "space_grotesk" -> R.font.space_grotesk
        "plus_jakarta_sans" -> R.font.plus_jakarta_sans
        "syne" -> R.font.syne
        "poppins" -> R.font.poppins
        "montserrat" -> R.font.montserrat
        "playfair_display" -> R.font.playfair_display
        "cormorant_garamond" -> R.font.cormorant_garamond
        "outfit" -> R.font.outfit
        "jetbrains_mono" -> R.font.jetbrains_mono
        "fira_code" -> R.font.fira_code
        "pacifico" -> R.font.pacifico
        "dancing_script" -> R.font.dancing_script
        "caveat" -> R.font.caveat
        "lora" -> R.font.lora
        "bebas_neue" -> R.font.bebas_neue
        "oswald" -> R.font.oswald
        "dm_sans" -> R.font.dm_sans
        "cinzel" -> R.font.cinzel
        "inter" -> R.font.inter
        "roboto" -> R.font.roboto
        "open_sans" -> R.font.open_sans
        "lato" -> R.font.lato
        "raleway" -> R.font.raleway
        "nunito" -> R.font.nunito
        "merriweather" -> R.font.merriweather
        "abril_fatface" -> R.font.abril_fatface
        "lobster" -> R.font.lobster
        "permanent_marker" -> R.font.permanent_marker
        "righteous" -> R.font.righteous
        "comfortaa" -> R.font.comfortaa
        "quicksand" -> R.font.quicksand
        "anton" -> R.font.anton
        "bitter" -> R.font.bitter
        "source_code_pro" -> R.font.source_code_pro
        else -> R.font.space_grotesk
    }

    fun shareBitmap(context: Context, bitmap: Bitmap, title: String) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "texpark_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share $title"))
    }

    suspend fun shareBitmapAsync(context: Context, bitmap: Bitmap, title: String) {
        val uri = withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(dir, "texpark_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
        withContext(Dispatchers.Main) {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share $title"))
        }
    }

    fun renderTypographyCard(
        context: Context,
        headline: String,
        body: String,
        headingFontKey: String,
        bodyFontKey: String,
        palette: StudioCardPalette,
        fontSizeSp: Float,
        letterSpacingSp: Float
    ): Bitmap {
        val width = 1080
        val height = 1080
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                palette.startColor.toArgb(),
                palette.endColor.toArgb(),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(RectF(0f, 0f, width.toFloat(), height.toFloat()), 48f, 48f, bgPaint)

        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accentColor.toArgb()
            alpha = 40
        }
        canvas.drawCircle(920f, 180f, 220f, accentPaint)

        val headTypeface = ResourcesCompat.getFont(context, fontResForKey(headingFontKey)) ?: Typeface.DEFAULT_BOLD
        val bodyTypeface = ResourcesCompat.getFont(context, fontResForKey(bodyFontKey)) ?: Typeface.DEFAULT

        val textInt = palette.textColor.toArgb()
        val accentInt = palette.accentColor.toArgb()

        val headPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textInt
            textSize = (fontSizeSp * 2.5f).coerceIn(48f, 130f)
            typeface = headTypeface
            letterSpacing = (letterSpacingSp / 20f).coerceIn(-0.1f, 0.4f)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textInt
            alpha = 215
            textSize = 40f
            typeface = bodyTypeface
        }
        val tagPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentInt
            textSize = 28f
            typeface = Typeface.DEFAULT_BOLD
        }

        val pad = 96
        val contentWidth = width - pad * 2
        val headLayout = StaticLayout.Builder.obtain(
            headline.ifBlank { "Design with Intent" },
            0,
            headline.ifBlank { "Design with Intent" }.length,
            headPaint,
            contentWidth
        ).setAlignment(Layout.Alignment.ALIGN_CENTER).build()

        val bodyText = body.ifBlank { "Crafted in Texpark AI Studio" }
        val bodyLayout = StaticLayout.Builder.obtain(
            bodyText,
            0,
            bodyText.length,
            bodyPaint,
            contentWidth
        ).setAlignment(Layout.Alignment.ALIGN_CENTER).build()

        val totalH = headLayout.height + 40 + bodyLayout.height
        val startY = (height - totalH) / 2f

        canvas.save()
        canvas.translate(pad.toFloat(), startY)
        headLayout.draw(canvas)
        canvas.translate(0f, headLayout.height + 40f)
        bodyLayout.draw(canvas)
        canvas.restore()

        canvas.drawText("TEXPARK AI STUDIO", pad.toFloat(), height - 72f, tagPaint)
        return bitmap
    }
}
