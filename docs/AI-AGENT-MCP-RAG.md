# AI 智能体服务：Agent + MCP + RAG

> 模块：`trip-ai-agent-8060` ｜ 端口：8060 ｜ 语言：Java 8 + Spring Boot 2.3.2
> 只依赖 MySQL（和可选的 DeepSeek API），不依赖 Nacos / Redis / ES，可独立启动。

---

## 1. 设计取舍

这个项目里已经躺着 **18 篇攻略 + 15 篇游记**的真实正文（`strategy_content`、`travel_content`），
所以 RAG 不需要造假数据，直接吃业务库就行。围绕这一点做了三个决定：

| 问题 | 选择 | 原因 |
| --- | --- | --- |
| 没有大模型 key 能不能演示？ | 内置**规则引擎兜底**，和大模型走同一套工具/检索链路 | 课堂上不保证有网/有 key，但链路必须完整可跑 |
| 向量模型要外部服务？ | 默认**本地字符 n-gram 哈希向量**，可一键切成 OpenAI 兼容 embedding | 零依赖、可复现；换真模型只改配置 |
| 怎么让别的 AI 客户端用上这些能力？ | 内置 **MCP 服务端**，工具清单与 Agent 共用 | 同一份工具，Agent 和 Claude/Cursor 都能调 |

---

## 2. 整体架构

```
                        ┌──────────────────────────────┐
   浏览器 / 页面  ──────▶│  trip-ai-agent-8060 (8060)   │
                        │                              │
   MCP 客户端      ─────▶│  /ai/chat   /mcp   /sse      │
 (Claude/Cursor)        └──────────────┬───────────────┘
                                       │
                    ┌──────────────────┼───────────────────┐
                    ▼                  ▼                   ▼
            ┌──────────────┐   ┌──────────────┐   ┌──────────────┐
            │ TravelAgent  │   │  McpServer   │   │  RagService  │
            │ 工具调用循环  │   │ JSON-RPC 2.0 │   │ 混合检索      │
            └──────┬───────┘   └──────┬───────┘   └──────┬───────┘
                   │                  │                   │
                   └──────────┬───────┴───────────────────┘
                              ▼
                    ┌──────────────────┐        ┌─────────────────┐
                    │   ToolRegistry   │───────▶│  DeepSeek API   │
                    │  8 个旅行工具     │        │ (OpenAI 兼容)    │
                    └────────┬─────────┘        └─────────────────┘
                             ▼
                    ┌──────────────────┐
                    │   MySQL 8.0      │
                    │  trip_article    │
                    │  ├ strategy/…    │  ← 业务数据（只读）
                    │  └ ai_rag_*      │  ← RAG 索引 / 日志
                    └──────────────────┘
```

---

## 3. 代码结构

```
trip-ai-agent-8060/
├── src/main/java/com/kawa/
│   ├── AiApplication_8060.java          启动类
│   ├── config/
│   │   ├── AiProperties.java            全部配置项（trip.ai.*）
│   │   ├── AiConfig.java                向量模型/对话模型/启动预热装配
│   │   └── WebConfig.java               跨域 + 首页跳转
│   ├── rag/                             ── RAG ──
│   │   ├── RagService.java              建索引/加载/混合检索（核心）
│   │   ├── HashingEmbeddingModel.java   本地字符 n-gram 哈希向量
│   │   ├── OpenAiEmbeddingModel.java    远程 embedding（可选）
│   │   ├── Bm25Index.java               BM25 关键词打分
│   │   ├── Tokenizer.java               中文单字+二元组分词
│   │   ├── TextChunker.java             句子边界切块
│   │   ├── HtmlText.java                HTML 正文清洗
│   │   ├── Chunk.java / RagDoc.java / Hit.java
│   │   └── EmbeddingModel.java
│   ├── llm/                             ── 模型适配 ──
│   │   ├── ChatModel.java               统一接口
│   │   ├── OpenAiChatModel.java         DeepSeek/Qwen/Ollama 都走这套
│   │   └── RuleBasedChatModel.java      无 key 时的规则引擎
│   ├── agent/
│   │   ├── TravelAgent.java             ReAct 循环（核心）
│   │   ├── ConversationMemory.java      会话记忆
│   │   ├── ChatLogRepository.java       对话日志落库
│   │   ├── AgentAnswer.java / ToolInvocation.java
│   ├── tool/                            ── 工具 ──
│   │   ├── ToolRegistry.java            工具注册表（Agent 与 MCP 共用）
│   │   ├── TripRepository.java          业务库只读查询
│   │   └── 8 个 XxxTool.java
│   ├── mcp/                             ── MCP ──
│   │   ├── McpServer.java               JSON-RPC 方法与能力声明
│   │   └── McpSessions.java             会话管理
│   └── web/
│       ├── ChatController.java          /ai/chat /ai/health /ai/tools
│       ├── RagController.java           /ai/rag/**
│       ├── McpController.java           /mcp（Streamable HTTP）
│       └── McpSseController.java        /sse + /message（老版传输）
└── src/main/resources/
    ├── application.yml
    ├── db/ai-schema.sql                 自动建表（IF NOT EXISTS）
    └── static/ai/index.html             内置聊天页面
```

---

## 4. RAG 详解

### 4.1 数据来源

| 来源表 | 组装成什么 |
| --- | --- |
| `strategy` + `strategy_content` | 标题 + 副标题 + 目的地 + 主题 + 分类 + 摘要 + 正文 |
| `travel` + `travel_content` | 标题 + 目的地 + 摘要 + 天数 + 人数 + 人均花费 + 正文 |

共 33 篇文档 → 248 个切块（实测）。

### 4.2 处理流程

```
正文 HTML ──HtmlText──▶ 纯文本 ──TextChunker──▶ 400 字/重叠 80 的块
                                                      │
                                     ┌────────────────┴────────────────┐
                                     ▼                                 ▼
                          HashingEmbeddingModel 768 维            Tokenizer
                          （或远程 embedding）                      ↓
                                     │                          Bm25Index
                                     ▼
                              ai_rag_chunk（向量以 JSON 存 MEDIUMTEXT）
```

**为什么用哈希向量而不是直接上模型？**
`feature hashing` 把「单字 + 二元组」映射到固定维度，中文短语（"广州长隆"、"亲子游"）的相似度
已经足够支撑检索，而且：离线可用、结果确定、重建索引只要 400ms。
要升级成真语义向量，把 `trip.ai.embedding.enabled` 打开并配 `base-url`/`api-key` 即可，其它代码不动。

### 4.3 混合检索

```java
vectorScore  = cosine(queryVec, chunkVec)        // 语义相近
lexicalScore = bm25(queryTokens, chunkTokens)    // 专有名词精确命中
finalScore   = 0.65 * norm(vectorScore) + 0.35 * norm(lexicalScore)
```

两个分数各自按本次候选集的最大值归一化后再融合，避免量纲不一致。
同一篇文档最多取 2 个切块，防止 Top5 全是一篇攻略的不同段落。

### 4.4 表结构

| 表 | 作用 |
| --- | --- |
| `ai_rag_doc` | 文档元数据（标题、目的地、url、正文指纹） |
| `ai_rag_chunk` | 切块 + 向量 + 向量模型 + 维度 |
| `ai_rag_meta` | 每次重建的记录（耗时、文档数、切块数） |
| `ai_chat_log` | 每轮问答 + 工具调用链 + 引用 |

### 4.5 实际检索效果

```bash
curl "http://127.0.0.1:8060/ai/rag/search?q=广州长隆亲子游怎么安排&topK=3"
```

| 排名 | 文档 | 向量分 | BM25 | 融合分 |
| --- | --- | --- | --- | --- |
| 1 | 超实用的长隆亲子游攻略，出发前必看 | 1.000 | 1.000 | **1.000** |
| 2 | 同上（不同切块） | 0.833 | 0.792 | 0.818 |
| 3 | 记匆忙的广州四日游（游记） | 0.700 | 0.456 | 0.615 |

---

## 5. Agent 详解

### 5.1 一次问答的完整过程

```
用户: 广州长隆亲子游怎么安排？
  │
  ├─ 1. 拼装：system prompt + 历史 + 本轮问题
  ├─ 2. 调模型（带 8 个工具的 JSON Schema）
  │     模型返回 4 个 tool_calls：
  │       search_knowledge{query:"广州长隆亲子游怎么安排 行程", topK:8}
  │       list_strategies{destName:"广州", keyword:"亲子", limit:10}
  │       get_strategy{id:1}
  │       get_strategy{id:2}
  ├─ 3. 依次执行工具，结果作为 role=tool 消息回填
  ├─ 4. 再调模型 → 输出带引用的中文答案
  └─ 5. 写 ai_chat_log，返回 answer + 工具轨迹 + 引用
```

实测：`4.7s` 完成，4 次工具调用，引用到 2 篇正确的攻略。

### 5.2 工具清单

| 工具 | 作用 |
| --- | --- |
| `search_knowledge` | RAG 混合检索（第一入口） |
| `list_strategies` | 按目的地/关键词列攻略 |
| `get_strategy` | 查攻略详情（含正文） |
| `list_travels` | 列游记（天数/人均花费） |
| `get_travel` | 查游记详情 |
| `list_destinations` | 查目的地 |
| `strategy_rankings` | 攻略榜单（浏览/收藏/点赞/评论） |
| `data_stats` | 数据规模统计 |

新增工具只要实现 `AgentTool` 并加 `@Component`，**Agent 和 MCP 会自动同时多出一个能力**。

### 5.3 降级策略

```
primary = OpenAiChatModel(可用?) ──是──▶ 正常调用
                                   │
                                   否 / 调用异常
                                   ▼
                        RuleBasedChatModel
                        · 关键词判断意图
                        · 发起同样的工具调用
                        · 用工具结果拼答案
```

所以 `llmConfigured=false` 时，`/ai/chat` 返回的内容依然是「真实检索结果 + 引用」，
只是没有大模型润色，`model` 字段会显示 `rule-based-fallback`。

### 5.4 流式输出

`POST /ai/chat/stream` 返回 SSE，Agent 的每一步都会实时推给前端：

| 事件 | data | 说明 |
| --- | --- | --- |
| `meta` | `{sessionId, model, fallback}` | 本次用的模型 |
| `delta` | `{text}` | 增量文本，前端追加渲染 |
| `reset` | `{}` | 丢弃已收到的文本（这一轮其实是工具调用） |
| `tool` | `{name, arguments, result, costMs, error}` | 一次工具调用结束 |
| `done` | `AgentAnswer` | 完整答案 + 引用 + 工具轨迹 |
| `error` | `{message}` | 出错 |

实现要点：

1. `OpenAiChatModel.stream()` 用 `stream: true` 请求 DeepSeek，逐行解析 `data: {...}`，
   把 `delta.content` 回调出去；`tool_calls` 在流里是**按 index 分片**下发的，要自己拼接
   `name` 和 `arguments`。
2. 前端不能用 `EventSource`（它只支持 GET），所以用 `fetch` + `ReadableStream` 手动解析 SSE 帧。
3. 如果某一轮其实返回的是 `tool_calls`（模型一般不会同时吐文本），服务端会先发 `reset`，
   前端清空气泡再等最终答案。

```bash
curl -N -X POST http://127.0.0.1:8060/ai/chat/stream \
  -H "Content-Type: application/json" \
  -d '{"sessionId":"s1","message":"广州长隆亲子游怎么安排"}'
```

---

## 6. MCP 详解

### 6.1 两种传输

| 传输 | 端点 | 协议版本 |
| --- | --- | --- |
| **Streamable HTTP**（推荐） | `POST /mcp` | 2025-03-26 / 2025-06-18 |
| HTTP + SSE（老版兼容） | `GET /sse` → `POST /message` | 2024-11-05 |

### 6.2 支持的方法

| 方法 | 说明 |
| --- | --- |
| `initialize` | 握手，协商协议版本，返回 capabilities / serverInfo |
| `notifications/initialized` | 客户端通知，返回 202 |
| `ping` | 心跳 |
| `tools/list` | 8 个工具 + JSON Schema |
| `tools/call` | 执行工具，返回 `content[].text` + `structuredContent` |
| `resources/list` | 攻略/游记列表（`trip://strategy/{id}`） |
| `resources/read` | 读资源，返回 markdown |
| `prompts/list` / `prompts/get` | 内置 `plan_trip` 行程规划模板 |
| `logging/setLevel` | 兼容占位 |

不支持的方法按规范返回 `-32601 Method not found`。

### 6.3 客户端配置

**Claude Desktop / Cursor**（`claude_desktop_config.json` 或 `.cursor/mcp.json`）：

```json
{
  "mcpServers": {
    "trip-travel": {
      "type": "http",
      "url": "http://127.0.0.1:8060/mcp"
    }
  }
}
```

老版本客户端用 SSE：

```json
{
  "mcpServers": {
    "trip-travel-sse": {
      "url": "http://127.0.0.1:8060/sse"
    }
  }
}
```

### 6.4 手动调一遍

```bash
# 1) 握手
curl -s -X POST http://127.0.0.1:8060/mcp -H "Content-Type: application/json" \
  -d '{"jsonrpc":"2.0","id":1,"method":"initialize","params":{"protocolVersion":"2025-03-26","capabilities":{},"clientInfo":{"name":"curl","version":"1"}}}'

# 2) 看工具
curl -s -X POST http://127.0.0.1:8060/mcp -H "Content-Type: application/json" \
  -d '{"jsonrpc":"2.0","id":2,"method":"tools/list"}'

# 3) 调工具
curl -s -X POST http://127.0.0.1:8060/mcp -H "Content-Type: application/json" \
  -d '{"jsonrpc":"2.0","id":3,"method":"tools/call","params":{"name":"search_knowledge","arguments":{"query":"广州长隆亲子游","topK":2}}}'
```

### 6.5 资源 URI 规范

```
trip://strategy/{id}   攻略详情
trip://travel/{id}     游记详情
```

### 6.6 通过网关访问

AI 服务以 `trip-ai-agent` 注册到 Nacos 后，网关（9999）加了两条路由：

```yaml
- id: ai_route
  uri: lb://trip-ai-agent
  predicates:
    - Path=/ai/**
- id: mcp_route
  uri: lb://trip-ai-agent
  predicates:
    - Path=/mcp,/sse,/message
```

注意 **`ai_route` 没有配 `StripPrefix`**：AI 服务的接口本身就是 `/ai/chat`、`/ai/rag/**`，
剥掉 `/ai` 反而会 404。这和 `/article/**`→`StripPrefix=1` 的路由不一样。

所以下面两个地址等价：

```
http://127.0.0.1:8060/ai/health     直连
http://127.0.0.1:9999/ai/health     经网关（走 Nacos 服务发现 + 负载均衡）
```

MCP 客户端也可以连网关：`http://127.0.0.1:9999/mcp`。

AI 服务默认不注册 Nacos（`NACOS_ENABLED=false`），保证没装 Nacos 时也能独立启动；
`start-all.bat` 里会把它打开。

---

## 7. 接口与配置

### 7.1 REST 接口

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/ai/chat` | `{"sessionId":"u1","message":"..."}` |
| POST | `/ai/session/clear?sessionId=u1` | 清空会话记忆 |
| POST | `/ai/rag/rebuild` | 全量重建索引 |
| GET | `/ai/rag/search?q=&topK=` | 直接看检索结果 |
| GET | `/ai/rag/stats` | 索引状态 |
| GET | `/ai/health` | 自检 |
| GET | `/ai/tools` | 工具清单 |

### 7.2 关键配置（`application.yml`）

| 配置 | 默认值 | 说明 |
| --- | --- | --- |
| `trip.ai.llm.enabled` | true | 关掉就强制走规则引擎 |
| `trip.ai.llm.base-url` | `https://api.deepseek.com/v1` | OpenAI 兼容地址 |
| `trip.ai.llm.model` | `deepseek-chat` | |
| `trip.ai.llm.max-tool-rounds` | 6 | 最多几次工具往返 |
| `trip.ai.rag.chunk-size` | 400 | 切块长度 |
| `trip.ai.rag.chunk-overlap` | 80 | 切块重叠 |
| `trip.ai.rag.top-k` | 5 | 检索条数 |
| `trip.ai.rag.vector-weight` | 0.65 | 向量分权重 |
| `trip.ai.embedding.enabled` | false | 是否用远程 embedding |

### 7.3 环境变量

| 变量 | 说明 |
| --- | --- |
| `DEEPSEEK_API_KEY` | 大模型 key（不配也能跑） |
| `TRIP_DB_USER` / `TRIP_DB_PASSWORD` | 数据库账号 |
| `TRIP_AI_LLM_BASE_URL` / `TRIP_AI_LLM_MODEL` | 换模型网关 |
| `TRIP_AI_EMBEDDING_ENABLED` / `_BASE_URL` / `_API_KEY` / `_MODEL` | 换向量模型 |

> 本机把这些变量写进 `local-env.bat`（已 gitignore），启动脚本会自动加载。

---

## 8. 验证记录

在本机（MySQL 8.0.46 / JDK 8 / 无 Nacos-Redis-ES）实测：

| 项 | 结果 |
| --- | --- |
| 服务启动 | 3.9s，内嵌 Tomcat 9.0.37 |
| RAG 建索引 | 33 篇文档 → 248 个切块，397ms |
| `/ai/rag/search` | 首条命中率正常（长隆亲子游 → 对应攻略） |
| `/ai/chat` + DeepSeek | 4.7s，4 次工具调用，答案带引用 |
| MCP `initialize` | 返回 `2025-03-26` + 4 项 capabilities + session id |
| MCP `tools/list` | 8 个工具 |
| MCP `tools/call` | 返回结构化检索结果 |
| MCP notification | 202 空响应 |
| MCP `prompts/get` / `resources/read` | 正常 |
| MCP SSE | `endpoint` → `message` 两帧正常 |
| 聊天页面 | `/ai/` 200，13KB |

---

## 9. 还可以怎么扩展

1. **换真语义向量**：开 `embedding.enabled`，指向 Ollama（`http://127.0.0.1:11434/v1`）免费用本地模型。
2. **工具改成调微服务**：把 `TripRepository` 的 SQL 换成 Feign 调 `trip-article`，
   就能走网关 + Nacos + 鉴权，和现有微服务体系完全对齐。
3. **流式输出**：`OpenAiChatModel` 加 `stream: true`，Controller 用 `SseEmitter` 逐 token 推。
4. **索引换 ES kNN**：项目已有 ES 模块，把 `ai_rag_chunk` 换成 `dense_vector` 字段即可。
5. **加权限**：在 `WebConfig` 上挂网关同款 `LoginInterceptor`，区分游客/登录用户可问的范围。
