# HDR Probe

Android 原生 HDR 能力检测与 HDR10 播放测试 App。

## 构建

打开 [Actions](https://github.com/SDCOM-0415/code_1/actions/workflows/android.yml)，选择 **Build Android APK → Run workflow**，构建完成后下载 `HDRProbe-debug-apk` artifact，解压获得 APK。

每次向 `main` 推送 App 或构建配置也会触发自动构建。

## 功能

- 查询 Android 显示器报告的 HDR10、HDR10+、Dolby Vision 和 HLG 类型。
- 枚举 HEVC、AV1 和 Dolby Vision 解码器。
- 构建时使用 FFmpeg 生成内置 HEVC Main10 / BT.2020 / PQ HDR10 测试片。
- 播放 HDR10 视频，复制诊断报告。
- 允许手动选择其他 HDR 视频（当前版本尚未内置 HDR10+、Dolby Vision、HDR Vivid 测试片）。

**注意：** 视频播放成功不等于已经确认屏幕进入 HDR 输出模式。此版本也无法直接验证 HDR Vivid 动态元数据。
