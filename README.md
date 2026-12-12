<div align="center">

<img src="app/src/main/res/drawable-nodpi/app_logo.png" width="120" height="120" alt="理的饭统 Logo" style="border-radius: 28px;" />

# 理的饭统

**南京理工大学（NJUST）校园卡账单与「瑞华暖心饭卡」完成度查询 Android 应用**

![Version](https://img.shields.io/badge/version-v1.0.0-6A3D9A)
![Platform](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84)
![Tech](https://img.shields.io/badge/Kotlin-Jetpack%20Compose%20%2B%20M3-7F52FF)
![Privacy](https://img.shields.io/badge/%E6%9E%B6%E6%9E%84-%E7%BA%AF%E6%9C%AC%E5%9C%B0%E9%9B%B6%E5%90%8E%E7%AB%AF-0F766E)

</div>

---

## 简介

**「理的饭统」**（谐音「你的饭桶」，意为「南理工的饭卡统计」）是一款面向南京理工大学学生的轻量级原生 Android 应用。

无需任何第三方服务器，仅通过本机直连南理工统一身份认证与校园卡系统，即可自动拉取校园卡消费流水、余额与补助记录，按月追踪「瑞华暖心饭卡」就餐次数与消费金额完成度，并支持按日查看早/午/晚/夜宵三餐花费与多维消费统计。

---

## 核心功能

### 1. 首页仪表盘
- **暖心饭卡完成度**：实时统计当月食堂就餐次数（默认基准 ≥ 60 次）与食堂消费金额（默认基准 ≤ ¥750），当月自动推算月底预计次数与预计消费；切换至历史月份时自动隐藏预测文案，仅展示当月实际总次数与消费。
- **每日消费与三餐花费**：支持 **`HorizontalPager` 左右滑动**查看本月每一天的总消费及早/午/晚/夜宵四餐金额；滑离当前日后，轻点日期标题即可平滑滚回今天（历史月份滚回最后有消费日）。
- **校园卡余额与补助**：完整解析实体卡余额（`db_balance`）、电子账户余额（`elec_accamt` / `accinfo`）与待圈存过渡余额（`unsettle_amount`），展示总可用余额及分项明细，独立统计当月补助入账。
- **无打扰异常提示**：同步正常时顶部保持极简无冗余状态字样；同步失败时右上角刷新按钮自动切换为红色感叹号，点击弹窗查看具体原因并一键重试。

### 2. 跨年 / 跨月自由查询
- 首页、流水页、统计页顶部月份胶囊均支持弹出 **年月选择器**，可跨年、跨月一键跳转任意历史月份账单，并支持一键「回到本月」。
- 历史月份数据拉取后自动归档至本地 Room 数据库，后续离线秒开，规避校园卡系统历史查询窗口限制。

### 3. 账单流水与商户自定义归类
- 按日分组展示明细，每个日期分组头直接汇总当日总支出与三餐花费摘要。
- 支持关键词搜索（带一键清空）与分类筛选（全部 / 食堂餐饮 / 非食堂 / 补助与充值）。
- 内置南理工食堂与非食堂识别规则（自动排除超市、水控、电费/`电子账户消费` 等非餐饮支出，非食堂与充值不标餐次），同时支持**点击任意流水按商户 ID 永久手动切换「计入食堂 / 已排除」**，立即重算全月数据。

### 4. 多维消费统计
- **收支结构概览**：食堂餐饮、非食堂支出、补助入账一目了然。
- **每日消费柱状图**：默认滚动至最新日期，点击任意日期柱子平滑展示该日总支出、四餐拆解与逐笔消费列表。
- **餐次分布 & 常去窗口**：展示早/午/晚/夜宵消费占比与 Top 5 常去食堂窗口排行。

### 5. 个性化设置与风控兜底
- **双主题配色**：默认「南理工紫」，支持一键切换「暖心琥珀橘」，自适应系统浅色/深色模式。
- **统计口径自定义**：支持自定义月度目标次数、金额基准线、**同餐次 20 分钟内多次刷卡合并计为 1 次**开关，以及自定义商户规则管理与恢复默认。
- **验证码 WebView 兜底**：原生 CAS 登录触发图形验证码时，可无缝切换至内嵌 WebView 完成验证并自动同步登录态。

---

## 隐私与安全

- **纯本地零后端**：本应用不包含任何第三方后端或数据上报，所有网络请求仅直连 `https://ids.njust.edu.cn` 与 `http://ecard.njust.edu.cn`。
- **本地加密存储**：学号、密码、Token 与免登 Cookie 均通过 Android Keystore 加密存储于本机，退出登录时一键清除。
- **防锁号保护**：内置单飞刷新锁（`Mutex`）与失败熔断机制，优先使用 `CASTGC` Cookie 无感续期，绝不无脑循环重试密码。

---

## 技术栈

- **语言与 UI**：Kotlin 2.0 + Jetpack Compose + Material 3 + 原生交互动效
- **架构**：单 Activity + MVVM + Repository / UseCase 分层
- **网络与认证**：OkHttp 4 + Retrofit 2 + Kotlinx Serialization + Jsoup（AES-128-CBC CAS 登录与 `https://ecard` 自动降级）
- **本地存储**：Room（KSP）+ DataStore Preferences + Android Keystore（AES-GCM）
- **金额与时间规范**：全链路金额按「分（`Long`）」精确计算避免浮点误差，时间统一按北京时间 `jndatetimeStr` 解析

---

## 本地构建指南

### 环境要求
- JDK 17
- Android SDK（`compileSdk = 35`，`minSdk = 26`）
- Gradle 8.11.1（项目已内置 Gradle Wrapper）

### 构建与测试
```bash
# 运行单元测试并打包 Debug APK
./gradlew testDebugUnitTest assembleDebug

# Windows PowerShell
.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon
```

生成的安装包位于：`app/build/outputs/apk/debug/app-debug.apk`。

---

## 后续规划

- [ ] 桌面小组件（Jetpack Glance）与后台定时静默刷新
- [ ] 宿舍剩余电量查询
- [ ] 月度/年度账单导出（CSV / JSON）

---

## 免责声明

本应用为个人开源工具，非南京理工大学官方出品。应用内的「暖心饭卡完成度」仅作个人规律就餐与食堂消费标尺参考，实际「瑞华暖心饭卡」资助资格与发放以学校大数据模型及学院审核结果为准。
