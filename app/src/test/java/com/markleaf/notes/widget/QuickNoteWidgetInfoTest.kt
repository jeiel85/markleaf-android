package com.markleaf.notes.widget

import android.content.Context
import android.util.Xml
import androidx.test.core.app.ApplicationProvider
import com.markleaf.notes.R
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParser

/**
 * That the Quick Note widget can be shrunk below the size it is placed at (#731).
 *
 * Without `minResizeWidth`/`minResizeHeight` a launcher will not let the widget
 * go below `minWidth`/`minHeight` (about 3×3 cells), which is what the report
 * was about. One row is about 40dp and two columns about 110dp in Android's
 * widget sizing table.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class QuickNoteWidgetInfoTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `the widget can be resized down to one row and two columns`() {
        val parser = context.resources.getXml(R.xml.quick_note_widget_info)
        while (parser.next() != XmlPullParser.START_TAG) Unit

        // obtainStyledAttributes needs the ids in ascending order.
        val attrs = intArrayOf(
            android.R.attr.minWidth,
            android.R.attr.minHeight,
            android.R.attr.minResizeWidth,
            android.R.attr.minResizeHeight,
        )
        val values = context.obtainStyledAttributes(Xml.asAttributeSet(parser), attrs)
        val density = context.resources.displayMetrics.density
        fun dp(index: Int) = values.getDimension(index, -1f) / density
        val minWidth = dp(0)
        val minHeight = dp(1)
        val minResizeWidth = dp(2)
        val minResizeHeight = dp(3)
        values.recycle()

        assertTrue("minResizeWidth is missing", minResizeWidth > 0f)
        assertTrue("minResizeHeight is missing", minResizeHeight > 0f)
        assertTrue("must shrink narrower than it is placed", minResizeWidth < minWidth)
        assertTrue("must shrink shorter than it is placed", minResizeHeight < minHeight)
        assertTrue("one row tall must be allowed", minResizeHeight <= 40f)
        assertTrue("two columns wide must be allowed", minResizeWidth <= 110f)
    }
}
