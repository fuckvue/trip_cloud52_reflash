-- =====================================================================
-- AI 模块自带表结构（可重复执行）
-- 库：trip_article（和业务表同库，方便 join；也可以单独建库后改配置）
-- =====================================================================

-- 知识库文档：一篇攻略 / 一篇游记 = 一条 doc
CREATE TABLE IF NOT EXISTS `ai_rag_doc`
(
    `doc_id`       VARCHAR(64)  NOT NULL COMMENT '文档ID，如 strategy:1',
    `doc_type`     VARCHAR(32)  NOT NULL COMMENT 'strategy / travel',
    `source_id`    BIGINT       NULL COMMENT '业务主键',
    `title`        VARCHAR(512) NULL,
    `dest_name`    VARCHAR(255) NULL,
    `summary`      VARCHAR(2048) NULL,
    `url`          VARCHAR(512) NULL COMMENT '前端详情页地址',
    `content_hash` VARCHAR(64)  NULL COMMENT '正文指纹，用于增量重建',
    `updated_at`   DATETIME     NULL,
    PRIMARY KEY (`doc_id`),
    KEY `idx_doc_type` (`doc_type`),
    KEY `idx_source` (`source_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='RAG 文档元数据';

-- 文档切块 + 向量（向量以 JSON 数组存字符串，行数不多时足够用）
CREATE TABLE IF NOT EXISTS `ai_rag_chunk`
(
    `id`          BIGINT       NOT NULL AUTO_INCREMENT,
    `doc_id`      VARCHAR(64)  NOT NULL,
    `doc_type`    VARCHAR(32)  NOT NULL,
    `title`       VARCHAR(512) NULL,
    `dest_name`   VARCHAR(255) NULL,
    `url`         VARCHAR(512) NULL,
    `chunk_index` INT          NOT NULL DEFAULT 0,
    `content`     TEXT         NULL,
    `token_len`   INT          NULL,
    `vector`      MEDIUMTEXT   NULL COMMENT 'JSON 浮点数组',
    `vector_dim`  INT          NULL,
    `embed_model` VARCHAR(64)  NULL,
    `updated_at`  DATETIME     NULL,
    PRIMARY KEY (`id`),
    KEY `idx_doc_id` (`doc_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='RAG 切块与向量';

-- 索引构建记录，方便排查什么时候建过
CREATE TABLE IF NOT EXISTS `ai_rag_meta`
(
    `id`         INT          NOT NULL AUTO_INCREMENT,
    `built_at`   DATETIME     NULL,
    `doc_count`  INT          NULL,
    `chunk_count` INT         NULL,
    `vector_dim` INT          NULL,
    `embed_model` VARCHAR(64) NULL,
    `cost_ms`    BIGINT       NULL,
    PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='RAG 索引构建记录';

-- 对话日志：谁问了什么、调了哪些工具、答了什么
CREATE TABLE IF NOT EXISTS `ai_chat_log`
(
    `id`          BIGINT       NOT NULL AUTO_INCREMENT,
    `session_id`  VARCHAR(64)  NULL,
    `question`    TEXT         NULL,
    `answer`      TEXT         NULL,
    `tool_trace`  TEXT         NULL COMMENT '工具调用链 JSON',
    `citations`   TEXT         NULL COMMENT '引用来源 JSON',
    `model`       VARCHAR(64)  NULL,
    `cost_ms`     BIGINT       NULL,
    `created_at`  DATETIME     NULL,
    PRIMARY KEY (`id`),
    KEY `idx_session` (`session_id`),
    KEY `idx_created` (`created_at`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='AI 对话日志';

-- --------------------------------------------------------------------- 文档知识库（用户上传的 Word / PDF / TXT）
CREATE TABLE IF NOT EXISTS `ai_kb_doc`
(
    `id`           BIGINT       NOT NULL AUTO_INCREMENT,
    `name`         VARCHAR(512) NULL COMMENT '原始文件名',
    `file_type`    VARCHAR(32)  NULL COMMENT 'pdf/docx/txt/md',
    `size_bytes`   BIGINT       NULL,
    `char_count`   INT          NULL COMMENT '提取出的字符数',
    `chunk_count`  INT          NULL,
    `status`       VARCHAR(32)  NULL COMMENT 'READY / FAILED',
    `error_msg`    VARCHAR(512) NULL,
    `content`      MEDIUMTEXT   NULL COMMENT '提取出的纯文本',
    `content_hash` VARCHAR(64)  NULL,
    `created_at`   DATETIME     NULL,
    PRIMARY KEY (`id`),
    KEY `idx_status` (`status`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='文档知识库';
