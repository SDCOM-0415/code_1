package com.sdcom.hdrprobe

import android.app.Activity
import android.os.Bundle
import android.os.Build
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.hardware.display.DisplayManager
import android.media.MediaCodecList
import android.media.MediaPlayer
import android.net.Uri
import android.view.Display
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity(), SurfaceHolder.Callback {
    private lateinit var surface: SurfaceView
    private lateinit var report: TextView
    private var player: MediaPlayer? = null
    private var status = "尚未播放"
    private var source = "内置 HDR10 测试视频"
    private val pickVideo = 400

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 14, 19)
        window.navigationBarColor = Color.rgb(12, 14, 19)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 18, 18, 12)
            setBackgroundColor(Color.rgb(12, 14, 19))
        }
        root.addView(TextView(this).apply {
            text = "HDR PROBE"
            textSize = 27f
            setTextColor(Color.WHITE)
        })
        surface = SurfaceView(this)
        surface.holder.addCallback(this)
        root.addView(surface, LinearLayout.LayoutParams(-1, (resources.displayMetrics.widthPixels * 0.52).toInt()))
        fun addButton(label: String, action: () -> Unit) {
            root.addView(Button(this).apply { text = label; setOnClickListener { action() } })
        }
        addButton("播放内置 HDR10 测试视频") {
            source = "内置 HDR10 测试视频"
            play(Uri.parse("android.resource://$packageName/${R.raw.hdr10_demo}"))
        }
        addButton("选择其他 HDR 视频（可选）") {
            val intent = android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT).apply {
                type = "video/*"
                addCategory(android.content.Intent.CATEGORY_OPENABLE)
            }
            startActivityForResult(intent, pickVideo)
        }
        addButton("停止播放") { stopPlayer(); status = "已停止"; updateReport() }
        addButton("复制诊断报告") {
            (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
                .setPrimaryClip(ClipData.newPlainText("HDR Probe", report.text))
            android.widget.Toast.makeText(this, "已复制", android.widget.Toast.LENGTH_SHORT).show()
        }
        val scroller = ScrollView(this)
        report = TextView(this).apply {
            textSize = 13f
            setTextColor(Color.rgb(220, 228, 238))
            setTextIsSelectable(true)
            setPadding(2, 12, 2, 30)
        }
        scroller.addView(report)
        root.addView(scroller, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        updateReport()
    }

    private fun play(uri: Uri) {
        stopPlayer()
        try {
            player = MediaPlayer().apply {
                setDisplay(surface.holder)
                setDataSource(this@MainActivity, uri)
                setOnPreparedListener {
                    it.start()
                    status = "正在播放（HDR 输出状态未验证）"
                    updateReport()
                }
                setOnErrorListener { _, what, extra ->
                    status = "播放失败：what=$what extra=$extra"
                    updateReport()
                    true
                }
                setOnCompletionListener { status = "播放完成"; updateReport() }
                prepareAsync()
            }
            status = "正在准备媒体"
        } catch (e: Exception) {
            status = "播放异常：${e.javaClass.simpleName}: ${e.message}"
        }
        updateReport()
    }

    private fun stopPlayer() {
        player?.let { try { it.stop() } catch (_: Exception) {}; it.release() }
        player = null
    }
    override fun onDestroy() { stopPlayer(); super.onDestroy() }
    override fun surfaceCreated(holder: SurfaceHolder) {}
    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {}
    override fun surfaceDestroyed(holder: SurfaceHolder) { stopPlayer() }

    @Deprecated("Legacy activity result")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: android.content.Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == pickVideo && resultCode == RESULT_OK) data?.data?.let {
            source = "用户选择的视频"
            play(it)
        }
    }

    private fun updateReport() {
        val display = (getSystemService(Context.DISPLAY_SERVICE) as DisplayManager).getDisplay(Display.DEFAULT_DISPLAY)
        val hdr = display?.hdrCapabilities
        val types = mapOf(
            Display.HdrCapabilities.HDR_TYPE_DOLBY_VISION to "Dolby Vision",
            Display.HdrCapabilities.HDR_TYPE_HDR10 to "HDR10",
            Display.HdrCapabilities.HDR_TYPE_HLG to "HLG",
            Display.HdrCapabilities.HDR_TYPE_HDR10_PLUS to "HDR10+"
        )
        val supported = hdr?.supportedHdrTypes?.map { types[it] ?: "未知类型 $it" } ?: emptyList()
        val codecs = MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos
            .filter { !it.isEncoder }
            .flatMap { codec ->
                codec.supportedTypes.filter {
                    it.equals("video/hevc", true) ||
                    it.equals("video/dolby-vision", true) ||
                    it.equals("video/av01", true) ||
                    it.equals("video/av1", true)
                }.map { mime ->
                    val profiles = try {
                        codec.getCapabilitiesForType(mime).profileLevels.joinToString { "${it.profile}/${it.level}" }
                    } catch (_: Exception) { "未知" }
                    "${codec.name} | $mime | profile/level=$profiles"
                }
            }
        report.text = "设备：${Build.MANUFACTURER} ${Build.MODEL}\nAndroid：${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})\n\n" +
            "屏幕报告 HDR 类型：${supported.ifEmpty { listOf("无 / 未报告") }.joinToString()}\n" +
            "亮度（nits）：最小=${hdr?.desiredMinLuminance}, 最大=${hdr?.desiredMaxLuminance}, 平均=${hdr?.desiredMaxAverageLuminance}\n" +
            "\n解码器：\n${codecs.ifEmpty { listOf("未发现") }.joinToString("\n")}\n" +
            "\n当前片源：$source\n播放状态：$status\n\n" +
            "说明：解码成功不等于 HDR 已触发。HDR Vivid 没有统一的 Android 标准 HDR 类型标识。"
    }
}
