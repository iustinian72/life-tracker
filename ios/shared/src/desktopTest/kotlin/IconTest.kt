import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.ui.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.skia.*
import java.io.File
import kotlin.test.*

/** Draws the 28 app icons for Xcode out of the same drawings Android uses. */
class IconTest {
    @Test fun icons() { val dir = File("../App/LifeTracker/Assets.xcassets"); File(dir, "Contents.json").writeText("""{"info":{"author":"xcode","version":1}}"""); val seen = HashSet<Int>()
        ICONS.forEachIndexed { i, ic -> val s = ImageComposeScene(1024, 1024, Density(1f)) { Box(Modifier.fillMaxSize().background(ic.bg), Alignment.Center) { Image(painterResource(ic.art), null, Modifier.requiredSize(1536.dp)) } }; var png = ByteArray(0); for (k in 0..12) { val im = s.render(k * 16_000_000L); Thread.sleep(8); if (k == 12) { val b = Bitmap().apply { allocPixels(ImageInfo(1024, 1024, ColorType.RGBA_8888, ColorAlphaType.OPAQUE)) }; Canvas(b).drawImage(im, 0f, 0f); png = Image.makeFromBitmap(b).encodeToData()!!.bytes } }; s.close()
            val n = if (i == 0) "AppIcon" else ic.alias.substringAfterLast('.'); val d = File(dir, "$n.appiconset").apply { mkdirs() }; File(d, "icon.png").writeBytes(png); File(d, "Contents.json").writeText("""{"images":[{"filename":"icon.png","idiom":"universal","platform":"ios","size":"1024x1024"}],"info":{"author":"xcode","version":1}}"""); assertTrue(png.size > 4000, n); seen += png.contentHashCode() }
        assertEquals(28, seen.size) }
}
