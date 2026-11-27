# OTA 运维助手（同一套 Agent 骨架的第二个领域）

旅游助手和 OTA 助手**共用同一份代码**，只通过 `trip.ai.domain` 切换：

| 领域 | 启动方式 | 语料 | 工具 |
| --- | --- | --- | --- |
| `travel`（默认） | `java -jar trip-ai-agent-8060.jar` | 攻略 + 游记 | 8 个旅游工具 |
| `ota` | `java -jar ... --spring.profiles.active=ota` | 手册 + 工单 + FAQ + 故障码 | 5 个 OTA 运维工具 |

```bat
start-ai.bat        :: 旅游助手
start-ai-ota.bat    :: OTA 运维助手（本项目改版后的主形态）
```

![OTA 运维助手](ota-assistant.png)

---

## 1. 为什么能共用一套代码

把三处「领域相关」的东西抽成了配置：

```
trip.ai.domain = ota
        │
        ├── 语料：RagSource 接口 → OtaRagSource / StrategyRagSource / TravelRagSource
        │         各自 enabled() 判断当前领域要不要参与建索引
        │
        ├── 工具：AgentTool.domain() → ToolRegistry 按领域过滤
        │         旅游 8 个工具 domain=travel，OTA 5 个工具 domain=ota
        │
        └── 人设：trip.ai.llm.system-prompt 直接在 application-ota.yml 里覆盖
```

Agent 循环、MCP 协议、流式输出、降级兜底、对话日志这些**一行没改**。

### 索引隔离

两套语料共用 `ai_rag_chunk` 表，如果不管就会互相覆盖。做法是给索引打了领域标记：

```java
indexKey() = embedder.name() + "@" + domain   // hashing-ngram@ota
```

启动时发现库里的 `embed_model` 和当前 `indexKey()` 不一致就自动全量重建，
所以 `--spring.profiles.active=ota` 和默认 profile 可以反复切换，不会串味。

---

## 2. 数据模型（`db/ota-data.sql`，启动自动灌入）

| 表 | 内容 |
| --- | --- |
| `ota_vehicle` | 5 台车：VIN、车型、区域、整车版本、OTA 状态 |
| `ota_component` | 各部件当前/目标版本、升级方式（全量/差分）、包大小 |
| `ota_task` | 7 个升级任务，含成功/失败/升级中/已回滚、失败码与原因 |
| `ota_fault_code` | 10 个故障码：等级、可能原因、处理建议 |
| `ota_doc` | 8 篇文档：3 篇手册、3 篇历史工单、2 篇 FAQ |

全部用 `INSERT IGNORE` + 固定主键，可重复执行。

---

## 3. 五个工具

| 工具 | 作用 | 什么时候被调 |
| --- | --- | --- |
| `search_ota_knowledge` | RAG 检索手册/工单/FAQ/故障码 | 描述现象但没给故障码时 |
| `query_fault_code` | 按码精确查或按关键词/部件模糊搜 | 用户提到 E1041 这类故障码 |
| `get_vehicle_info` | 查车辆信息 + 各部件版本 | 用户给了 VIN |
| `query_ota_task` | 按任务号/VIN/状态/部件查任务 | 问升级进展、哪些任务失败 |
| `ota_overview` | 车辆/任务/故障码/文档规模与失败分布 | 问整体情况 |

---

## 4. 实测效果

**问：「TBOX 升级卡在 62% 报 E1041，怎么处理？」**

- 调用链：`query_fault_code(E1041)` → `search_ota_knowledge("TBOX 升级卡在 62% 排查处理")`
- 4.6s，2 次工具调用，5 条引用
- 回答：结论（P1 差分包校验失败 + 不是包的问题）→ 4 步处理 → 前置条件 → 引用历史工单佐证 → 主动追问 VIN

**问：「LDC613P23R1000002 这台车现在什么情况？」**

- 调用链：`get_vehicle_info` → `query_ota_task` → `query_fault_code(E2057)` → `query_fault_code(E1041)`
- 5.1s，4 次工具调用
- 回答：给出**故障明细表**（任务号/部件/版本/进度/故障码/原因），并按 P0 → P1 排出处理顺序

---

## 5. 给测试/新人的使用建议

| 场景 | 怎么问 |
| --- | --- |
| 不懂某个故障码 | 「E2057 是什么原因」 |
| 升级失败了先干什么 | 「TBOX 升级失败 E1041，下一步怎么做」 |
| 查某台车 | 「LDC613P23R1000002 现在什么版本，有没有失败的部件」 |
| 接手一个新部件 | 「BMS 升级流程是什么，有哪些坑」 |
| 班前看板 | 「现在整体有多少失败任务，集中在哪些部件」 |

> 回答都带引用，可以点引用回到原文（手册/工单），避免「AI 编的」。

---

## 6. 后续可以怎么扩

1. **接真实数据**：把 `ota_*` 表换成公司 OTA 平台的只读从库或接口，工具代码不用改；
2. **接工单系统**：加一个 `create_ticket` 工具，让助手定位完直接生成工单草稿；
3. **日志关联**：把 hiview/车端日志按 VIN + 任务号检索做成工具，实现「给故障码自动拉日志」；
4. **权限**：按角色（测试/开发/运维）限制可查的工具与车辆范围。
