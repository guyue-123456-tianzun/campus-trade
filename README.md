# 校园二手交易管理系统（campus-trade）

> 校园内的「单件商品 + 担保交易 + 当面交付」平台：发布 → 找到 → 谈成 → 交付 → 结算，全链路状态可追溯。
>
> **实现规范**：[`../spec-campus-trade.md`](../spec-campus-trade.md)（21 节 + D1–D32 决策日志 + T0–T7 任务清单）
> **当前进度**：T0 环境与骨架 + T1 用户与认证 + T2 商品域 + T3 交易主链路 + T4 即时通讯 + T5 闭环与后台（双向评价、举报 + 3 个不同用户自动下架、管理后台看板/用户管理（封禁踢 WS + 下架在售商品 + 限制发布）/订单管理（含仲裁聊天取证只读接口）/举报处理；前端评价弹窗、商品举报入口、后台 4 个新页面）

## 目录结构

```
campus-trade/
├── backend/            Spring Boot 3.2 + JDK 17（单体按业务分包）
├── frontend/           Vue 3 + Vite 5 + Element Plus（学生端 + /admin/* 后台同工程）
├── db/
│   ├── init.sql        17 张表 + 演示数据 + 自检 SQL（按规范重写）
│   └── patch/          增量变更脚本
├── docker/             docker-compose.yml、nginx.conf
├── scripts/reset-demo  一键复位演示环境（D29）
├── .env.example        环境变量模板
└── docs/               导出 PDF / 截图（交付期）
```

## 技术栈（版本锁定）

JDK 17 · Spring Boot 3.2.5 · MyBatis-Plus 3.5.5 · MySQL 8 · Redis 7 · jjwt 0.12.3 · Knife4j 4.4.0（jakarta）· Vue 3.4 · Vite 5 · Element Plus 2.5+

## 快速启动

### 方式 A：单容器 all-in-one（最省事，一条 docker run 访问整站）

一个容器内含 **MySQL 8 + Redis + Spring Boot + Nginx + 前端 dist**，只暴露 80 端口（首次启动自动建库、导入 `db/init.sql`）。

```bash
# 1) 在仓库根目录准备产物（已有可跳过）
cd backend  && mvn -DskipTests package && cd ..
cd frontend && npm install && npm run build && cd ..

# 2) 构建镜像（基于本地 mysql:8.0 镜像；首次需 microdnf 安装 Java17/Nginx/Redis）
docker build -f docker/allinone/Dockerfile -t campus-trade-allinone:latest .

# 3) 启动（宿主机 80 端口；如被占用把 -p 80:80 改成 -p 8088:80 后访问 http://localhost:8088）
docker run -d --name campus-trade --restart unless-stopped -p 80:80 campus-trade-allinone:latest
```

打开 <http://localhost> 即可（后台 <http://localhost/admin>）。常用命令：查看启动日志 `docker logs -f campus-trade`；停止 `docker stop campus-trade`；**重置为全新演示数据** `docker rm -f campus-trade` 后重新 `docker run`；持久化数据可挂载 `-v campus_mysql:/var/lib/mysql -v campus_upload:/data/upload`。

也可用 compose 版单服务：`docker compose -f docker/docker-compose.allinone.yml up -d --build`（映射 80，并挂载 `docker/data-allinone/`）。

### 方式 B：本地开发启动

见下方「本地启动」。也可用四服务 Compose（`docker/docker-compose.yml`，T7 定稿）。

## 本地启动（T0 阶段）

### 1. 数据库

```bash
# 方式 A：本机 MySQL 8（需 root 权限；会 DROP 并重建 campus_trade）
mysql -uroot -p --default-character-set=utf8mb4 < db/init.sql

# 方式 B：一键复位脚本（建库 + init.sql + FLUSHDB + 恢复上传目录）
bash scripts/reset-demo
```

`init.sql` 末尾自带 10 条自检 SQL，`pass` 列全为 `1` 即通过（表数 17、对账差值 0.00、8 种订单状态齐全等）。

### 2. 后端

```bash
cd backend
mvn spring-boot:run        # http://localhost:8080/api/ping  /doc.html
```

默认使用 `dev` profile（`localhost:3306` / `root` / `123456`；Redis `localhost:6379` 无密码）。可用 `.env` 或环境变量覆盖（见 `.env.example`）。

### 3. 前端

```bash
cd frontend
npm install
npm run dev                # http://localhost:5173 ，/api 与 /files 已代理到 8080
```

### 4. Docker Compose（T0.6 草稿）

```bash
cp .env.example .env       # 修改密码
cd frontend && npm run build
cd ../docker && docker compose up -d --build   # 四服务：mysql / redis / app / nginx
```

> T0 阶段 Compose 仅草稿，T7 定稿（健康检查、Nginx 反代、WS 升级头、四服务 healthy 验收）。

## 演示账号（密码统一 `123456`）

| 账号 | 角色 | 说明 |
|---|---|---|
| `admin` | 管理员 | 后台 |
| `2021001` | 学生 陈晓 | 已认证，正常 |
| `2021002` | 学生 李明 | 已认证，正常 |
| `2021003` | 学生 王思远 | **未认证**（用于演示 20004：不能发布/下单） |
| `2021004` | 学生 赵雪 | 已认证，正常 |
| `2021005` | 学生 刘洋 | **已禁用**（用于演示封禁） |

> 演示用户、手机号、邮箱均为虚构数据；`2021005` 为禁用示例，所有凭据仅用于本地演示。

## 演示数据速览（`db/init.sql`）

- **17 张表**；商品 38 条（覆盖 status 0/1/2/3/4/5/6，含 `off_shelf_source` 1/2/3；含 1 条在售「高等数学」教材供全文检索/同义词演示）
- **订单 10 单**，覆盖 8 种状态（10/20/30/40/60/70/80/90）；`uk_item_active` 保证进行中订单唯一
- **资金**：`Σ余额 741.00 + Σ托管 159.00 = Σ充值 900.00`，差值 `0.00`；流水 16 条（`balance_after` 链式一致）
- **聊天**：4 个会话 / 8 条消息，含 3 个未读非 0 会话；**举报**：135 被 3 个不同用户举报自动下架
- **推荐**：`user_behavior` 15 条 + `item_similar` 10 对

## 已实现接口（T1）

| 模块 | 接口 |
|---|---|
| 认证 | `POST /api/auth/register`、`POST /api/auth/login`、`POST /api/auth/logout` |
| 用户 | `GET/PUT /api/users/me`、`PUT /api/users/me/password`、`POST /api/users/me/certification/code`、`POST /api/users/me/certification` |
| 钱包 | `GET /api/users/me/wallet`、`GET /api/users/me/wallet/flows`、`POST /api/users/me/wallet/recharge` |
| 文件 | `POST /api/files/upload`（jpg/jpeg/png/webp ≤5MB，UUID 重命名，`/files/**` 访问） |
| 系统 | `GET /api/ping`（白名单） |
| 商品（T2） | `GET /api/items`（筛选 `keyword/categoryId/minPrice/maxPrice/sort` + 分页）、`GET /api/items/{id}`、`POST /api/items`、`PUT /api/items/{id}`、`PUT /api/items/{id}/off-shelf`、`PUT /api/items/{id}/relist`、`DELETE /api/items/{id}` |
| 分类 / 我的商品 | `GET /api/categories/tree`（Redis 缓存 1h）、`GET /api/users/me/items` |
| 收藏（T2） | `POST /api/favorites/{itemId}`、`DELETE /api/favorites/{itemId}`、`GET /api/favorites` |
| 管理后台-商品（T2） | `GET /api/admin/items`、`PUT /api/admin/items/{id}/audit`、`PUT /api/admin/items/{id}/off-shelf`（`@RequireRole(ADMIN)`） |
| 订单（T3） | `POST /api/orders`、`GET /api/orders/{id}`、`GET /api/orders/bought`、`GET /api/orders/sold`、`POST /api/orders/{id}/pay`、`POST /api/orders/{id}/pickup-code`、`POST /api/orders/{id}/verify`、`POST /api/orders/{id}/confirm`、`POST /api/orders/{id}/cancel`、`POST /api/orders/{id}/refund`、`POST /api/orders/{id}/refund/agree`、`POST /api/orders/{id}/refund/reject`、`GET /api/orders/{id}/logs` |
| 管理后台-退款/任务（T3） | `GET /api/admin/refunds`、`PUT /api/admin/refunds/{id}/arbitrate`、`POST /api/admin/task/{name}/run`（`order-timeout` / `auto-confirm` / `refund-auto-agree`） |
| 即时通讯（T4） | WS `ws://host/ws/chat?token=<jwt>`（帧：`PING`/`TEXT`/`READ`/`SYNC` ⇄ `PONG`/`ACK`/`NEW_MSG`/`READ_ACK`/`SYNC_RESP`/`ERROR`）；HTTP：`GET /api/chat/sessions`、`POST /api/chat/sessions`、`GET /api/chat/sessions/{id}/messages`（`lastId` 历史降序 / `sinceId` 增量升序）、`PUT /api/chat/sessions/{id}/read`、`GET /api/chat/unread-count`、`POST /api/chat/messages`（HTTP 兜底发送） |
| 评价 / 举报（T5） | `POST /api/orders/{id}/review`、`GET /api/reviews?userId=`（公开）、`POST /api/reports` |
| 管理后台-用户/订单/举报/看板（T5） | `GET /api/admin/users`、`PUT /api/admin/users/{id}/status`、`GET /api/admin/orders`、`GET /api/admin/orders/{orderId}/messages`、`GET /api/admin/reports`、`PUT /api/admin/reports/{id}/handle`、`GET /api/admin/dashboard` |

> 闭环与后台要点：评价仅订单 40 且参与方可评、同一订单每人一次（`uk_order_from`，重复→「您已评价过该订单」），评价后 `allowedActions` 不再含 `REVIEW`；举报同一内容每人一次（`uk_target_reporter`），同一商品累计 **3 个不同用户**（待处理/成立）举报 → 自动 `status=4, off_shelf_source=2`（卖家不可自行 relist）并转管理员复核，管理员处理后回写 `report.status/result`；`PUT /api/admin/users/{id}/status`：`1` 禁用 = 同步写 `user:status` 缓存 + `SessionManager.kick(userId)` 踢 WS + 批量下架其在售商品（source=2）/ `2` 限制发布（发布接口 403）/ `0` 恢复正常，管理员账号不可被修改；`GET /api/admin/orders/{orderId}/messages` 仅 `@RequireRole(ADMIN)`，只读返回该订单 `buyer↔seller` 关于该 `item_id` 的唯一会话；看板 `gmv` = `status=40` 已完成订单金额之和。

> 即时通讯要点：`/ws/*` 由 `WsAuthFilter` 在握手阶段校验 `?token=`（JWT + 未登出 + 未封禁，否则 401/403 拒绝握手）；`SessionManager` 用 `ConcurrentHashMap<Long, Set<WebSocketSession>>` + `ConcurrentWebSocketSessionDecorator`，`kick(userId)` 踢全部连接；发送链路「先落库 → 更新会话（last_msg/未读+1）→ 推送 → ACK」，`clientMsgId` 唯一索引幂等、`from_user` 取服务端会话、推送在事务提交后执行；`chat_message.status` 仅 0 已发送/2 已读；`READ lastMsgId` 精确清零（未读 = id>lastMsgId 且 status≠2 的条数）；重连后按会话 `sinceId` 补拉（`SYNC`/`SYNC_RESP` 或 HTTP `sinceId`）；敏感词替换为 `*`；限流每用户 10 条/10 秒 + 同会话 30 条/分钟（WS 与 HTTP 共用计数）；订单状态变更写入 type=5 系统消息（from_user=0）并推送；「联系卖家」新建会话自动发 type=3 商品卡片。前端 `src/utils/socket.js` 单例（心跳 30s、1→2→4→8→30s 退避重连）、`Chat.vue` 聊天页、导航「消息」红点。

> 交易要点：所有状态迁移 = 带前置状态条件的 UPDATE（CAS）+ 同事务资金/商品/流水/日志；下单三层防线（Redis SETNX 锁 TTL 5s + 条件更新 `item.status=1→2` + `uk_item_active`），同一买家 ≤3 笔待付款、10 次/分钟；支付条件扣款 `balance >= amount` + `SELECT … FOR UPDATE` 写 `balance_after` + 订单 CAS，重复支付幂等；取货码仅卖家在待交付可见、错 5 次锁 10 分钟；允许动作 `allowedActions` 由后端按状态×角色×是否已评计算；退款 `from_status` 分流（20 来源回在售；30 来源置已下架 source=3）；仲裁支持卖家 20→20（`deliver_time` 保持 NULL）/ 30→30 且重置 `deliver_time`；定时任务每单独立事务、`LIMIT 500` 分批、条件更新幂等。
> 并发实验（T3.11）：`IT_ENABLED=true DB_URL=... mvn -B -Dtest=ConcurrencyExperimentTest test`（需要真实 MySQL 8 + Redis；实跑结果：200 线程、耗时约 7.2s、成功 1 单、失败 199 单）。

> 商品要点：搜索 >=2 字走 ngram 全文索引并做同义词扩展（高数→高等数学、线代、概统、大物、408、四级/六级→四六级），单字降级 LIKE；返回 `titleHighlights/descriptionHighlights` 区间，前端 `HighlightText.vue` 用 `{{ }}` 分段渲染（禁用 v-html）；详情 Cache Aside 10 分钟 + 异步浏览量（同 IP 10 分钟去重）；`status=4` 的 `off_shelf_source` 1 卖家下架 / 2 平台强制 / 3 交付后退款，仅 1、3 可 relist；逻辑删除 `status=6`。

> 约定：统一响应 `{ code, message, data, traceId }`；金额字符串化；时间 `yyyy-MM-dd HH:mm:ss`。
> 认证验证码：`app.mail.mock=true`（dev 默认）时验证码回显在当前用户自己的响应中；prod 禁止 mock（启动守卫）。
> 登录失败 5 次锁定 15 分钟；`user:status` 缓存在 Redis，封禁即时生效（403 20003）。

## 下一步

按规范 T6（加分项）推进：`user_behavior` 完整行为采集、热度榜（Redis ZSet + 定时重算）、ItemCF 离线相似度 + `/api/items/recommend` 个性化推荐（登录则个性化 / 游客回退热榜）、`/api/items/hot`、缓存三防说明、限流切面统一、优化前后对比数据，并把 `hot-rank` / `itemcf` 接入 `/api/admin/task/{name}/run`。
