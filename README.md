# 校园二手交易管理系统（campus-trade）

> 数据库实训项目：按实训 PPT 的核心数据模型精简为 **9 张表**，包含注册登录、商品发布/审核、搜索筛选、收藏、下单支付、取货码核验、确认收货、退款仲裁、双向评价、实时聊天、管理后台。后端 Spring Boot 3 + MySQL 8 + Redis 7，前端 Vue 3 + Element Plus。

## 目录结构

```
campus-trade/
├── backend/            Spring Boot 3 后端（Java 17 + MyBatis-Plus）
├── frontend/           Vue 3 + Vite 5 + Element Plus（学生端 + /admin 后台）
├── db/init.sql         9 张表 DDL + 索引 + 演示数据 + 自检 SQL
├── docker/             单容器 all-in-one 镜像与 docker compose
├── scripts/reset-demo  一键复位演示库
└── .env.example        本地开发环境变量示例
```

## 数据库（9 张表）

| 表 | 说明 |
| --- | --- |
| `user` | 用户：学号唯一，`role` 0 学生 / 1 管理员，`status` 0 正常 / 1 禁用 / 2 限制发布，`cert_status` 认证状态 |
| `category` | 两级分类，`parent_id = 0` 为一级分类 |
| `item` | 商品：`status` 0 待审核 / 1 在售 / 2 已锁定 / 3 已售出 / 4 已下架 / 5 审核驳回 / 6 已删除；`FULLTEXT(title, description) WITH PARSER ngram` |
| `favorite` | 收藏，`uk_user_item(user_id, item_id)` 防重复 |
| `orders` | 订单：8 种状态；`uk_item_active(item_id, active_flag)` 保证同一商品最多一个进行中订单 |
| `refund` | 退款/仲裁：`uk_refund_active(order_id, active_flag)` 保证同单最多一个进行中退款 |
| `review` | 双向评价：`uk_order_from(order_id, from_user_id)` 同一订单每人一次 |
| `chat_session` | 聊天会话（辅助表）：`uk_users_item(user_a, user_b, item_id)` |
| `chat_message` | 消息：`uk_client_msg(client_msg_id)` 幂等，`status` 0 已发送 / 2 已读 |

相关约束尽量在数据库层表达：主键、唯一约束、非空与默认值、索引；表间关联为应用层维护的逻辑引用（未声明物理 `FOREIGN KEY`）。

## 功能

- **用户**：注册/登录/登出（JWT）、修改昵称与手机、修改密码、登录失败 5 次锁定。
- **商品**：发布/编辑（标题、描述、售价、原价、成色）、管理员审核（通过/驳回）、下架/重新上架/删除、关键词全文检索（同义词扩展 + 单字降级 LIKE + 高亮）、分类/价格筛选与排序、详情缓存。
- **交易**：下单三层防线（Redis 锁 + 条件更新 + `uk_item_active`）、模拟支付、取货码生成/核验（失败 5 次锁 10 分钟）、确认收货、取消。
- **退款**：买家申请 → 卖家同意（订单 80）或拒绝 → 管理员仲裁（支持买家 80；支持卖家按 `from_status` 回到 20 或 30）。
- **评价**：订单完成后买卖双方互评（评分 + 标签 + 内容）。
- **聊天**：WebSocket 实时聊天、会话列表、未读数、已读回执、商品卡片消息、断线重连与补拉；管理员可按订单只读查看聊天记录。
- **后台**：数据看板（成交额、订单、用户、商品、待审核、待退款）、商品审核、退款仲裁、用户管理（禁言/禁用并踢下线、下架在售商品）、订单管理。

## 技术栈

Java 17 · Spring Boot 3.2.5 · MyBatis-Plus 3.5.5 · MySQL 8 · Redis 7 · jjwt · Knife4j · Vue 3 · Vite 5 · Pinia · Element Plus

## 快速启动

### 方式 A：单容器 all-in-one（推荐）

```bash
# 1) 准备产物
cd backend && mvn -DskipTests package && cd ../frontend && npm install && npm run build && cd ..

# 2) 构建镜像（基于本地 mysql:8.0，内置 Java 17 / Nginx / Redis）
docker build --progress=plain -f docker/allinone/Dockerfile -t campus-trade-allinone:latest .

# 3) 启动
docker run -d --name campus-trade --restart unless-stopped -p 80:80 campus-trade-allinone:latest
```

打开 <http://localhost>（后台 <http://localhost/admin>）。查看日志 `docker logs -f campus-trade`；停止 `docker stop campus-trade`；**重置为全新演示数据** `docker rm -f campus-trade` 后重新 `docker run`。

### 方式 B：本地开发

```bash
cd backend  && mvn spring-boot:run     # 需要本地 MySQL 3306 / Redis 6379
cd frontend && npm install && npm run dev
```

默认 `dev` profile（`localhost:3306` / `root` / `123456`；Redis 无密码），可用 `.env` 或环境变量覆盖（见 `.env.example`）。

## 演示账号（密码统一 `123456`）

| 学号 | 角色 | 说明 |
| --- | --- | --- |
| `admin` | 管理员 | 后台 `/admin` |
| `2021001` | 学生 陈晓 | 已认证 |
| `2021002` | 学生 李明 | 已认证 |
| `2021003` | 学生 王思远 | 未认证 |
| `2021004` | 学生 赵雪 | 已认证 |
| `2021005` | 学生 刘洋 | 已禁用 |

## 主要接口

| 模块 | 接口 |
| --- | --- |
| 认证/用户 | `POST /api/auth/register`、`POST /api/auth/login`、`POST /api/auth/logout`、`GET/PUT /api/users/me`、`PUT /api/users/me/password` |
| 分类/商品 | `GET /api/categories/tree`、`GET /api/items`、`GET /api/items/{id}`、`POST /api/items`、`PUT /api/items/{id}`、`PUT /api/items/{id}/off-shelf`、`PUT /api/items/{id}/relist`、`DELETE /api/items/{id}`、`GET /api/items/mine` |
| 收藏 | `POST/DELETE /api/items/{id}/favorite`、`GET /api/favorites` |
| 订单/退款 | `POST /api/orders`、`GET /api/orders/bought|sold`、`GET /api/orders/{id}`、`POST /api/orders/{id}/pay|pickup-code|verify|confirm|cancel`、`POST /api/orders/{id}/refund`、`POST /api/orders/{id}/refund/agree|reject` |
| 评价 | `POST /api/orders/{orderId}/review`、`GET /api/reviews?userId=` |
| 聊天 | `GET /api/chat/sessions`、`POST /api/chat/sessions`、`GET /api/chat/sessions/{id}/messages`、`PUT /api/chat/sessions/{id}/read`、`GET /api/chat/unread-count`、`WS /ws/chat?token=` |
| 管理后台 | `GET /api/admin/dashboard`、`GET /api/admin/items`、`PUT /api/admin/items/{id}/audit|off-shelf`、`GET /api/admin/refunds`、`PUT /api/admin/refunds/{id}/arbitrate`、`GET /api/admin/users`、`PUT /api/admin/users/{id}/status`、`GET /api/admin/orders`、`GET /api/admin/orders/{orderId}/messages`、`POST /api/admin/task/{name}/run` |

## 与实训 PPT 对齐说明

按 PPT 的 E-R 图与关系模式（核心 8 张表 + `chat_session` 辅助表）精简字段后，已移除：钱包与余额流水（`wallet`、`wallet_flow`）、学号/邮箱认证（`user_certification` 与邮件发送）、商品多图与文件上传（`item_image`）、订单状态流水（`order_log`）、举报（`report`）、行为与推荐（`user_behavior`、`item_similar`）、商品校区字段，以及对应的前端页面与入口。

PPT 第 13–16 页提到的数据库高级对象（视图、存储过程、触发器、物理外键）尚未建在本项目中：状态联动、校验与统计目前都在 Spring Boot 应用层完成。后续如需要，可在 `db/init.sql` 中补充对应对象。
