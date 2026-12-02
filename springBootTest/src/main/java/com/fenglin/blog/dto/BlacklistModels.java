package com.fenglin.blog.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/** 黑名单系统相关的数据模型：关键词维护 + 用户拉黑 */
public final class BlacklistModels {

    private BlacklistModels() {
    }

    /** 新增关键词请求 */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record KeywordRequest(
            @NotBlank(message = "请输入关键词")
            @Size(max = 100, message = "关键词不能超过 100 个字符") String word) {
    }

    /** 关键词展示项 */
    public record KeywordVO(
            Long id,
            String word,
            Integer status,
            LocalDateTime createdAt) {
    }

    /** 被拉黑用户展示项（我的黑名单列表用） */
    public record BlockedUserVO(
            Long userId,
            String username,
            String nickname,
            String avatar,
            LocalDateTime blockedAt) {
    }

    /**
     * 我与某用户的拉黑状态。
     *
     * <p>{@code blockedByMe}：我拉黑了对方；{@code blockedMe}：对方拉黑了我。
     * 任一方为 true 即视为「互相不可见」，前端据此切换拉黑/解除按钮。
     */
    public record BlockStateVO(boolean blockedByMe, boolean blockedMe) {
    }
}
