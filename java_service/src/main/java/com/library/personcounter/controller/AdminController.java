package com.library.personcounter.controller;

import com.library.personcounter.entity.AdminUser;
import com.library.personcounter.entity.AlertLog;
import com.library.personcounter.entity.VisitorRecord;
import com.library.personcounter.repository.AdminUserRepository;
import com.library.personcounter.service.CountService;
import com.library.personcounter.service.CountService.DashboardVO;
import com.library.personcounter.service.CountService.HourlyStat;
import com.library.personcounter.service.PythonClientService;
import com.library.personcounter.util.PasswordUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import org.springframework.data.domain.Page;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 管理员接口（需要登录）
 *
 * 认证方式：Session
 *   - 登录成功后用户名存入 session.setAttribute("admin_user", username)
 *   - 后续请求由 AuthFilter 检查 session 状态
 *   - 前端需要携带 Cookie（JSESSIONID）
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    @Autowired
    private AdminUserRepository adminUserRepository;

    @Autowired
    private CountService countService;

    @Autowired
    private PythonClientService pythonClientService;

    // ==============================================================
    //  登录 / 退出 / 状态检查
    // ==============================================================

    /**
     * 管理员登录
     * POST /api/admin/login
     * Body: {"username": "admin", "password": "admin123"}
     */
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> body,
                                   HttpServletRequest request) {
        String username = body.get("username");
        String password = body.get("password");

        if (username == null || password == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "用户名和密码不能为空"));
        }

        var optUser = adminUserRepository.findByUsername(username);
        if (optUser.isEmpty()) {
            return ResponseEntity.status(401).body(Map.of("error", "用户名或密码错误"));
        }

        AdminUser admin = optUser.get();
        if (!PasswordUtil.matches(password, admin.getPassword())) {
            return ResponseEntity.status(401).body(Map.of("error", "用户名或密码错误"));
        }

        // 登录成功：将用户名存入 Session
        HttpSession session = request.getSession(true);
        session.setAttribute("admin_user", username);
        session.setMaxInactiveInterval(3600); // Session 过期时间：1 小时

        return ResponseEntity.ok(Map.of(
                "message", "登录成功",
                "username", username
        ));
    }

    /**
     * 退出登录
     * POST /api/admin/logout
     */
    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return ResponseEntity.ok(Map.of("message", "已退出登录"));
    }

    /**
     * 检查当前登录状态
     * GET /api/admin/check
     */
    @GetMapping("/check")
    public ResponseEntity<?> checkLogin(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute("admin_user") != null) {
            return ResponseEntity.ok(Map.of(
                    "authenticated", true,
                    "username", session.getAttribute("admin_user")
            ));
        }
        return ResponseEntity.status(401).body(Map.of("authenticated", false));
    }

    // ==============================================================
    //  仪表盘
    // ==============================================================

    /**
     * 仪表盘数据
     * GET /api/admin/dashboard
     */
    @GetMapping("/dashboard")
    public DashboardVO getDashboard() {
        return countService.getDashboard();
    }

    // ==============================================================
    //  历史查询
    // ==============================================================

    /**
     * 查询某天的详细进出记录（分页）
     * GET /api/admin/records?date=2026-04-24&page=0&size=15
     */
    @GetMapping("/records")
    public Page<VisitorRecord> getRecords(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size) {
        return countService.getRecordsByDatePaged(date, page, size);
    }

    /**
     * 查询某天的小时级进出统计
     * GET /api/admin/hourly-stats?date=2026-04-24
     */
    @GetMapping("/hourly-stats")
    public List<HourlyStat> getHourlyStats(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return countService.getHourlyStats(date);
    }

    // ==============================================================
    //  检测控制（转发到 Python 服务）
    // ==============================================================

    /**
     * 控制视频检测任务
     * POST /api/admin/control
     * Body: {"action": "start" | "stop" | "resume"}
     */
    @PostMapping("/control")
    public ResponseEntity<?> control(@RequestBody Map<String, String> body) {
        String action = body.get("action");
        if (action == null || action.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "缺少 action 参数"));
        }

        boolean success = pythonClientService.sendControl(action);
        if (success) {
            return ResponseEntity.ok(Map.of("status", "success", "action", action));
        } else {
            return ResponseEntity.status(502).body(Map.of(
                    "error", "Python 服务不可用或操作失败"
            ));
        }
    }

    // ==============================================================
    //  告警设置
    // ==============================================================

    /**
     * 设置人数上限
     * POST /api/admin/alert-config
     * Body: {"maxCapacity": 200}
     */
    @PostMapping("/alert-config")
    public ResponseEntity<?> setAlertConfig(@RequestBody Map<String, Integer> body) {
        Integer maxCapacity = body.get("maxCapacity");
        if (maxCapacity == null || maxCapacity <= 0) {
            return ResponseEntity.badRequest().body(Map.of("error", "maxCapacity 必须大于 0"));
        }
        countService.setMaxCapacity(maxCapacity);
        return ResponseEntity.ok(Map.of(
                "message", "告警上限已设置",
                "maxCapacity", maxCapacity
        ));
    }

    /**
     * 获取当前告警配置
     * GET /api/admin/alert-config
     */
    @GetMapping("/alert-config")
    public Map<String, Object> getAlertConfig() {
        Map<String, Object> result = new HashMap<>();
        result.put("maxCapacity", countService.getMaxCapacity());
        return result;
    }

    /**
     * 获取告警日志列表
     * GET /api/admin/alerts
     */
    @GetMapping("/alerts")
    public List<AlertLog> getAlerts() {
        return countService.getAlerts();
    }

    // ==============================================================
    //  Python 服务状态
    // ==============================================================

    /**
     * 检查 Python 服务状态
     * GET /api/admin/python-status
     */
    @GetMapping("/python-status")
    public Map<String, Object> getPythonStatus() {
        Map<String, Object> result = new HashMap<>();
        result.put("online", pythonClientService.isOnline());
        return result;
    }
}
