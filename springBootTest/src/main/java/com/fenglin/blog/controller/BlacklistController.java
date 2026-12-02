package com.fenglin.blog.controller;

import com.fenglin.blog.common.R;
import com.fenglin.blog.dto.BlacklistModels.BlockStateVO;
import com.fenglin.blog.dto.BlacklistModels.BlockedUserVO;
import com.fenglin.blog.security.RequireAuth;
import com.fenglin.blog.service.BlacklistService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** 用户拉黑：需要登录。拉黑双向生效，解除只删自己发起的那一条。 */
@RestController
@RequestMapping("/api/blacklist")
@RequireAuth
public class BlacklistController {

    private final BlacklistService blacklistService;

    public BlacklistController(BlacklistService blacklistService) {
        this.blacklistService = blacklistService;
    }

    /** 我的黑名单：我主动拉黑的用户 */
    @GetMapping("/users")
    public R<List<BlockedUserVO>> list() {
        return R.ok(blacklistService.listBlockedUsers());
    }

    /** 我与某用户的拉黑状态（进入对方主页 / 私信页时判断是否已拉黑） */
    @GetMapping("/users/{userId}/status")
    public R<BlockStateVO> status(@PathVariable Long userId) {
        return R.ok(blacklistService.state(userId));
    }

    /** 拉黑某用户（幂等） */
    @PostMapping("/users/{userId}")
    public R<Map<String, Object>> block(@PathVariable Long userId) {
        blacklistService.block(userId);
        return R.ok("已拉黑，双方将无法查看对方内容或私信", Map.of("userId", userId, "blocked", true));
    }

    /** 解除拉黑 */
    @DeleteMapping("/users/{userId}")
    public R<Map<String, Object>> unblock(@PathVariable Long userId) {
        blacklistService.unblock(userId);
        return R.ok("已解除拉黑", Map.of("userId", userId, "blocked", false));
    }
}
