package dev.fernandojose.rachaconta

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppLaunchInstrumentedTest {
    @get:Rule val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun mainMenuIsVisibleAfterLaunch() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        composeRule.onNodeWithText(context.getString(R.string.main_menu_people)).assertIsDisplayed()
        composeRule
            .onNodeWithText(context.getString(R.string.main_menu_expenses))
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.main_menu_split)).assertIsDisplayed()
    }

    @Test
    fun launcherIconsRenderReceiptAndBrandBackground() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val backgroundColor = context.getColor(R.color.splash_background)
        for (resource in listOf(context.applicationInfo.icon, R.mipmap.ic_launcher_round)) {
            val drawable = requireNotNull(context.getDrawable(resource))
            val bitmap = Bitmap.createBitmap(108, 108, Bitmap.Config.ARGB_8888)
            drawable.setBounds(0, 0, bitmap.width, bitmap.height)
            drawable.draw(Canvas(bitmap))
            var whitePixels = 0
            var backgroundPixels = 0
            for (y in 0 until bitmap.height) {
                for (x in 0 until bitmap.width) {
                    when (bitmap.getPixel(x, y)) {
                        Color.WHITE -> whitePixels++
                        backgroundColor -> backgroundPixels++
                    }
                }
            }
            assertTrue("Receipt should be visible", whitePixels > 100)
            assertTrue("Brand background should be visible", backgroundPixels > 100)
        }
    }
}
