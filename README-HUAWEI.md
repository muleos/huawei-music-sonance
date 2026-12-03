# 华为音乐（Android 车机客户端）

以开源播放器 [Sonance](https://github.com/gxslcl/Sonance) **2.5.7（versionCode 19）** 原版为底包重做，
界面沿用 2.5.7 原样，只在「在线音乐」里并列增加了华为音乐音源。

- 包名：`com.huawei.music.byd`
- 应用名：华为音乐
- 版本：versionName 2.5.7 / versionCode 25（高于上一版 24，可直接覆盖升级）
- ABI：仅 `arm64-v8a`

## 本次改动

### 1. 在线音乐新增音源切换
`OnlineMusic.kt` 的 `OnlineSources.all` 加入 `HuaweiSource`，与 `NeteaseSource` 并列。
在线音乐页顶部新增「音源：网易云 / 华为音乐」切换行，切到华为且未登录时自动弹登录面板，
右上角账号胶囊按当前音源显示对应账号（未登录显示「登录华为音乐 ▾」）。

### 2. 华为账号登录（两条路径）
`data/huawei/HuaweiAuth.kt`：OAuth authorize + PKCE(S256)，token 交换走
`https://oauth-login.cloud.huawei.com/oauth2/v3/token`，会话兑换走
`/music-odpapp-service/v5/service/userinfo/loginex`。

`ui/sheets/HuaweiLoginSheet.kt` 提供两档登录：
- **扫码登录（默认）**：桌面 UA 打开华为官方授权页，页面给出华为官方二维码，手机「华为账号」扫一扫确认，
  确认后页面跳 `hms://redirect_uri`，WebView 拦截该跳转拿到 code，本机自动完成登录。
- **账号登录**：手机 UA 打开同一授权页，华为账号 + 短信验证码登录。

### 3. 歌单 / 历史 / 推荐 / 猜你喜欢
`data/huawei/HuaweiSource.kt`、`HuaweiRecommender.kt` 与 2.6.6 一致：
- 歌单发现接口多类型 `contentTypes` 探测（合并数字 / 合并字符串 / 单类型数字 / 单类型字符串），并补查缺失类型；
- 收藏、历史、自建歌单上限 999，按账号（snsUserId）分域缓存；
- 自建大歌单按总数并行分页（50/页、4 页并发、上限 60 页），不完整只缓存 3 分钟，
  修复「歌单数量太多加载失败」；
- 日推、猜你喜欢（FM 分批追加）、榜单、收藏/历史首页均按华为账号锚定。

### 4. 队列音源修复
`SonanceViewModel.playRemoteTrackBatch` 原来把音源写死为网易云，华为曲目会串到网易云同 ID 曲目；
已改为按当前 `onlineSource` 取 ID 与入队。

### 5. 品牌化
- `applicationId` → `com.huawei.music.byd`；`app_name` → 华为音乐；
- 图标取华为官网华为音乐页官方图（768×768），生成各密度 legacy / 圆形 / 自适应图标；
- 新增 `activity-alias` `Icon_huawei` 并设为默认启动入口，旧 `Icon_s2_4` 关闭，
  并在 `AppIconSwitcher.reconcile` 做了一次性偏好迁移。

## 构建

```bash
export JAVA_HOME=/path/to/jdk17
export ANDROID_HOME=/path/to/android-sdk
./gradlew assembleDebug
```

产物：`app/build/outputs/apk/debug/app-debug.apk`（arm64-v8a）
