package com.fenglin.blog.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fenglin.blog.common.BizException;
import com.fenglin.blog.dto.BlacklistModels.BlockStateVO;
import com.fenglin.blog.dto.BlacklistModels.BlockedUserVO;
import com.fenglin.blog.dto.BlacklistModels.KeywordVO;
import com.fenglin.blog.entity.KeywordBlacklist;
import com.fenglin.blog.entity.User;
import com.fenglin.blog.entity.UserBlacklist;
import com.fenglin.blog.mapper.KeywordBlacklistMapper;
import com.fenglin.blog.mapper.UserBlacklistMapper;
import com.fenglin.blog.mapper.UserMapper;
import com.fenglin.blog.security.CurrentUser;
import com.fenglin.blog.security.CurrentUserHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 黑名单系统：关键词过滤 + 用户拉黑。
 *
 * <p>关键词由管理员维护，发布文章 / 评论 / 私信前统一走 {@link #checkContent(String...)}，
 * 命中任一启用词直接抛 400，从源头拦截违规内容。
 *
 * <p>用户拉黑是单向记录、双向生效：A 拉黑 B 后，A 与 B 在信息流、评论、私信、
 * 关注等场景互相不可见。过滤用的 id 集合由 {@link #blockedUserIds()} 一次取回，
 * 各业务 Service 用 NOT IN 拼进查询，避免逐条判断。
 */
@Service
public class BlacklistService {

    private static final int STATUS_ON = 1;

    private final KeywordBlacklistMapper keywordMapper;
    private final UserBlacklistMapper userBlacklistMapper;
    private final UserMapper userMapper;

    public BlacklistService(KeywordBlacklistMapper keywordMapper,
                            UserBlacklistMapper userBlacklistMapper,
                            UserMapper userMapper) {
        this.keywordMapper = keywordMapper;
        this.userBlacklistMapper = userBlacklistMapper;
        this.userMapper = userMapper;
    }

    /* ==================== 关键词：发布校验 ==================== */

    /**
     * 校验待发布内容，命中任一启用关键词即抛 400。
     *
     * <p>多个字段（如标题 + 摘要 + 正文）可一次传入；任一命中即拒绝整次发布。
     * 匹配用忽略大小写的 contains，关键词前后空白会被忽略。
     *
     * @param texts 待校验文本，null / 空白会被跳过
     */
    public void checkContent(String... texts) {
        List<KeywordBlacklist> words = keywordMapper.selectList(new LambdaQueryWrapper<KeywordBlacklist>()
                .eq(KeywordBlacklist::getStatus, STATUS_ON));
        if (words.isEmpty()) {
            return;
        }
        for (String text : texts) {
            if (text == null || text.isBlank()) {
                continue;
            }
            String lower = text.toLowerCase(Locale.ROOT);
            for (KeywordBlacklist word : words) {
                String kw = word.getWord() == null ? "" : word.getWord().trim().toLowerCase(Locale.ROOT);
                if (!kw.isEmpty() && lower.contains(kw)) {
                    throw BizException.badRequest("内容包含违规关键词「" + word.getWord() + "」，请修改后再发布");
                }
            }
        }
    }

    /* ==================== 关键词：管理端 CRUD ==================== */

    public List<KeywordVO> listKeywords() {
        List<KeywordBlacklist> rows = keywordMapper.selectList(
                new LambdaQueryWrapper<KeywordBlacklist>().orderByDesc(KeywordBlacklist::getId));
        List<KeywordVO> result = new ArrayList<>(rows.size());
        for (KeywordBlacklist row : rows) {
            result.add(new KeywordVO(row.getId(), row.getWord(), row.getStatus(), row.getCreatedAt()));
        }
        return result;
    }

    @Transactional
    public KeywordVO addKeyword(String word, Long adminId) {
        String normalized = word == null ? "" : word.trim();
        if (normalized.isEmpty()) {
            throw BizException.badRequest("关键词不能为空");
        }
        if (normalized.length() > 100) {
            throw BizException.badRequest("关键词不能超过 100 个字符");
        }
        if (keywordMapper.selectCount(new LambdaQueryWrapper<KeywordBlacklist>()
                .eq(KeywordBlacklist::getWord, normalized)) > 0) {
            throw BizException.badRequest("该关键词已在黑名单中");
        }
        KeywordBlacklist row = new KeywordBlacklist();
        row.setWord(normalized);
        row.setStatus(STATUS_ON);
        row.setCreatedBy(adminId);
        row.setCreatedAt(LocalDateTime.now());
        keywordMapper.insert(row);
        return new KeywordVO(row.getId(), row.getWord(), row.getStatus(), row.getCreatedAt());
    }

    @Transactional
    public void setKeywordStatus(Long keywordId, int status) {
        KeywordBlacklist row = keywordMapper.selectById(keywordId);
        if (row == null) {
            throw BizException.notFound("关键词不存在");
        }
        row.setStatus(status == STATUS_ON ? STATUS_ON : 0);
        keywordMapper.updateById(row);
    }

    @Transactional
    public void deleteKeyword(Long keywordId) {
        keywordMapper.deleteById(keywordId);
    }

    /* ==================== 用户拉黑 ==================== */

    /** 拉黑某用户：幂等，不能拉黑自己，不能重复拉黑 */
    @Transactional
    public void block(Long targetId) {
        Long myId = CurrentUserHolder.require().userId();
        if (myId.equals(targetId)) {
            throw BizException.badRequest("不能拉黑自己");
        }
        if (userMapper.selectById(targetId) == null) {
            throw BizException.notFound("用户不存在");
        }
        if (userBlacklistMapper.selectCount(new LambdaQueryWrapper<UserBlacklist>()
                .eq(UserBlacklist::getUserId, myId)
                .eq(UserBlacklist::getBlockedUserId, targetId)) > 0) {
            return;
        }
        UserBlacklist row = new UserBlacklist();
        row.setUserId(myId);
        row.setBlockedUserId(targetId);
        row.setCreatedAt(LocalDateTime.now());
        userBlacklistMapper.insert(row);
    }

    /** 解除拉黑：只删自己发起的那一条，不影响对方拉黑我的记录 */
    @Transactional
    public void unblock(Long targetId) {
        Long myId = CurrentUserHolder.require().userId();
        userBlacklistMapper.delete(new LambdaQueryWrapper<UserBlacklist>()
                .eq(UserBlacklist::getUserId, myId)
                .eq(UserBlacklist::getBlockedUserId, targetId));
    }

    /** 我与某用户的双向拉黑状态（需登录） */
    public BlockStateVO state(Long otherId) {
        return stateOf(CurrentUserHolder.require().userId(), otherId);
    }

    /**
     * 游客安全的拉黑状态：游客一律返回 false，供公开资料页复用，不会抛 401。
     */
    public BlockStateVO stateForViewer(Long otherId) {
        CurrentUser current = CurrentUserHolder.get();
        if (current == null) {
            return new BlockStateVO(false, false);
        }
        return stateOf(current.userId(), otherId);
    }

    private BlockStateVO stateOf(Long myId, Long otherId) {
        boolean byMe = userBlacklistMapper.selectCount(new LambdaQueryWrapper<UserBlacklist>()
                .eq(UserBlacklist::getUserId, myId)
                .eq(UserBlacklist::getBlockedUserId, otherId)) > 0;
        boolean byOther = userBlacklistMapper.selectCount(new LambdaQueryWrapper<UserBlacklist>()
                .eq(UserBlacklist::getUserId, otherId)
                .eq(UserBlacklist::getBlockedUserId, myId)) > 0;
        return new BlockStateVO(byMe, byOther);
    }

    /**
     * 与我存在拉黑关系的所有用户 id（含我拉黑的和拉黑我的），用于内容过滤。
     * 游客返回空集合，调用方据此跳过 NOT IN 条件。
     */
    public List<Long> blockedUserIds() {
        CurrentUser current = CurrentUserHolder.get();
        if (current == null) {
            return List.of();
        }
        Long myId = current.userId();
        Set<Long> ids = new LinkedHashSet<>();
        for (UserBlacklist row : userBlacklistMapper.selectList(new LambdaQueryWrapper<UserBlacklist>()
                .eq(UserBlacklist::getUserId, myId))) {
            ids.add(row.getBlockedUserId());
        }
        for (UserBlacklist row : userBlacklistMapper.selectList(new LambdaQueryWrapper<UserBlacklist>()
                .eq(UserBlacklist::getBlockedUserId, myId))) {
            ids.add(row.getUserId());
        }
        return new ArrayList<>(ids);
    }

    /** 我主动拉黑的用户明细，供「我的黑名单」列表展示与解除 */
    public List<BlockedUserVO> listBlockedUsers() {
        Long myId = CurrentUserHolder.require().userId();
        List<UserBlacklist> rows = userBlacklistMapper.selectList(new LambdaQueryWrapper<UserBlacklist>()
                .eq(UserBlacklist::getUserId, myId)
                .orderByDesc(UserBlacklist::getCreatedAt));
        List<BlockedUserVO> result = new ArrayList<>(rows.size());
        for (UserBlacklist row : rows) {
            User user = userMapper.selectById(row.getBlockedUserId());
            if (user == null) {
                continue;
            }
            result.add(new BlockedUserVO(
                    user.getId(), user.getUsername(), user.getNickname(), user.getAvatar(), row.getCreatedAt()));
        }
        return result;
    }
}
