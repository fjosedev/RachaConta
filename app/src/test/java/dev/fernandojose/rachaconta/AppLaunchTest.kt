package dev.fernandojose.rachaconta

import android.content.ComponentName
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.VectorDrawable
import android.os.Build
import android.util.TypedValue
import android.view.ViewGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.util.ReflectionHelpers

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [24, 26, 34])
class AppLaunchTest {
    @Test
    fun mainActivityLeavesSplashThemeAndShowsAppContent() {
        val context = RuntimeEnvironment.getApplication()
        val activityInfo =
            context.packageManager.getActivityInfo(
                ComponentName(context, MainActivity::class.java),
                0,
            )
        assertEquals(R.style.Theme_RachaConta_Starting, activityInfo.theme)

        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        try {
            val activity = controller.get()
            assertEquals(
                R.style.Theme_RachaConta,
                ReflectionHelpers.callInstanceMethod<Int>(activity, "getThemeResId"),
            )
            assertTrue(activity.findViewById<ViewGroup>(android.R.id.content).childCount > 0)
        } finally {
            controller.pause().stop().destroy()
        }
    }

    @Test
    fun launcherIconsUseSupportedDrawables() {
        val context = RuntimeEnvironment.getApplication()
        val icons = listOf(context.applicationInfo.icon, R.mipmap.ic_launcher_round)
        for (resource in icons) {
            val icon = context.getDrawable(resource)
            if (Build.VERSION.SDK_INT < 26) {
                assertTrue(icon is VectorDrawable)
            } else {
                assertTrue(icon is AdaptiveIconDrawable)
                val adaptiveIcon = icon as AdaptiveIconDrawable
                assertTrue(adaptiveIcon.background is ColorDrawable)
                assertEquals(
                    context.getColor(R.color.splash_background),
                    (adaptiveIcon.background as ColorDrawable).color,
                )
                assertTrue(adaptiveIcon.foreground is VectorDrawable)
            }
        }
    }

    @Test
    @Config(sdk = [26, 34])
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun launcherIconsContainWhiteReceiptOnBrandBackground() {
        val context = RuntimeEnvironment.getApplication()
        for (resource in listOf(context.applicationInfo.icon, R.mipmap.ic_launcher_round)) {
            val icon = context.getDrawable(resource)!!
            val bitmap = render(icon)
            var whitePixels = 0
            var backgroundPixels = 0
            for (y in 0 until bitmap.height) {
                for (x in 0 until bitmap.width) {
                    when (bitmap.getPixel(x, y)) {
                        Color.WHITE -> whitePixels++
                        context.getColor(R.color.splash_background) -> backgroundPixels++
                    }
                }
            }
            assertTrue("Receipt should be visible", whitePixels > 100)
            assertTrue("Brand background should be visible", backgroundPixels > 100)
        }

        val splashTheme = context.resources.newTheme()
        splashTheme.applyStyle(R.style.Theme_RachaConta_Starting, true)
        val iconValue = TypedValue()
        assertTrue(
            splashTheme.resolveAttribute(
                androidx.core.splashscreen.R.attr.windowSplashScreenAnimatedIcon,
                iconValue,
                true,
            )
        )
        val splashIcon = render(context.getDrawable(iconValue.resourceId)!!)
        var whitePixels = 0
        for (y in 0 until splashIcon.height) {
            for (x in 0 until splashIcon.width) {
                if (splashIcon.getPixel(x, y) == Color.WHITE) whitePixels++
            }
        }
        assertTrue("Splash receipt should be visible", whitePixels > 100)
    }

    private fun render(drawable: Drawable): Bitmap {
        val bitmap = Bitmap.createBitmap(108, 108, Bitmap.Config.ARGB_8888)
        drawable.setBounds(0, 0, bitmap.width, bitmap.height)
        drawable.draw(Canvas(bitmap))
        return bitmap
    }
}
