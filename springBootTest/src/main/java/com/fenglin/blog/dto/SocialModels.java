package com.fenglin.blog.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/** 社交能力：资料、关注、私信相关的数据模型 */
public final class SocialModels {

    private SocialModels() {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ProfileUpdateRequest(
            @Size(max = 50, message = "昵称不能超过 50 个字符") String nickname,
            @Size(max = 500, message = "头像标识不能超过 500 个字符") String avatar,
            @Size(max = 140, message = "个性签名不能超过 140 个字符") String signature,
            @Size(max = 16, message = "阵营标识非法") String faction) {
    }

    /** 用户公开资料（不含邮箱等敏感字段） */
    public record UserProfileVO(
            Long id,
            String username,
            String nickname,
            String avatar,
            String signature,
            String faction,
            LocalDateTime createdAt,
            Long postCount,
            Long followerCount,
            Long followingCount,
            Boolean followed,
            Boolean self,
            Boolean mutual,
            int exp,
            int level,
            String title,
            /** 账号已被管理员封禁（status != 1）；前台据此显示灰态、隐藏关注与举报入口 */
            Boolean banned,
            /** 角色 USER / ADMIN：被升级后前台刷新即可看到后台入口，不必重新登录 */
            String role,
            /** 当前用户是否拉黑了 TA */
            Boolean blockedByMe,
            /** TA 是否拉黑了当前用户 */
            Boolean blockedMe) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record MessageSendRequest(
            @Size(max = 1000, message = "消息不能超过 1000 个字符") @NotBlank(message = "请输入消息内容") String content,
            /** 被引用的消息 id，可为空。必须属于当前会话，否则按非法参数拒绝 */
            Long quoteId) {
    }

    /**
     * 私信消息。
     *
     * <p>quote* 三个字段仅在 {@code quoteId != null} 时有值：
     * 引用关系只存 id，原文在读取时实时查出，因此原消息内容变更后展示会自动同步。
     */
    public record MessageVO(
            Long id,
            Long senderId,
            Long receiverId,
            String content,
            Integer readFlag,
            LocalDateTime createdAt,
            Long quoteId,
            String quoteSenderName,
            String quoteContent,
            Integer recalled) {
    }

    /**
     * 私信发送权限：非互相关注时，发送方累计最多发 {@code limit} 条。
     * canSend=false 时 reason 给出前端要展示的提示文案。
     */
    public record ChatPermissionVO(
            boolean canSend,
            boolean mutual,
            int sentCount,
            int limit,
            String reason) {
    }

    /** 会话列表项：与某个用户的最近一条消息 + 未读条数 */
    public record ConversationVO(
            Long peerId,
            String peerName,
            String peerAvatar,
            String peerFaction,
            String lastMessage,
            LocalDateTime lastAt,
            Long unreadCount) {
    }

    /** 通知列表项：谁对「我的文章/评论」做了什么 */
    public record NotificationVO(
            Long id,
            String type,
            Long actorId,
            String actorName,
            String actorAvatar,
            String actorFaction,
            Long postId,
            String postTitle,
            String postSlug,
            Long commentId,
            String content,
            Integer readFlag,
            LocalDateTime createdAt) {
    }
}
