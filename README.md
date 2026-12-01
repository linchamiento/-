<p align="center">
  <img src="doc/readme/app-icon.png" width="92" height="92" alt="声序应用图标：圆形底上的三道声波">
</p>

<h1 align="center">声序 · ShengXu AI 音乐创作工作台</h1>

<p align="center">
  <strong>让每一瞬灵感，都长出值得单曲循环的声音。</strong>
</p>

<p align="center">
  一套可 100% 私有化部署的全栈 AI 音乐创作工作台——将多模式编曲、633 个双语风格标签、音色克隆、灵感模板库、沉浸式全局播控与金融级任务防重扣引擎，浓缩进一块液态玻璃桌面。
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Vue-3.5-42b883?style=flat-square&logo=vuedotjs&logoColor=white" alt="Vue 3.5">
  <img src="https://img.shields.io/badge/TypeScript-5.8-3178c6?style=flat-square&logo=typescript&logoColor=white" alt="TypeScript 5.8">
  <img src="https://img.shields.io/badge/Spring%20Boot-3.4-6db33f?style=flat-square&logo=springboot&logoColor=white" alt="Spring Boot 3.4">
  <img src="https://img.shields.io/badge/Java-21-ea2d2e?style=flat-square&logo=openjdk&logoColor=white" alt="Java 21">
  <img src="https://img.shields.io/badge/MySQL-8.4-4479a1?style=flat-square&logo=mysql&logoColor=white" alt="MySQL 8.4">
  <img src="https://img.shields.io/badge/Redis-7.4-dc382d?style=flat-square&logo=redis&logoColor=white" alt="Redis 7.4">
  <img src="https://img.shields.io/badge/Docker%20Compose-One%20Click-2496ed?style=flat-square&logo=docker&logoColor=white" alt="Docker Compose">
</p>

<p align="center">
  <a href="#一我们为什么要做声序">为什么做声序</a> ·
  <a href="#二我们有什么用">适用人群与场景</a> ·
  <a href="#三为什么选择我们核心优势对比">为什么选择我们</a> ·
  <a href="#四我们实现了什么">核心功能全景</a> ·
  <a href="#五我们是如何实现的架构与工程解析">架构与实现解析</a> ·
  <a href="#六3-分钟在自己的机器上运行">极速部署</a> ·
  <a href="doc/API功能文档.md">API 文档</a>
</p>

![声序创作工作台：左侧多模式创作面板与右侧作品库联动，底部常驻全局播放器](doc/readme/workbench.jpg)

---

### 30 秒看懂声序

| 创作深度 | 资产沉淀 | 工程可靠性 | 性能与体验 | 私有化掌控 |
| :---: | :---: | :---: | :---: | :---: |
| **3 大模式 · 633 标签** | **3 模型 · 私人模板库** | **幂等下单 · 失败自动退款** | **入口资源缩减 85.28%** | **4 容器一键启停** |
| 简易 / 高级 / 音效全覆盖，支持音色克隆与普粤注音 | V6 / V6 Wild / V6 Mini 保留草稿切换，好配方一键复用 | 分布式锁调度、僵死任务自愈、六重安全防线 | WebGPU 液态玻璃交互，桌面 / 手机自适应 | MySQL + Redis + 持久卷全自管，密钥绝不下发前端 |

---

## 一、我们为什么要做声序？

很多人第一次接触 AI 音乐时，都会经历同样的落差：

> 写下了一句很打动自己的灵感，却要在不同的聊天框、零散的网页和临时文件之间来回折腾——**好不容易试出一套绝佳的风格词，下一次打开，又要面对一张空白表单。**

而如果你是一名开发者或团队负责人，直接对接上游音乐生成 API 会遇到更棘手的现实问题：

1. **接口不是产品**：上游只给生硬的 HTTP 接口，没有创作面板、没有多版本试听对比、没有全局跨页播放器，更没有个人作品库与分享页。
2. **中文创作门槛高**：英文音乐术语记不住、歌曲段落结构难把控、中文与粤语歌词咬字不稳定，普通表单根本帮不上忙。
3. **误操作与重复扣费代价大**：弱网点两下按钮就扣双倍积分？切个模型把写了半小时的歌词冲掉了？网络超时到底成没成、该不该退积分？
4. **“套壳 Demo”上不了生产**：API Key 暴露在前端、没有限流防刷、音频下载代理存在 SSRF 风险、没有完整的积分账本与权限隔离。

**声序（ShengXu）正是为了终结这些割裂体验而生。**

我们不只想做一个“能调接口出声音”的玩具，而是想打造一个**既让创作者顺手、又让开发者放心的生产级自部署 AI 音乐工作台**——把灵感捕捉、精细编曲、多版试听、模板沉淀、作品分享与后端可靠性真正连成一条丝滑闭环。

```mermaid
flowchart LR
    subgraph BEFORE["传统碎片化方案 / 简易 Demo"]
        P1["每次从空白表单重头写起"]
        P2["英文曲风术语记不住、咬字难控"]
        P3["生成与听歌割裂、切页断播"]
        P4["网络抖动重复扣费、密钥裸奔"]
    end

    subgraph AFTER["声序 · 一站式生产级工作台"]
        S1["草稿自动防丢 + 私人模板库一键复用"]
        S2["633 个双语标签 + 11 种曲式 + 普粤注音"]
        S3["左写右听工作台 + 全局跨页播放器 + 分享页"]
        S4["幂等防重扣 + 失败自动退款 + 六重安全防线"]
    end

    P1 -->|"资产化沉淀"| S1
    P2 -->|"中文深度适配"| S2
    P3 -->|"沉浸式闭环"| S3
    P4 -->|"工程级兜底"| S4
```

---

## 二、我们有什么用？

无论你是想**立刻写出一首好听的歌**，还是想**自建一套可控的 AI 音乐站点**，或是想**深入学习一个真实可运行的生产级全栈 AI 应用**，声序都能直接帮到你：

| 如果你是…… | 你能用声序做什么 | 你获得的直接价值 |
| :--- | :--- | :--- |
| **音乐爱好者 / 短视频与播客创作者** | 用自然语言或自填歌词写歌，从 633 个中英双语标签里挑曲风，做纯音乐配乐或循环音效，试听多版本并一键下载或生成 7 天分享链接 | **零乐理门槛出成品**，好用的风格搭配存成个人模板，下一首歌 10 秒起手 |
| **自部署玩家 / 工作室 / 私有化团队** | 一条 `docker compose up` 在自有服务器拉起完整站点，统一管理账号、注册初始积分与消耗流水，后端集中托管 `SUNO_API_KEY` | **数据与密钥完全自有**，成员无需接触上游密钥，成本与额度透明可审计 |
| **全栈 / AI 应用工程师** | 直接阅读并二开完整的 Vue 3 + Spring Boot 3 工程：异步任务状态机、Redis 分布式锁、Lua 原子限流、SSRF 防护、WebGPU 液态玻璃引擎 | **省去数周脚手架与踩坑时间**，直接拿走经过自动化测试与实测验证的生产架构 |

---

## 三、为什么选择我们？核心优势对比

市面上不缺几百行代码拼出来的“API 套壳界面”，但真正决定一个项目能不能**天天用、放心部署、长期维护**的，藏在细节和工程底座里。

### 声序 vs. 原始 API / 常见套壳 Demo

| 对比维度 | 直接调用上游 API | 常见简易套壳 Demo | 声序（ShengXu） |
| :--- | :---: | :---: | :--- |
| **创作与试听一体化** | ❌ 无界面 | ⚠️ 简单表单 + 原生 audio | ✅ 左写右听工作台 + 全局跨页播放器 + 播放队列 / 详情 / 收藏 / 评论 |
| **专业控制与中文友好度** | ❌ 需手写英文 JSON | ⚠️ 仅基础输入框 | ✅ 简易 / 高级 / 音效三模式、**633 个双语标签**、11 种曲式标记、**普通话拼音 / 粤语粤拼注音**、音色克隆 |
| **模型切换与灵感沉淀** | ❌ 无记录 | ❌ 刷新即丢 | ✅ **3 模型保留草稿切换** + 精选/私有模板库 + 浏览器分用户自动草稿落盘 |
| **防误点与防丢稿** | ❌ 无 | ❌ 极易误覆盖 | ✅ 套用模板前二次确认保护草稿、未保存编辑离页拦截、选模型/存模板绝不误触生成 |
| **任务一致性与防重扣** | ❌ 自行处理 | ⚠️ 弱网双击易扣两次 | ✅ **`Idempotency-Key` 幂等下单** + 事务扣分 + 分布式锁 + 明确失败/超时**自动全额退款** + `UNCERTAIN` 防重发 |
| **安全防护等级** | ⚠️ 易泄露密钥 | ❌ 常见裸奔无鉴权 | ✅ **HttpOnly JWT + Redis 会话吊销**、Cookie CSRF、Lua 原子限流、**SSRF 下载校验**、85 条接口白名单、RBAC |
| **界面美学与性能表现** | ❌ 无 | ⚠️ 粗糙卡顿 | ✅ **WebGPU 液态玻璃**（自动优雅降级）+ 实测**入口资源体积缩减 85.28%** |
| **部署与二次开发** | ⚠️ 需从零搭后端 | ⚠️ 缺迁移与测试 | ✅ **Docker Compose 4 容器编排** + Flyway 12 版本化迁移 + 前后端自动化测试套件 |

### 我们的 5 大核心护城河

1. **真正懂中文创作者的精细工作台**：支持一键插入 `[Intro]` / `[Verse]` / `[Chorus]` / `[Bridge]` 等 11 种曲式段落标记；独创按比例（25% / 50% / 75% / 100%）将歌词转为**普通话拼音或粤语粤拼**（按需懒加载字典），帮助提升 AI 演唱中文与粤语的咬字准确度。
2. **绝不让灵感白费，也绝不让积分白扣**：编辑表单防抖自动落盘（250ms 合并 + 1000ms 最长等待 + 离页/隐藏即时刷新），按账号隔离草稿；后端以数据库唯一幂等键与乐观锁保障“一次提交只扣一次费”，生成失败或轮询超时自动退回积分并留痕可查。
3. **一眼惊艳的液态玻璃（Liquid Glass）质感**：以暮色湖景为底、深色清透液态玻璃为层，结合 `IntersectionObserver` 视口预热与单帧合批调度，在保留细腻折射与动态交互的同时，让模式切换的全局场景扫描次数从 `19` 次降为 `0` 次；不支持 WebGPU 的环境自动平滑降级。
4. **开箱即生产的安全体系**：从网关安全响应头、防点击劫持，到后端 5 组独立 Redis Lua 滑动窗口限流，再到音频代理下载逐跳校验 HTTPS 域名白名单与 DNS 内网 IP（阻断 SSRF），以及 Swagger 文档与高级网关的 `ADMIN` 角色隔离，每一层都按生产标准加固。
5. **诚实透明、架构清晰**：前端 Vue 3.5 + TypeScript 5.8，后端 Java 21 + Spring Boot 3.4 + MyBatis Plus + Flyway，所有业务表、调度锁、上游适配与测试脚本边界清晰，无黑盒依赖，拿来即可部署或魔改。

---

## 四、我们实现了什么？

### 功能全景图

```mermaid
flowchart TB
    ROOT["声序 · AI 音乐创作工作台"]

    ROOT --> M1["1. 灵感与模型发现"]
    ROOT --> M2["2. 全能创作工作台"]
    ROOT --> M3["3. 作品库与全局播控"]
    ROOT --> M4["4. 账户、积分与管理底座"]

    M1 --> M1A["模型广场: V6 / V6 Wild / V6 Mini 保留草稿切换"]
    M1 --> M1B["灵感模板库: 精选模板 + 个人私有模板 CRUD"]
    M1 --> M1C["URL 持久化筛选/分页 + 草稿防覆盖保护"]

    M2 --> M2A["简易模式: 灵感描述 / 一键 AI 灵感 / 快速出歌"]
    M2 --> M2B["高级模式: 633 双语标签 / 负面标签 / 怪异度与风格权重 / 时长与多样性"]
    M2 --> M2C["歌词工坊: AI 写词 / 11 种曲式标记 / 普通话拼音与粤语粤拼"]
    M2 --> M2D["音效与音频: 单次或循环音效 / 参考音上传 / 音色克隆与现场录音"]

    M3 --> M3A["作品库: 关键词防乱序搜索 / 分类筛选 / 收藏 / 详情 / 软删除"]
    M3 --> M3B["全局播放器: 切页不中断 / 播放队列 / 进度定位 / 音量控制"]
    M3 --> M3C["互动与分发: 作品评论 / 7 天有效期公开分享页 / SSRF 安全下载"]

    M4 --> M4A["认证与资料: 邮箱注册登录 / 头像上传 / HttpOnly JWT + Redis 吊销"]
    M4 --> M4B["积分账本: 注册赠 100 积分 / 普通 10 分 / Max Mode 20 分 / 失败自动退还"]
    M4 --> M4C["管理与扩展: 85 条白名单 Suno 网关 / 角色隔离 / Swagger 开关控制"]
```

### 核心模块详单

| 模块 | 路由 / 入口 | 已实现的完整能力 |
| :--- | :--- | :--- |
| **创作工作台** | `/create` | 简易 / 高级 / 音效三模式切换；633 个双语风格标签（覆盖曲风、情绪、人声与语言、编制、节奏曲式、音效处理、制作音质、场景、年代 9 大维度）；AI 灵感生成与风格增强；AI 写词、11 种曲式段落插入、普通话拼音/粤语粤拼注音；参考音频上传与作品翻唱；音色克隆（支持文件上传、麦克风直录 WAV、从作品片段提取）；右侧实时作品列表联动 |
| **模型广场** | `/models` | 集中对比与切换 `suno-v6`、`suno-v6-wild`、`suno-v6-mini` 三款模型；识别当前草稿已选模型；一键带入创作台且**完整保留当前草稿内容**，不误触发生成 |
| **灵感模板库** | `/inspiration` | 内置官方精选模板 + 账号私有模板（增删改查、另存为）；支持按来源、关键词、风格、情绪筛选并持久化至 URL，刷新/返回不丢状态；逐字段错误校验、未保存编辑取消/离页保护、套用前确认是否替换现有草稿 |
| **我的音乐库** | `/library` | 个人作品归档、关键词防抖+请求序号防乱序搜索、失败明确重试提示、收藏切换、单曲详情查看、安全删除并同步移出播放队列 |
| **全局播控与分享** | 常驻底栏 + `/share/:token` | 跨页面持续播放、播放队列管理、正在播放面板、作品评论区、生成 7 天有效期的公开分享链接（统计访问次数）、经服务端域名与 DNS 校验的安全 MP3 下载 |
| **账户与积分中心** | `/login` · `/profile` | 邮箱注册（自动赠送 100 积分）、登录、安全注销（即时清理 Redis 会话）；修改用户名与上传头像；实时积分余额与完整流水账单（`GRANT` / `CONSUME` / `REFUND`） |
| **管理员网关** | `/admin-test`（仅 `ADMIN`） | 收录 85 条经正则路径白名单校验的上游 Suno 能力（创作、歌词、音色、编辑、分轨导出、授权等），严格按角色与防路径穿越规则放行 |

### 界面实机预览

#### 1. 选模型，或直接借一个好灵感

| 模型广场（无损保留草稿切换） | 灵感模板库（精选 + 私人私有配方） |
| :---: | :---: |
| ![模型广场：V6、V6 Wild、V6 Mini 三个模型入口](doc/readme/models.jpg) | ![灵感模板库：按关键词、风格与情绪筛选，支持个人私有模板](doc/readme/inspiration.jpg) |
| 同一份歌词与描述，快速对比 V6 系列不同模型的编曲表现，无需重新填写表单。 | 支持关键词/风格/情绪组合筛选与个人私有模板管理，好灵感随时沉淀复用。 |

#### 2. 离开电脑，手机上也能接着写、接着听

<p align="center">
  <img src="doc/readme/mobile.jpg" width="300" alt="声序手机创作界面：切换创作面板和作品列表，填写歌曲描述并控制播放器">
</p>

手机端通过「创作面板 / 作品列表」顺滑切换，完整保留描述、歌词、模板编辑（375px 窄屏专项适配）与底部播放器控制。

> <sub>**说明**：导航中的「灵感社区」提供精选模板与账号私有模板库，个人模板仅本人可见且不公开发布。声序通过 `suno-api.io` 接入上游音乐生成，自部署后需配置有效 `SUNO_API_KEY` 并承担上游调用费用；截图取自本机运行记录，细节随迭代可能略有演进。</sub>

---

## 五、我们是如何实现的？（架构与工程解析）

我们希望技术决策者与开发者无需翻完整个仓库，只看下面 **5 张架构图 + 2 张工程表**，就能彻底看懂声序的底层设计。

### 1. 从念头到单曲：创作飞轮数据流

```mermaid
flowchart LR
    A["写下描述 / 歌词 / 选 633 标签"] --> C["参数精调与模型选择"]
    B["模型广场 / 灵感模板库"] -->|"带入参数且保护草稿"| C
    R["参考音频 / 音色克隆"] --> C
    C -->|"自动防抖落盘 localStorage"| D["本地草稿安全保存"]
    C -->|"存为私有模板"| H["MySQL 私人模板表"]
    H --> B
    C -->|"用户主动确认生成"| E["携带 Idempotency-Key 下单"]
    E --> F["后台异步调度与轮询"]
    F --> G["作品入库 · 试听 · 评论 · 下载 · 分享"]
```

> 选模型、套模板、保存模板与编辑草稿**均不会触发任何扣费或生成调用**；只有用户明确点击生成后，才创建任务并扣除对应积分（标准模式 `10` 积分，Max Mode `20` 积分）。

### 2. 全栈部署与系统架构图

```mermaid
flowchart TB
    subgraph CLIENT["浏览器客户端 · Vue 3.5 + TypeScript + Pinia"]
        UI["多模式工作台 / 模板库 / 作品库 / 全局播控"]
        GL["WebGPU 液态玻璃运行时 · 视口预热 + 单帧合批"]
        DR["分用户自动草稿落盘 + 路由懒加载预热"]
    end

    subgraph EDGE["边缘网关 · Nginx 1.27 Alpine (Port 8098)"]
        NG["Gzip 压缩 / 哈希资源 immutable 缓存 / 安全响应头 / 反向代理"]
    end

    subgraph APP["后端服务 · Spring Boot 3.4 + Java 21 (Port 8090 · 非 root 运行)"]
        SEC["安全过滤链: HttpOnly JWT + Redis 会话校验 + Cookie CSRF + RBAC"]
        RL["RateLimitService: Redis Lua 原子滑动窗口限流"]
        API["REST API 控制器层: 认证 / 任务 / 作品 / 模板 / 积分 / Suno 网关"]
        SCH["MusicTaskScheduler: 2 秒定时扫描 + Redis 分布式锁 + 僵死自愈"]
    end

    subgraph DATA["持久化与外部依赖"]
        MYSQL[("MySQL 8.4 · Flyway V1-V12 · 8 张核心表")]
        REDIS[("Redis 7.4 · 会话 / 分布式锁 / 限流计数")]
        VOL["uploads 持久化卷 · 头像与上传资源"]
        SUNO["上游服务 · suno-api.io (服务端托管 API Key)"]
    end

    CLIENT -->|"HTTP / Cookie + CSRF Header"| EDGE
    EDGE -->|"/api · /uploads · /actuator/health"| SEC
    SEC --> RL --> API
    API --> MYSQL
    API --> REDIS
    API --> VOL
    SCH --> MYSQL
    SCH --> REDIS
    SCH -->|"携带服务端 API Key"| SUNO
    API -->|"85 条白名单网关 / SSRF 校验下载"| SUNO
```

### 3. 一次音乐生成的完整时序图（异步解耦 + 防重扣）

```mermaid
sequenceDiagram
    autonumber
    participant U as 浏览器前端
    participant C as MusicTaskController
    participant S as MusicTaskService
    participant DB as MySQL (事务)
    participant R as Redis
    participant J as MusicTaskScheduler
    participant UP as suno-api.io 上游

    U->>C: POST /api/v1/music-tasks (携带 Idempotency-Key)
    C->>R: Lua 脚本检查限流 (20次/分钟)
    C->>S: create(userId, idempotencyKey, params)
    S->>DB: 查重幂等键 -> 乐观锁扣减积分 -> 插入 WAITING 任务 & 积分流水
    DB-->>S: 事务提交成功
    S-->>U: 202 Accepted (立即返回任务 ID，不阻塞请求)

    loop 每 2 秒后台调度一次
        J->>R: SET NX PX 抢占分布式锁 (UUID 令牌)
        J->>DB: 恢复超时僵死的 SUBMITTING 任务
        J->>DB: 原子抢占 CREATED 阶段任务 (claimSubmit)
        J->>UP: 提交音乐生成请求
        alt 成功返回歌曲 ID
            UP-->>J: 返回 providerSongIds
            J->>DB: 标记 PROCESSING + 预写入作品占位记录
        else 网络超时或无有效标识
            J->>DB: 标记 UNCERTAIN (保留现场，绝不自动重发)
        end

        J->>UP: 轮询 PROCESSING 任务进度
        alt 至少一首出音频且全部就绪
            UP-->>J: 返回音频 URL / 封面 / 时长
            J->>DB: 更新任务 SUCCESS + 作品入库可播放
        else 全部明确失败或轮询超时 (30次/30分钟)
            J->>DB: 标记 FAILED + 自动退还积分 + 写 REFUND 流水
        end
        J->>R: Lua 原子比对令牌并释放锁
    end
```

### 4. 任务状态机与容错兜底设计

```mermaid
stateDiagram-v2
    [*] --> WAITING : 幂等校验通过 & 事务扣分
    WAITING --> SUBMITTING : 调度器原子抢占 (claimSubmit)
    SUBMITTING --> WAITING : 实例异常僵死自动恢复
    SUBMITTING --> PROCESSING : 上游返回有效歌曲标识
    SUBMITTING --> UNCERTAIN : 提交异常/超时/缺少有效标识

    PROCESSING --> PROCESSING : 延迟退避继续轮询 (最多 30 次 / 30 分钟)
    PROCESSING --> SUCCESS : 至少一首成功且结果齐备 (作品入库)
    PROCESSING --> FAILED : 全部明确失败 或 轮询超时
    PROCESSING --> UNCERTAIN : 仅返回占位标识需人工核实

    FAILED --> REFUNDED : 事务自动退还积分 & 记 REFUND 流水
    UNCERTAIN --> [*] : 冻结记录 · 绝不自动重发或误退款
    SUCCESS --> [*]
    REFUNDED --> [*]
```

### 5. 核心数据库 ER 关系图（Flyway V1 ~ V12）

```mermaid
erDiagram
    user ||--|| user_credit : "拥有积分账户"
    user ||--o{ credit_record : "记录积分流水"
    user ||--o{ music_task : "发起生成任务"
    user ||--o{ music_library : "拥有音乐作品"
    user ||--o{ inspiration_template : "管理私有模板"
    user ||--o{ music_comment : "发表评论"
    user ||--o{ music_share : "创建分享链接"
    music_task ||--o{ music_library : "产出多版本作品"
    music_task ||--o{ credit_record : "关联扣费与退款"
    music_library ||--o{ music_comment : "包含评论"
    music_library ||--o{ music_share : "生成分享令牌"

    user {
        bigint id PK
        varchar username UK
        varchar email UK
        varchar role "USER / ADMIN"
    }
    user_credit {
        bigint id PK
        bigint user_id FK
        int balance
        int version "乐观锁版本"
    }
    credit_record {
        bigint id PK
        bigint user_id FK
        bigint task_id FK
        varchar record_type "GRANT / CONSUME / REFUND"
        int amount
    }
    music_task {
        bigint id PK
        bigint user_id FK
        varchar idempotency_key "幂等键"
        varchar submit_stage "CREATED / SUBMITTING / SUBMITTED / UNCERTAIN"
        varchar status "WAITING / PROCESSING / SUCCESS / FAILED / UNCERTAIN"
    }
    music_library {
        bigint id PK
        bigint user_id FK
        bigint task_id FK
        varchar source_type "GENERATED / CUSTOM / UPLOAD / REMIX / SOUND"
        tinyint favorite
        tinyint deleted
    }
    inspiration_template {
        bigint id PK
        bigint user_id FK
        varchar title
        varchar model
    }
    music_comment {
        bigint id PK
        bigint music_library_id FK
        bigint user_id FK
    }
    music_share {
        bigint id PK
        bigint music_library_id FK
        varchar token UK
        datetime expires_at "7天有效期"
    }
```

### 6. 安全防线与性能实测一览

#### 纵深安全防护矩阵

| 安全维度 | 具体实现机制 |
| :--- | :--- |
| **会话与鉴权** | `SHENGXU_TOKEN` 采用 `HttpOnly` + `SameSite=Lax` Cookie 承载 JWT，并在 Redis 维护活跃会话键（`session:{jti}`），注销后立即失效；支持 `COOKIE_SECURE=true` 适配 HTTPS |
| **CSRF 防护** | Spring Security `CookieCsrfTokenRepository` 双重校验，拦截跨站伪造写请求 |
| **原子限流防刷** | Redis + Lua 原子脚本（`INCR` + `PEXPIRE`），对 5 类敏感入口独立配额：注册 `5次/10分钟`、登录 `20次/5分钟`、生成任务 `20次/分钟`、AI 灵感 `15次/分钟`、音频下载 `30次/分钟` |
| **防 SSRF 音频下载** | 代理下载禁用自动重定向，手工逐跳校验（最多有限跳数），强制 `https` + 允许域名白名单（`suno-api.io` / `suno.com` / `suno.ai`）+ DNS 解析拦截环回/内网/链路本地/组播地址 |
| **防路径穿越与 RBAC** | 85 条上游网关路径全部正则白名单匹配，拦截 `..`、`\`、`%2e`、`%2f`；高级网关与 Swagger UI 默认仅 `ADMIN` 可访问；后端容器以非 `root` 用户 `app` 运行 |
| **网关与传输加固** | Nginx 全站注入 `X-Content-Type-Options: nosniff`、`X-Frame-Options: SAMEORIGIN`、`Referrer-Policy: strict-origin-when-cross-origin` |

#### 前端与系统性能优化实测

| 优化项 | 关键实现 | 实测结果 |
| :--- | :--- | :--- |
| **按需加载与静态传输** | Element Plus 显式按需注册、Vite 自动分包、普通话拼音/粤语粤拼字典懒加载、Nginx Gzip (Level 5) + 哈希资源 `immutable` 1 年缓存 | 入口 JS/CSS 实际传输体积由 `1,928,105 B` 降至 `283,732 B`（**减少 85.28%**） |
| **液态玻璃调度重构** | 变更子树发现 + dirty 集合单帧合并 + `IntersectionObserver` 视口附近光学表面预热 + 读写分阶段避免布局抖动 | 十次模式切换的全局场景扫描从 `19` 次降至 `0` 次 |
| **交互防竞态与响应** | 导航悬停/聚焦智能预加载路由（尊重 `saveData` 省流模式）；作品库/工作台搜索采用请求序号丢弃过期慢响应；表单防抖落盘 | 杜绝快输慢回覆盖结果，大表单输入与切换丝滑流畅 |
| **数据库与连接池** | Flyway V12 补充调度复合索引 `idx_task_submit_stage` 与作品筛选索引 `idx_library_user_source`；HikariCP 连接池调优 | 高频 2 秒调度扫描与分页查询走覆盖/复合索引 |

---

## 六、3 分钟在自己的机器上运行

### 方式一：Docker Compose 一键部署（推荐）

前置要求：**Docker Engine** + **Docker Compose v2**。

```powershell
# 1. 克隆仓库并进入目录
git clone https://github.com/linchamiento/-.git shengxu
cd shengxu

# 2. 生成环境配置文件
Copy-Item .env.example .env
```

编辑 `.env`（已被 `.gitignore` 忽略，切勿提交到公开仓库）：

| 配置项 | 必填 | 说明 |
| :--- | :---: | :--- |
| `MYSQL_PASSWORD` / `MYSQL_ROOT_PASSWORD` | ✅ | 自定义数据库密码（两项均需填写） |
| `JWT_SECRET` | ✅ | 至少 32 字符的随机签名密钥 |
| `SUNO_API_KEY` | 选填 | 上游生成服务 Key；留空也可完整启动站点浏览与管理，但无法发起真实音乐生成 |
| `SUNO_BASE_URL` | 选填 | 上游网关地址，默认 `https://www.suno-api.io` |
| `COOKIE_SECURE` | 选填 | 本机 HTTP 设为 `false`；线上 HTTPS 部署务必设为 `true` |

启动全部 4 个容器（MySQL 8.4 + Redis 7.4 + Spring Boot 后端 + Nginx 前端）：

```powershell
docker compose up --build -d
docker compose ps
```

| 服务入口 | 访问地址 | 说明 |
| :--- | :--- | :--- |
| **声序工作台** | <http://localhost:8098> | 浏览器直接访问，注册即赠 100 积分 |
| **健康检查** | <http://localhost:8098/actuator/health> | 经 Nginx 代理返回后端健康状态 |
| **Swagger API 文档** | <http://localhost:8090/swagger-ui/index.html> | 默认仅 `ADMIN` 角色访问；本机开发调试可在后端设置 `DOCS_ENABLED=true` 开放 |

日常运维命令：

```powershell
# 停止服务并保留所有数据库、Redis 与上传文件卷
docker compose down

# 查看实时日志
docker compose logs -f --tail=100 backend frontend
```

> ⚠️ 如需保留数据，**切勿**在 `docker compose down` 后附加 `-v`。

---

### 方式二：本地源码开发与自动化校验

环境准备：**JDK 21**、**Maven 3.9+**、**Node.js 22.18+（或 24）**、**MySQL 8**、**Redis 7**。

创建 `shengxu` 数据库，为后端配置环境变量：`SPRING_DATASOURCE_URL`、`SPRING_DATASOURCE_USERNAME`、`SPRING_DATASOURCE_PASSWORD`、`SPRING_DATA_REDIS_HOST`、`JWT_SECRET`（如需真实生成，再配置 `SUNO_API_KEY` 与 `SUNO_BASE_URL`；本地启动不会自动读取 Compose 的 `.env`）。

在两个终端分别启动后端与前端：

```powershell
# 终端 1：启动 Spring Boot 后端（端口 8090）
cd backend
mvn spring-boot:run
```

```powershell
# 终端 2：启动 Vite 前端开发服务（端口 5180，自动代理 /api 与 /uploads）
cd frontend
npm ci
npm run dev
```

#### 运行全量自动化验证

```powershell
# 前端：液态玻璃与调度测试 + 模板/预设状态测试 + 草稿自动保存测试 + 生产构建
cd frontend
npm run test:all
npm run build

# 后端：单元测试与集成校验（含鉴权、任务、作品库、模板、白名单网关测试）
cd backend
mvn verify
```

---

## 七、代码导航与延伸文档

### 10 秒定位核心源码

| 目录 | 职责说明 |
| :--- | :--- |
| `frontend/src/views/` | 创作工作台（`CreateView`）、作品库（`LibraryView`）、模型广场（`ModelsView`）、灵感模板库（`InspirationView`）、分享页（`ShareView`）、账户页（`ProfileView`）、管理页（`AdminTestView`） |
| `frontend/src/components/` | 全局播放器（`PlayerBar`）、播放队列、评论面板、分享弹窗、模板编辑器及自定义液态玻璃组件（`glass/`） |
| `frontend/src/data/` | 633 个双语风格标签库（`advanced-style-tags.ts`）、模型与模板预设规则（`creation-presets.ts`）、URL 筛选状态管理 |
| `frontend/src/glass/` | WebGPU 液态玻璃运行时调度器（`runtime.ts`）、策略（`policy.ts`）与帧节拍控制 |
| `backend/src/main/java/com/shengxu/config/` | 安全过滤链（`SecurityConfig`）、JWT + Redis 会话过滤器、全局异常处理与框架配置 |
| `backend/src/main/java/com/shengxu/service/` | 幂等任务下单、分布式锁调度器（`MusicTaskScheduler`）、状态机处理器（`TaskProcessor`）、Lua 限流器（`RateLimitService`）、85 条白名单目录（`SunoOperationCatalog`）与 SSRF 防护下载 |
| `backend/src/main/resources/db/migration/` | Flyway `V1` ~ `V12` 版本化数据库演进脚本 |
| `docker-compose.yml` & `frontend/nginx.conf` | 四容器编排、非 root 镜像构建、Gzip 与安全响应头配置 |

### 延伸文档

- 📘 [项目开发文档](doc/项目开发文档.md)：系统架构、数据库设计与业务流程（早期 V1 范围可结合后续记录对照阅读）
- 🔌 [API 功能文档](doc/API功能文档.md)：接口清单、认证方式、请求响应规范与错误码约束
- 🎼 [Suno API 实现对照](doc/Suno-API-实现对照.md)：上游接口能力与本站落地的映射说明
- 🫧 [UI 液态玻璃优化方案](doc/UI液态玻璃优化方案.md)：玻璃材质层次、动效边界与组件视觉规范
- 📝 [维护与更新记录](AGENTS.md)：完整演进历史、实测数据、验收记录与已知边界

---

<p align="center">
  如果你喜欢声序的设计与工程实践，欢迎给项目点一个 Star，或在 Issue 中告诉我们你期待的下一个创作功能！
</p>
