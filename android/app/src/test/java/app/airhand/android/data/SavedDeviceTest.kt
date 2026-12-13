package app.airhand.android.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

    /** 按设备记住的画质 / 编码 / 画面缩放：以前保存的设备没有这几项时都是 null（用全局默认），记了就存得住 */
    @Test
    fun qualityAndScaleAreOptionalAndRemembered() {
        val old = SavedDevice.parse(JSONObject().put("code", "123456").put("hostOs", "Windows"))
        assertEquals(null, old.preset)
        assertEquals(null, old.codec)
        assertEquals(null, old.scale)
        assertEquals(false, old.followViewport)
        val d = old.copy(preset = "hd", codec = "h265", scale = "fill", followViewport = true)
        assertEquals(d, SavedDevice.parse(d.toJson()))
    }
}
