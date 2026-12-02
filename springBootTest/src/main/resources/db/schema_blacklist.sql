-- ============================================================
-- Fenglin Blog —— 黑名单系统：关键词黑名单 + 用户拉黑
--
-- 幂等脚本，可重复执行：
--   mysql -u root -p fenglin_blog < src/main/resources/db/schema_blacklist.sql
--
-- 说明：
--   * 关键词黑名单由管理员维护，命中时发布（文章/评论/私信）会被服务端拒绝；
--   * 用户拉黑由普通用户发起，效果双向：互相看不到对方内容、不能私信/关注；
--     任一方解除后关系立即消失。
-- ============================================================

SET NAMES utf8mb4;

-- ---------------------------- 关键词黑名单 ----------------------------
CREATE TABLE IF NOT EXISTS blog_keyword_blacklist (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    word        VARCHAR(100) NOT NULL COMMENT '违规关键词',
    status      INT         NOT NULL DEFAULT 1 COMMENT '1 启用 / 0 停用',
    created_by  BIGINT      NULL COMMENT '创建管理员 id',
    created_at  DATETIME    NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_blog_keyword_blacklist_word (word),
    KEY idx_blog_keyword_blacklist_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '关键词黑名单';

-- ---------------------------- 用户拉黑 ----------------------------
CREATE TABLE IF NOT EXISTS blog_user_blacklist (
    id              BIGINT   NOT NULL AUTO_INCREMENT,
    user_id         BIGINT   NOT NULL COMMENT '发起拉黑的用户 id',
    blocked_user_id BIGINT   NOT NULL COMMENT '被拉黑的用户 id',
    created_at      DATETIME NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_blog_user_blacklist (user_id, blocked_user_id),
    KEY idx_blog_user_blacklist_user (user_id),
    KEY idx_blog_user_blacklist_blocked (blocked_user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '用户拉黑关系';
