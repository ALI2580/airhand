package app.airhand.android.data

import app.airhand.android.core.Codec
import app.airhand.android.core.Quality
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class SavedDeviceTest {
    /** 互换 Ctrl 和 ⌘：默认关闭（以前保存的设备没有这一项也是关闭），打开之后记得住 */
    @Test
    fun ctrlCommandSwapIsOffByDefaultAndRemembered() {
        val old = SavedDevice.parse(JSONObject().put("code", "482913").put("hostOs", "macOS"))
        assertFalse(old.swapCtrlCommand)
        val on = old.copy(swapCtrlCommand = true)
        assertEquals(on, SavedDevice.parse(on.toJson()))
    }

    /** 画质 / 编码 / 缩放：以前保存的设备没有这几项也是 null（用设置里的默认），记了之后记得住 */
    @Test
    fun qualityCodecAndScaleAreOptionalAndRemembered() {
        val old = SavedDevice.parse(JSONObject().put("code", "482913"))
        assertNull(old.quality)
        assertNull(old.codec)
        assertNull(old.scale)

        // 用户手调的自定义画质（不是任何一个预设）也要记得住
        val custom = old.copy(
            quality = Quality(90, 25_000, 2160, false),
            codec = Codec.H265.wire,
            scale = ScaleMode.FILL.id,
        )
        val back = SavedDevice.parse(custom.toJson())
        assertEquals(custom, back)
        assertEquals(Quality(90, 25_000, 2160, false), back.quality)
        assertEquals(ScaleMode.FILL, back.scale?.let { ScaleMode.of(it) })

        // 原画（短边 0）也合法
        val native = old.copy(quality = Quality(120, 50_000, 0))
        assertEquals(0, SavedDevice.parse(native.toJson()).quality?.maxShort)
    }

    /**
     * 「没记过」和「明确选了自动」是两回事：null 用设置里的默认，空字符串是用户在这台设备上选的自动。
     * 混了的话全局偏好会把用户选的自动盖掉。
     */
    @Test
    fun explicitAutoCodecIsDistinctFromNeverRecorded() {
        val never = SavedDevice.parse(JSONObject().put("code", "482913"))
        assertNull(never.codec)

        val auto = never.copy(codec = "")
        val back = SavedDevice.parse(auto.toJson())
        assertEquals("", back.codec)
        assertNull(Codec.fromWire(back.codec))

        val picked = never.copy(codec = Codec.H265.wire)
        assertEquals(Codec.H265, Codec.fromWire(SavedDevice.parse(picked.toJson()).codec))
    }

    /** 存下来的画质越界（换了版本、手改过存档）就当没记过，退回设置里的默认 */
    @Test
    fun outOfRangeQualityFallsBackToDefault() {
        fun withQuality(fps: Int, kbps: Int, maxShort: Int) = SavedDevice.parse(
            JSONObject().put("code", "482913").put(
                "quality",
                JSONObject().put("fps", fps).put("bitrateKbps", kbps).put("maxShort", maxShort),
            ),
        ).quality

        assertNull(withQuality(240, 4000, 1080))
        assertNull(withQuality(60, 50, 1080))
        assertNull(withQuality(60, 4000, 32))
        assertEquals(60, withQuality(60, 4000, 1080)?.fps)
    }
}
