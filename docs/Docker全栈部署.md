# 旅游微服务全栈 Docker 一键部署

一套 `docker compose up -d` 拉起 **MySQL + Redis + MongoDB + Elasticsearch + Nacos + 6 个微服务 + 2 个前端站点**，共 12 个容器。

![部署后的前台首页](docker-site.png)

---

## 1. 一键启动

```bash
# 首次：构建镜像 + 启动（Maven 打包约 3 分钟）
docker compose up -d --build

# 查看状态
docker ps

# 停止（保留数据）
docker compose down

# 停止并清空数据
docker compose down -v
```

| 入口 | 地址 |
| --- | --- |
| 前台站点 | http://localhost |
| 后台站点 | http://localhost:82 |
| 网关 | http://localhost:9999 |
| Nacos 控制台 | http://localhost:8848/nacos （nacos/nacos） |

---

## 2. 服务编排

```
                    ┌──────────────┐
   浏览器 ──────────▶│  website 80  │
                     │  mgr 82      │
                     └──────┬───────┘
                            │ http://localhost:9999
                     ┌──────▼───────┐
                     │ gateway 9999 │  lb:// 服务名
                     └──────┬───────┘
        ┌──────────┬────────┼────────┬──────────┐
   ┌────▼───┐ ┌────▼───┐ ┌──▼───┐ ┌──▼────┐ ┌───▼────┐
   │ user   │ │article │ │ data │ │comment│ │ search │
   └────┬───┘ └────┬───┘ └──┬───┘ └──┬────┘ └───┬────┘
        │          │        │        │          │
   ┌────▼──────────▼────────▼──┐  ┌──▼───┐  ┌───▼────┐
   │      MySQL 8.0            │  │Mongo │  │  ES    │
   └───────────────────────────┘  └──────┘  └────────┘
                   │ 注册/配置
              ┌────▼────┐
              │  Nacos  │
              └─────────┘
```

镜像采用**多阶段构建**：`maven` 阶段把 8 个模块打成可执行 jar，运行阶段只放 jar（一个镜像跑 8 个进程，用 `JAR` 环境变量区分），最终镜像约 **660MB**。

---

## 3. 自动初始化做了什么

| 步骤 | 实现 |
| --- | --- |
| 建库 | `docker/init/00-create-db.sql`（trip_user / trip_article / trip_data） |
| 灌数据 | `01-trip-user.sql`、`02-trip-article.sql`（Navicat 导出，已补 `USE` 语句） |
| 修正测试账号密码 | `03-fix-password.sql`：`UPPER(MD5(CONCAT('1111', phone)))` |
| 发布 Nacos 配置 | `nacos-init` 容器：建命名空间 + 逐份 POST 那 10 个 yaml |
| 配置里的地址改写 | `docker/nacos/*.yaml`：`127.0.0.1` → `mysql` / `redis` / `mongo` / `elasticsearch` |

`nacos-init` 是**一次性容器**，跑完就退出（`docker ps -a` 里能看到 `Exited (0)`）。

---

## 4. 实测结果

| 检查项 | 结果 |
| --- | --- |
| 容器数 | 12 个，全部 Up（mysql/redis/es 为 healthy） |
| Nacos 注册 | `trip-user`、`trip-article`、`trip-data`、`trip-comment`、`trip-search`、`trip-gateway` |
| 前台首页 | HTTP 200，banner / 攻略卡片 / 游记列表均从数据库加载 |
| 后台站点 | HTTP 200 |
| 网关调用 | `/article/destinations/list`、`/article/banners/query` 返回真实数据 |
| 登录 | `username=15111111111&password=1111` → 返回 token（用户 dafei） |
| 内存占用 | 12 个容器合计约 **4.9GB**（ES 900MB 最大，各 JVM 320~450MB） |

---

## 5. 已知限制

1. **Elasticsearch 索引为空**：搜索接口 `/search/q` 能通但返回 `data: null`。
   原项目需要单独导入一次索引（本项目没有全量导入接口），要搜索能用需要额外跑一次导入脚本。
2. **AI 智能体服务不在此编排**：它在独立仓库 `ai-agent-platform`，有自己的 compose。
   网关里 `/ai/**` 的路由仍保留，AI 服务起来后自动可用。
3. **评论图片**：用 `comment-uploads` 数据卷持久化，容器重建不丢。
4. **测试数据**：MySQL 只灌了用户和文章两个库，Mongo 是空的（评论从零开始）。

---

## 6. 排错

| 现象 | 原因 | 解决 |
| --- | --- | --- |
| `port is already allocated` | 本机 80/82/9999/8848 被占用 | 先停掉本机跑着的站点和网关 |
| 服务起不来且日志刷 Nacos 连接失败 | 配置没来得及发布 | `docker logs trip-nacos-init` 看是否发布成功 |
| `Ignore the empty nacos configuration` | 共享配置 dataId 不存在（WARN，可忽略） | 不影响启动 |
| MySQL 初始化没执行 | 数据卷已存在 | `docker compose down -v` 后重来 |
| 内存不够 | 12 个容器需要约 5GB | Docker Desktop 内存调到 ≥8GB |
