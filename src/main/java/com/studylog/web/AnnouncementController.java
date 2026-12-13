package com.studylog.web;

import com.studylog.model.Announcement;
import com.studylog.model.User;
import com.studylog.repo.AnnouncementRepository;
import com.studylog.repo.UserRepository;
import com.studylog.sec.Tokens;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 站内公告：所有人可读，仅管理员可发布 / 删除。
 * 取代原来按版本号写死的「更新日志」，设置面板「查看日志」弹窗展示的就是这里的数据。
 */
@RestController
@RequestMapping("/api/announcements")
public class AnnouncementController {

    /** 单条内容最长字数。 */
    private static final int MAX_LEN = 1000;

    private final AnnouncementRepository announcements;
    private final UserRepository users;
    private final Tokens tokens;

    public AnnouncementController(AnnouncementRepository announcements, UserRepository users, Tokens tokens) {
        this.announcements = announcements;
        this.users = users;
        this.tokens = tokens;
    }

    /** 公开接口：未登录也能看公告。 */
    @GetMapping
    Map<String, Object> list() {
        List<Map<String, Object>> items = new ArrayList<>();
        for (Announcement a : announcements.findTop200ByOrderByIdDesc()) {
            items.add(view(a));
        }
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("ok", true);
        r.put("items", items);
        return r;
    }

    @PostMapping
    Map<String, Object> add(HttpServletRequest req, @RequestBody Map<String, String> body) {
        String me = requireAdmin(req);
        String content = clean(body.get("content"));
        if (content.isEmpty()) throw new BizException(HttpStatus.BAD_REQUEST, "公告内容不能为空");
        if (content.length() > MAX_LEN) throw new BizException(HttpStatus.BAD_REQUEST, "公告最多 " + MAX_LEN + " 字");
        Announcement a = new Announcement();
        a.setContent(content);
        a.setAuthor(me);
        a.setCreatedAt(OffsetDateTime.now());
        announcements.save(a);
        return Map.of("ok", true, "item", view(a));
    }

    @DeleteMapping("/{id}")
    Map<String, Object> delete(HttpServletRequest req, @PathVariable Long id) {
        requireAdmin(req);
        Announcement a = announcements.findById(id)
                .orElseThrow(() -> new BizException(HttpStatus.NOT_FOUND, "公告不存在"));
        announcements.delete(a);
        return Map.of("ok", true, "message", "已删除");
    }

    private Map<String, Object> view(Announcement a) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("id", a.getId());
        r.put("content", a.getContent());
        r.put("author", a.getAuthor());
        r.put("created_at", a.getCreatedAt());
        return r;
    }

    private static String clean(String s) {
        return s == null ? "" : s.trim();
    }

    private String requireAdmin(HttpServletRequest req) {
        String u = tokens.currentUser(req);
        if (u == null) throw new BizException(HttpStatus.UNAUTHORIZED, "未登录");
        boolean admin = users.findByUsername(u).map(User::isAdmin).orElse(false);
        if (!admin) throw new BizException(HttpStatus.FORBIDDEN, "仅管理员可操作");
        return u;
    }
}
