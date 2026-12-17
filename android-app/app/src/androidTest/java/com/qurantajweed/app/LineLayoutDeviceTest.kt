package com.qurantajweed.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** Draws passages at several font sizes and screen widths: no pixel may fall outside the screen. */
@RunWith(AndroidJUnit4::class)
class LineLayoutDeviceTest {
    @Test
    fun nothingIsDrawnPastTheScreenEdge() {
        val repo = QuranRepository(InstrumentationRegistry.getInstrumentation().targetContext)
        repo.ensureLoaded()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG)
        val pad = 300
        val bad = ArrayList<String>()
        var lines = 0
        for ((surah, from) in listOf(4 to 70, 17 to 40, 53 to 1)) for ((width, sp) in listOf(1074 to 30f, 1074 to 44f, 1074 to 64f, 700 to 64f)) {
            for (line in buildCenteredSurahLines(repo.getVersesForSurah(surah).drop(from - 1).take(14), sp, 2.8125f, width.toFloat(), repo)) {
                lines++
                val h = line.lineHeightPx.toInt() + 300
                val bmp = Bitmap.createBitmap(width + 2 * pad, h, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                val right = pad + ((width + line.contentWidth) * 0.5f).coerceIn(line.contentWidth + 2f, (width - 2f).coerceAtLeast(line.contentWidth + 2f))
                for (t in line.tokens) TajweedCanvasRenderer.drawColoredGlyphString(canvas, t.text, right - t.offsetFromLineRight - t.inkRightPx, 150 + line.lineHeightPx * 0.67f,
                    t.verse.page, repo.getTypefaceForFontId(t.verse.page), sp * 2.8125f * line.scale, repo, paint)
                val px = IntArray(bmp.width * h)
                bmp.getPixels(px, 0, bmp.width, 0, 0, bmp.width, h)
                var outside = false
                for (y in 0 until h) {
                    for (x in 0 until pad) if (px[y * bmp.width + x] ushr 24 > 60 || px[y * bmp.width + pad + width + x] ushr 24 > 60) outside = true
                }
                if (outside)
                    bad.add("$surah:${line.firstVerseNumber} ${sp}sp width $width")
                bmp.recycle()
            }
        }
        android.util.Log.i("LineLayoutDeviceTest", "$lines lines, ${bad.size} past the edge")
        assertEquals(emptyList<String>(), bad)
    }
}
