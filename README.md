<p align="center">
  <img src="doc/readme/app-icon.png" width="88" height="88" alt="声序应用图标：圆形底上的三道声波">
</p>

<h1 align="center">声序 · AI 音乐工作台</h1>

<p align="center"><strong>让灵感，有自己的声音。</strong></p>
<p align="center">把歌曲描述、歌词、模型选择和作品试听，放进一个可以自己部署的工作台。</p>
<p align="center">
  <a href="#为什么做声序">我们的想法</a> ·
  <a href="#看看声序">界面预览</a> ·
  <a href="#在自己的机器上运行">开始部署</a> ·
  <a href="doc/API功能文档.md">API 文档</a>
</p>

![声序创作工作台：左侧编辑歌曲描述，右侧管理多个作品版本，底部保留播放器](doc/readme/workbench.jpg)

## 为什么做声序

有时候，想写的只是一首很具体的歌：给一段旅行视频配乐，把几句没说出口的话唱出来，或是试试自己写的副歌听起来怎么样。

可写完描述、按下生成，只是开始。你还得记住用了哪些风格词，比较几个版本，找回上次没写完的歌词。下一次想接着做，往往又从一张空白表单开始。

声序想把这些事情接起来：一个地方写下想法，一个地方试听和整理作品；好用的描述留下来，下一首歌可以接着用。我们也希望，愿意动手的人能把它运行在自己的机器上，看懂每一步，再改成适合自己的创作工具。

## 谁会用到它

| 如果你是… | 可以从这里开始 |
|---|---|
| 想自己部署音乐工具的人 | 用 Docker Compose 启动工作台，配置自己的生成服务，管理个人作品与模板 |
| 在做 AI 应用的开发者 | 从实际页面读到任务提交、结果轮询、积分处理和作品入库，理解一次生成如何走完整个流程 |
| 有歌词、有想法的音乐爱好者或内容创作者 | 从歌曲描述或自填歌词开始，试听不同版本，把常用的创作方向存成模板 |

## 为什么选择声序

| 你在意的事 | 声序现在怎么做 |
|---|---|
| 想法写到一半，想换个模型试试 | 草稿保存在当前浏览器；模型广场支持 V6、V6 Wild、V6 Mini，切换模型保留创作内容 |
| 每次都要重新写一遍风格描述 | 内置精选模板可以套用；个人模板支持保存、编辑、搜索和删除，只有本人可见 |
| 生成之后，还要反复听、反复挑 | 工作台同时放下创作区和作品列表；全局播放器在站内切页时继续保留播放状态 |
| 怕误点、怕覆盖、怕重复提交 | 套用模板前保护现有草稿，编辑时提醒未保存内容；生成任务使用幂等键，提交结果不确定时不自动重发 |
| 想自己掌握部署和后续修改 | Vue 3 + TypeScript 前端，Spring Boot 后端，MySQL / Redis 持久化与调度，Compose 启动四个服务 |

声序通过 `suno-api.io` 接入音乐生成，模型与生成能力来自上游服务。自部署后仍需配置可用的 API Key，并承担上游调用费用。

## 看看声序

### 写歌和听歌，放在一起

上方是桌面工作台：左边保留描述、歌词和创作参数，右边查看作品，底部随时试听。湖景与深色玻璃是这个工作台的日常背景。

### 先选一个模型，或借一个灵感

| 模型广场 | 灵感模板库 |
|---|---|
| ![模型广场：V6、V6 Wild、V6 Mini 三个模型入口](doc/readme/models.jpg) | ![灵感模板库：按关键词、风格与情绪筛选，支持个人私有模板](doc/readme/inspiration.jpg) |
| 换模型时继续用同一份描述和歌词，不用重新开一份草稿。 | 找到一个方向，套用后再改；自己的模板留给下一次创作。 |

导航中的「灵感社区」目前提供精选模板与个人模板库。个人模板不会公开发布。

### 离开电脑，也能接着写

<p align="center">
  <img src="doc/readme/mobile.jpg" width="300" alt="声序手机创作界面：切换创作面板和作品列表，填写歌曲描述并控制播放器">
</p>

手机上通过「创作面板 / 作品列表」切换内容，保留歌曲描述、歌词入口和播放器。

<sub>截图取自项目已有的本机运行记录，使用原有三道声波图标；不同记录中的界面细节可能略有差异。</sub>

## 从一个念头到一首歌

```mermaid
flowchart LR
    A[写下描述或歌词] --> C[调整风格与模型]
    B[选择一个灵感模板] --> C
    C --> D[确认参数与积分]
    D --> E[提交生成任务]
    E --> F[查看任务结果]
    F --> G[试听和整理作品]
    C --> H[保存为个人模板]
    H --> B
```

选模型、套模板和保存模板都不会自动生成音乐。确认生成后，才创建任务并处理积分。

## 给想继续开发的人

### 系统怎么连接

```mermaid
flowchart TB
    U[浏览器 · Vue 3 / TypeScript] --> N[Nginx · 8098]
    N -->|API 代理| B[Spring Boot · 8090]
    B --> M[(MySQL · 账户 / 任务 / 作品 / 模板)]
    B --> R[(Redis · 会话 / 调度锁)]
    B --> V[上传文件持久卷]
    B -->|服务端携带 API Key| S[suno-api.io]
```

前端用 Vue Router、Pinia 和 Element Plus 组织页面与状态；后端使用 Java 21、Spring Boot 3.4、MyBatis Plus 和 Flyway。生成服务密钥由后端读取，浏览器请求本站 API。

### 一次生成会经历什么

```mermaid
flowchart TD
    A[创建任务 · WAITING] --> B[后台提交上游]
    B -->|取得歌曲标识| C[轮询结果 · PROCESSING]
    B -->|超时或缺少有效结果| U[待核实 · UNCERTAIN]
    C -->|至少一首成功且结果已齐| D[完成 · SUCCESS]
    C -->|全部明确失败| E[失败 · FAILED]
    C -->|仅返回占位标识| U
    E --> F[退回本次任务积分]
    U --> G[保留记录，不自动重发]
```

后台每两秒扫描待提交和待查询任务，用 Redis 锁协调调度；查询失败会延后重试。`UNCERTAIN` 表示提交结果需要核实，不等同于已确认失败，因此不会在这个阶段自动退款或重复提交。

### 从哪里读代码

| 目录 | 内容 |
|---|---|
| `frontend/src/views/` | 创作工作台、作品库、模型广场、灵感模板库及账户页面 |
| `frontend/src/data/` | 模型与模板定义、创作草稿和筛选条件处理 |
| `backend/src/main/java/com/shengxu/` | API、认证、积分、任务处理、模板和上游服务适配 |
| `backend/src/main/resources/db/migration/` | Flyway 数据库迁移，按版本演进表结构 |
| `docker-compose.yml` | Nginx、后端、MySQL、Redis 的本机部署 |

## 在自己的机器上运行

需要 Docker Engine 和 Docker Compose v2。先克隆仓库并进入目录：

```powershell
git clone https://github.com/linchamiento/-.git shengxu
cd shengxu
Copy-Item .env.example .env
```

编辑 `.env`：

| 配置项 | 填写内容 |
|---|---|
| `MYSQL_PASSWORD` / `MYSQL_ROOT_PASSWORD` | 自己设置的数据库密码，两项均需填写 |
| `JWT_SECRET` | 至少 32 字符的随机密钥 |
| `SUNO_API_KEY` | 上游生成服务的有效 Key；留空可启动站点，但无法生成音乐 |
| `SUNO_BASE_URL` | 默认 `https://www.suno-api.io` |
| `COOKIE_SECURE` | 本机 HTTP 使用 `false`；通过 HTTPS 部署时设为 `true` |

`.env` 已被 Git 忽略；不要把自己的密钥写进前端或公开提交。

```powershell
docker compose up --build -d
docker compose ps
```

| 入口 | 地址 |
|---|---|
| 工作台 | <http://localhost:8098> |
| 健康检查 | <http://localhost:8098/actuator/health> |
| Swagger UI | <http://localhost:8098/swagger-ui/index.html> |

停止并保留数据：`docker compose down`。数据库、Redis 和上传文件使用命名卷保存；不要在需要保留数据时加 `-v`。

### 本地开发与检查

准备 JDK 21、Maven、Node.js 22.18+（或 24）、MySQL 8 和 Redis 7。创建 `shengxu` 数据库，为后端设置 `SPRING_DATASOURCE_URL`、`SPRING_DATASOURCE_USERNAME`、`SPRING_DATASOURCE_PASSWORD`、`SPRING_DATA_REDIS_HOST`、`JWT_SECRET`；需要生成时再设置 `SUNO_API_KEY` 和 `SUNO_BASE_URL`。本地配置不自动读取 Compose 使用的 `.env`。

在两个终端分别运行：

```powershell
cd backend
mvn spring-boot:run
```

```powershell
cd frontend
npm ci
npm run dev
```

开发页面位于 <http://localhost:5180>，Vite 将 `/api` 和 `/uploads` 代理到后端 `8090`。

前端检查（在 `frontend` 目录）：

```powershell
npm run test:presets
npm run test:glass
npm run build
```

后端检查（在 `backend` 目录）：`mvn verify`。首次验收可以先检查未配置 Key 时的生成提示与积分，再单独提交一次真实任务，检查任务结果和作品下载；真实生成会调用上游服务并产生相应费用。

## 继续了解

- [项目开发文档](doc/项目开发文档.md)：架构、数据库和业务流程；早期 V1 的范围说明需结合后续更新记录阅读。
- [API 功能文档](doc/API功能文档.md)：认证、请求响应和接口约束。
- [Suno 接入对照](doc/Suno-API-实现对照.md)：上游接口与当前实现的对应关系。
- [维护与更新记录](AGENTS.md)：历次实现范围、验证结果和已知限制。

欢迎用 Issue 告诉我们你想怎样创作，或哪一步用得不顺手。涉及问题时，附上页面、操作步骤和截图，方便一起复现和改进。
