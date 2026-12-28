package fr.kigagne.app

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import java.io.File
import java.text.DateFormat
import java.util.Date

/** Draws the final ranking as an image and opens the share sheet. */
fun shareResult(context: Context, game: Game) {
    val file = File(context.cacheDir, "shared/score.png").apply { parentFile?.mkdirs() }
    file.outputStream().use { resultImage(context, game.live()).compress(Bitmap.CompressFormat.PNG, 100, it) }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        clipData = ClipData.newRawUri(game.name, uri) // gives the share sheet access to the preview
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(send, context.getString(R.string.share)))
}

private fun resultImage(context: Context, game: Game): Bitmap {
    val width = 1080
    val margin = 60f
    val header = 290f
    val row = 130f
    val ranking = game.ranking()
    val height = (header + ranking.size * row + 110).toInt()
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(0xFF312E81.toInt())

    val paint = TextPaint(Paint.ANTI_ALIAS_FLAG)
    fun text(text: String, x: Float, y: Float, size: Float, color: Int, maxWidth: Float, align: Paint.Align = Paint.Align.LEFT, bold: Boolean = false) {
        paint.color = color
        paint.textSize = size
        paint.textAlign = align
        paint.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        val fitted = TextUtils.ellipsize(text, paint, maxWidth, TextUtils.TruncateAt.END).toString()
        canvas.drawText(fitted, x, y, paint)
    }

    val white = 0xFFFFFFFF.toInt()
    val soft = 0xFFC7D2FE.toInt()
    text(game.name, margin, 130f, 76f, white, width - 2 * margin, bold = true)
    val mode = context.getString(game.def?.title ?: R.string.g_free)
    val date = DateFormat.getDateInstance(DateFormat.LONG, context.resources.configuration.locales[0]).format(Date(game.updatedAt))
    text(if (mode == game.name) date else "$mode · $date", margin, 205f, 40f, soft, width - 2 * margin)

    ranking.forEachIndexed { i, (rank, player, score) ->
        val top = header + i * row
        val color = playerColor(player.color)
        val ink = textOn(color).toArgb()
        paint.color = color.toArgb()
        canvas.drawRoundRect(margin, top, width - margin, top + row - 18, 28f, 28f, paint)
        val base = top + 75
        text(if (rank == 1) "🏆" else "$rank", margin + 65, base, 50f, ink, 110f, Paint.Align.CENTER, bold = true)
        text(player.name, margin + 135, base, 50f, ink, 520f)
        text("$score", width - margin - 40, base, 60f, ink, 260f, Paint.Align.RIGHT, bold = true)
    }
    text(context.getString(R.string.app_name), width / 2f, height - 45f, 36f, soft, 400f, Paint.Align.CENTER)
    return bitmap
}
