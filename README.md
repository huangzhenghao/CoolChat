# CoolChat

<p align="center">
  <img src="web/public/logo.svg" width="104" alt="CoolChat logo" />
</p>

<p align="center">
  <b>开箱即用的实时在线聊天系统</b><br/>
  Spring Boot 2.7 + Vue 3 + 原生 WebSocket 全栈实践，前后端代码完整、零 UI 框架依赖
</p>

<p align="center">
  <img alt="Java" src="https://img.shields.io/badge/Java-8-orange?logo=openjdk&logoColor=white" />
  <img alt="Spring Boot" src="https://img.shields.io/badge/Spring%20Boot-2.7.18-6DB33F?logo=springboot&logoColor=white" />
  <img alt="Vue" src="https://img.shields.io/badge/Vue-3.5-42B883?logo=vuedotjs&logoColor=white" />
  <img alt="Vite" src="https://img.shields.io/badge/Vite-8-646CFF?logo=vite&logoColor=white" />
  <img alt="MySQL" src="https://img.shields.io/badge/MySQL-8-4479A1?logo=mysql&logoColor=white" />
  <img alt="PRs Welcome" src="https://img.shields.io/badge/PRs-welcome-brightgreen" />
</p>

---

## 这是什么

CoolChat 是一个**可以直接跑起来**的即时通讯系统，包含完整的注册登录、好友关系、单聊会话、实时消息推送与富类型消息能力。它不依赖任何第三方 IM 云服务，也不引入重量级 UI 组件库，前后端全部逻辑都写在仓库里——既可以当作日常沟通工具自部署，也适合作为**学习 IM 完整链路**的参考工程。

如果你正在找一个能看清「一条消息从输入框走到对方屏幕」全过程的项目，这个仓库就是为这个目的写的。

## 功能特性

### 消息能力
- **文本 / 图片 / 语音**三种消息类型，图片支持选择、粘贴、拖拽上传
- **引用回复**：引用内容以快照形式落库，原消息被撤回后引用依然可读
- **消息撤回**：2 分钟内可撤回自己发送的消息，撤回后支持**一键重新编辑**
- **消息转发**：右键或长按消息，选择任意会话转发文本与图片
- **已读 / 未读回执**：会话级已读游标，实时同步给对方
- **历史消息分页**：上拉加载更早消息并保持阅读位置不跳动
- **会话内搜索**：关键词高亮、结果定位、点击跳转到原消息位置

### 会话体验
- 会话置顶、消息免打扰、按用户**软清空**聊天记录（只影响自己）
- 未读数实时汇总，标签页标题同步显示未读总数
- 桌面通知 + 提示音，一键开关并本地持久化
- 「正在输入…」状态提示、对方在线状态与最后在线时间

### 好友关系
- 用户名 / 昵称搜索、好友申请附言、待确认列表
- 好友备注、删除好友、拉黑与解除拉黑（双向过滤）
- 互为申请自动成为好友，避免双向 pending 死锁

### 外观与适配
- **4 套主题配色**（极光蓝 / 薄荷绿 / 樱花粉 / 赛博紫）
- **浅色 / 深色 / 跟随系统**三种显示模式，纯 CSS 变量实现
- 首屏内联脚本注入主题，刷新无闪白
- 移动端单栏布局：会话列表与聊天区切换、长按菜单、安全区适配

### 工程与安全
- JWT 鉴权 + 拦截器统一注入 `userId`，BCrypt 存储密码
- 上传文件做**扩展名白名单 + 文件头魔数校验 + 大小限制**
- 消息发送按 `clientMsgId` 幂等，断线重试不会产生重复消息
- 统一响应体与全局异常处理，前端集中处理 401 掉线与错误提示

## 技术栈

| 层次 | 选型 |
| --- | --- |
| 后端框架 | Spring Boot 2.7.18、Spring Web、Spring WebSocket |
| 持久层 | MyBatis-Plus 3.5.5、MySQL 8 |
| 安全 | JJWT 0.9.1、BCrypt |
| 工具 | Hutool 5.8、Lombok、springdoc-openapi |
| 前端框架 | Vue 3.5（`<script setup>`）、Vue Router 4、Pinia |
| 构建 | Vite 8、TypeScript、vue-tsc |
| 网络 | 原生 WebSocket、Axios |
| 样式 | 手写 CSS + CSS 变量主题体系（无 UI 组件库） |

## 系统架构

```mermaid
graph LR
  subgraph Client["浏览器 / 移动端 Web"]
    A["Vue 3 单页应用<br/>登录 · 会话 · 好友 · 主题"]
  end

  subgraph Server["Spring Boot 服务 :8080"]
    B["REST 接口 /api/**<br/>AuthInterceptor + JWT"]
    C["WebSocket /ws/chat<br/>在线状态 · 消息广播"]
    D["业务层<br/>User / Friend / Conversation / Message"]
    E["文件服务<br/>头像 · 图片 · 语音"]
  end

  DB[("MySQL 8<br/>user / conversation / message<br/>friend_relation / conversation_setting / user_block")]
  FS[["本地磁盘 uploads/"]]

  A -- "HTTP" --> B
  A <-- "WS 帧" --> C
  B --> D
  C --> D
  D --> DB
  E --> FS
  E --> DB
```

## 一条消息的完整链路

```mermaid
sequenceDiagram
  participant U as 发送方
  participant S as 服务端
  participant P as 接收方

  U->>U: 插入临时消息（负 id，状态"发送中"）
  U->>S: WS {type:"msg", clientMsgId, content}
  S->>S: clientMsgId 幂等校验 → 落库 → 更新会话摘要
  S-->>U: WS {type:"msg"} + {type:"ack", msgId}
  S-->>P: WS {type:"msg"}
  U->>U: 用真实 id 替换临时消息
  P->>S: POST /api/conversations/{id}/read
  S-->>U: WS {type:"read", lastReadMsgId}
  Note over U,P: 断线重连后按 afterId 增量补齐缺失消息
```

## 快速开始

### 环境要求

| 依赖 | 版本 |
| --- | --- |
| JDK | 1.8+ |
| Maven | 3.6+ |
| Node.js | 20+（推荐 22 LTS） |
| MySQL | 8.0+ |

### 1. 初始化数据库

```bash
mysql -u root -p < sql/init.sql
```

`sql/init.sql` 会创建 `coolchat` 库与全部表结构。已有旧库时，按需执行 `sql/` 目录下的增量脚本：

| 脚本 | 作用 |
| --- | --- |
| `upgrade_friend_apply_message.sql` | 好友申请附言字段 |
| `upgrade_message_reply.sql` | 消息引用回复字段 |
| `upgrade_voice_message.sql` | 语音消息时长字段 |

### 2. 启动后端

```bash
cd server
mvn spring-boot:run
```

默认连接 `localhost:3306/coolchat`（账号 `root` / 密码 `123456`），服务端口 `8080`。
数据库信息不一致时通过环境变量覆盖：

```bash
# Windows PowerShell
$env:DB_USERNAME="root"; $env:DB_PASSWORD="your-password"; mvn spring-boot:run

# macOS / Linux
DB_USERNAME=root DB_PASSWORD=your-password mvn spring-boot:run
```

### 3. 启动前端

```bash
cd web
npm install
npm run dev
```

打开终端输出的地址（默认 `http://localhost:5173`），注册两个账号即可在两个浏览器窗口中互聊。
开发环境下 Vite 已把 `/api`、`/uploads`、`/ws` 代理到 `http://localhost:8080`，无需额外处理跨域。

生产构建：

```bash
cd web && npm run build   # 产物在 web/dist
```

## 配置项

| 配置 | 默认值 | 说明 |
| --- | --- | --- |
| `DB_URL` | `jdbc:mysql://localhost:3306/coolchat?...` | 数据库连接串 |
| `DB_USERNAME` | `root` | 数据库账号 |
| `DB_PASSWORD` | `123456` | 数据库密码 |
| `COOLCHAT_JWT_SECRET` | 内置默认值 | JWT 签名密钥，**生产环境务必覆盖** |
| `coolchat.websocket.path` | `/ws/chat` | WebSocket 路径 |
| `coolchat.upload-dir` | `uploads` | 上传文件根目录（相对服务启动目录） |
| `server.port` | `8080` | 服务端口 |

## 接口速览

所有接口以 `/api` 为前缀，除注册、登录外均需请求头 `Authorization: Bearer <token>`。

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/auth/register` `/auth/login` | 注册 / 登录，返回 token 与用户信息 |
| GET | `/auth/me` | 获取当前登录用户 |
| PUT | `/users/profile` | 修改昵称 |
| GET | `/friends` | 好友列表（含在线状态） |
| POST | `/friends/apply` `/confirm` `/reject` `/delete` `/block` `/unblock` | 好友申请与关系管理 |
| GET | `/friends/pending` `/blocked` `/search` | 待确认 / 黑名单 / 搜索用户 |
| PUT | `/friends/remark` | 设置好友备注 |
| GET | `/conversations` | 会话列表（含未读数、置顶、免打扰） |
| POST | `/conversations/single?friendId=` | 获取或创建单聊会话 |
| POST | `/conversations/{id}/read` | 标记会话已读 |
| PUT | `/conversations/{id}/setting` | 置顶 / 免打扰 |
| POST | `/conversations/{id}/clear` | 清空聊天记录（仅对当前用户） |
| GET | `/messages?convId=&before=` | 历史消息分页 |
| GET | `/messages/sync?convId=&afterId=` | 断线后的增量消息 |
| GET | `/messages/search` | 会话内关键词搜索 |
| GET | `/messages/anchor?msgId=` | 以某条消息为锚点定位 |
| POST | `/messages` | 发送消息（HTTP 兜底通道） |
| POST | `/messages/recall` | 撤回消息（2 分钟内） |
| POST | `/files/avatar` `/files/image` `/files/voice` | 上传头像 / 图片 / 语音 |

启动后访问 `http://localhost:8080/swagger-ui/index.html` 可查看自动生成的接口文档。

## WebSocket 协议

连接地址：`ws://localhost:8080/ws/chat?token=<JWT>`

**客户端上行帧**

| type | 字段 | 说明 |
| --- | --- | --- |
| `ping` | - | 心跳，服务端回 `pong` |
| `msg` | `conversationId` `content` `contentType` `duration?` `replyToId?` `clientMsgId?` | 发送消息 |
| `recall` | `msgId` | 撤回消息 |
| `typing` | `conversationId` | 正在输入 |

**服务端下行帧**

| type | 字段 | 说明 |
| --- | --- | --- |
| `pong` | - | 心跳响应 |
| `msg` | 完整消息体 | 新消息，推送给会话双方 |
| `ack` | `clientMsgId` `msgId` `conversationId` `status` | 发送确认，用于把临时消息转正 |
| `read` | `conversationId` `userId` `lastReadMsgId` | 已读回执 |
| `recall` | `msgId` `conversationId` | 消息被撤回 |
| `typing` | `conversationId` `userId` | 对方正在输入 |
| `presence` | `userId` `online` `lastSeenAt` | 在线状态变化 |
| `friendApply` `friendAccept` `friendDelete` | `userId` | 好友关系变化 |
| `error` | `message` `clientMsgId?` | 业务异常，前端将对应消息标记为发送失败 |

## 项目结构

```text
CoolChat
├── server/                                   # Spring Boot 后端
│   └── src/main/java/com/coolchat
│       ├── config/                           # 鉴权拦截器、WebSocket 握手、BIGINT 类型处理
│       ├── controller/                       # REST 接口层
│       ├── service/ + service/impl/          # 业务逻辑
│       ├── mapper/                           # MyBatis-Plus Mapper
│       ├── entity/ dto/ vo/                  # 数据模型与出入参
│       ├── ws/                               # WebSocket 处理器（在线状态 / 消息推送）
│       └── util/                             # JWT、统一响应体
├── web/                                      # Vue 3 前端
│   └── src
│       ├── views/                            # Login / ChatList / FriendList
│       ├── components/                       # MessageList / MessageInput / UserAvatar
│       ├── stores/                           # Pinia：user / message / ws / theme
│       ├── utils/                            # axios 封装、API、WebSocket、主题、通知
│       └── types/                            # TypeScript 类型定义
├── sql/                                      # 初始化与增量升级脚本
└── README.md
```

## 设计要点

这些细节是这个项目区别于「能跑就行」的教学 Demo 的地方：

1. **未读数不落冗余字段**。查询会话列表时，用「我的已读游标」和「我的清空游标」取最大值作为水位线聚合统计未读，避免计数型字段在并发下发散。
2. **清空聊天记录是软清空**。只写当前用户自己的 `cleared_before_msg_id`，不删除任何消息，也不影响对方视角。
3. **消息幂等**。前端为每条消息生成 `clientMsgId`，服务端先查后插并依赖唯一索引兜底，网络抖动重试不会产生重复消息。
4. **引用是快照**。引用关系落库时固化被引消息的发送人和预览文本，即使原消息被撤回，引用内容依然完整可读。
5. **已读用游标**。会话表的两个已读游标替代逐条消息标记，读扩散成本恒定。
6. **上传三重校验**。扩展名白名单 + 文件头魔数识别 + 大小上限，防止伪装后缀上传。
7. **主题零依赖**。全部颜色收敛到 CSS 变量，`data-theme` / `data-mode` 两个属性切换配色与明暗，首屏内联脚本避免闪烁。
8. **长连接自愈**。30 秒心跳、60 秒判死、指数退避重连，并在网络恢复与页面重新可见时主动重连，重连后按 `afterId` 补齐缺失消息。
9. **BIGINT 精度**。数据源开启 `useBigNumbers`，配合自定义 `TypeHandler` 与实体 setter 兜底，避免大整数在映射环节丢精度。

## 已知限制

- **仅支持单聊**：`group_info` / `group_member` 表已预留，但后端尚未提供群聊接口。
- **单机部署**：在线状态与消息推送维护在进程内存中，多实例部署需替换为 Redis Pub/Sub 或消息队列。
- **无离线队列**：WebSocket 断开时发送会直接标记为失败，需要用户手动重试。
- **无自动化测试**：目前依赖手工验证，欢迎补充。
- **消息 ID 精度**：前端类型定义为 `number`，若自增 ID 超过 `2^53` 需改为字符串。

## Roadmap

- [x] 注册登录与 JWT 鉴权
- [x] 好友申请 / 备注 / 拉黑
- [x] 单聊会话、实时消息、已读回执、在线状态
- [x] 图片与语音消息、引用回复、撤回与重新编辑、消息转发
- [x] 会话置顶 / 免打扰 / 按用户清空、会话内搜索
- [x] 多主题与深色模式、移动端适配
- [ ] 群聊（建群、成员管理、群消息广播）
- [ ] 基于 Redis 的在线状态与多实例消息路由
- [ ] 离线消息队列与发送失败自动重发
- [ ] 消息全局检索
- [ ] Docker Compose 一键部署
- [ ] 单元测试与端到端测试

## 参与贡献

1. Fork 本仓库并创建分支：`git checkout -b feature/your-feature`
2. 提交改动：`git commit -m "feat: 你的功能描述"`
3. 推送分支并提交 Pull Request

提 PR 前请确保后端 `mvn -q compile` 通过、前端 `npm run build` 通过；提交信息尽量遵循 Conventional Commits 规范。

发现 Bug 或有新想法，欢迎直接提 Issue，附上复现步骤会更快被处理。

## Star 一下

如果这个项目帮你省下了搭脚手架的时间，或者让你看懂了一条消息的完整流转过程，欢迎点一个 **Star** —— 这是对开源作者最直接的鼓励，也能让更多人看到它。

---

## English

CoolChat is a self-hosted real-time chat system built with **Spring Boot 2.7 + Vue 3 + native WebSocket**. It ships with authentication, friend relations, single-chat conversations, rich message types (text / image / voice), quoting, recall with re-edit, forwarding, read receipts, presence, in-conversation search, dark mode and multiple color themes — with no IM cloud service and no UI component library involved.

```bash
mysql -u root -p < sql/init.sql        # init schema
cd server && mvn spring-boot:run       # backend on :8080
cd web && npm install && npm run dev   # frontend on :5173
```

If this project helps you, a star would be greatly appreciated.
