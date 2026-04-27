package com.library.personcounter.service;

import com.library.personcounter.entity.AlertLog;
import com.library.personcounter.entity.VisitorRecord;
import com.library.personcounter.repository.AlertLogRepository;
import com.library.personcounter.repository.VisitorRecordRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 核心业务逻辑：计数、仪表盘、告警
 */
@Service
public class CountService {

    @Autowired
    private VisitorRecordRepository visitorRecordRepository;

    @Autowired
    private AlertLogRepository alertLogRepository;

    @Autowired
    private PythonClientService pythonClientService;

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    /** 告警人数上限（默认 100 人） */
    private int maxCapacity = 100;

    // ==============================================================
    //  记录进出
    // ==============================================================

    /**
     * 记录一条进出记录
     */
    public void recordVisitor(String direction) {
        VisitorRecord record = new VisitorRecord();
        record.setEntryTime(LocalDateTime.now());
        record.setDirection(direction);
        visitorRecordRepository.save(record);
    }

    // ==============================================================
    //  实时推送
    // ==============================================================

    /**
     * 通过 WebSocket 推送当前在馆人数到前端
     */
    public void pushCurrentCount(int count) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("current", count);
        payload.put("timestamp", LocalDateTime.now().toString());
        messagingTemplate.convertAndSend("/topic/count", payload);
    }

    /**
     * 推送告警通知
     */
    public void pushAlert(String message) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("type", "alert");
        payload.put("message", message);
        payload.put("timestamp", LocalDateTime.now().toString());
        messagingTemplate.convertAndSend("/topic/alert", payload);
    }

    // ==============================================================
    //  告警管理
    // ==============================================================

    /**
     * 检查是否超限，超限则记录告警并推送
     */
    public void checkAlert(int currentCount) {
        if (currentCount > maxCapacity) {
            // 检查是否存在未处理的同类告警，避免重复
            List<AlertLog> unresolved = alertLogRepository.findByResolvedFalseOrderByCreatedAtDesc();
            boolean hasUnresolved = unresolved.stream()
                    .anyMatch(a -> a.getMessage().contains("超过告警上限"));

            if (!hasUnresolved) {
                AlertLog log = new AlertLog();
                log.setMessage(String.format("当前在馆人数 %d 人，超过告警上限 %d 人", currentCount, maxCapacity));
                log.setCreatedAt(LocalDateTime.now());
                log.setResolved(false);
                alertLogRepository.save(log);

                pushAlert(log.getMessage());
            }
        }
    }

    /**
     * 设置人数上限
     */
    public void setMaxCapacity(int max) {
        this.maxCapacity = max;
    }

    /**
     * 获取人数上限
     */
    public int getMaxCapacity() {
        return maxCapacity;
    }

    /**
     * 获取告警列表
     */
    public List<AlertLog> getAlerts() {
        return alertLogRepository.findAllByOrderByCreatedAtDesc();
    }

    // ==============================================================
    //  仪表盘数据
    // ==============================================================

    /**
     * 获取仪表盘数据
     */
    public DashboardVO getDashboard() {
        LocalDate today = LocalDate.now();
        LocalDateTime dayStart = today.atStartOfDay();
        LocalDateTime dayEnd = today.atTime(LocalTime.MAX);

        long todayIn = visitorRecordRepository.countByDirectionAndTimeBetween("IN", dayStart, dayEnd);
        long todayOut = visitorRecordRepository.countByDirectionAndTimeBetween("OUT", dayStart, dayEnd);
        int currentCount = pythonClientService.getCurrentOccupancy();

        List<HourlyStat> hourlyStats = getHourlyStats(today);

        DashboardVO vo = new DashboardVO();
        vo.setCurrentCount(currentCount);
        vo.setTodayIn(todayIn);
        vo.setTodayOut(todayOut);
        vo.setHourlyStats(hourlyStats);
        return vo;
    }

    /**
     * 获取某天的小时级进出统计
     */
    public List<HourlyStat> getHourlyStats(LocalDate date) {
        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = date.atTime(LocalTime.MAX);

        // 分组查询进馆（IN）按小时统计
        List<Object[]> inStats = visitorRecordRepository
                .hourlyStatsByDirection("IN", start, end);

        // 分组查询出馆（OUT）按小时统计
        List<Object[]> outStats = visitorRecordRepository
                .hourlyStatsByDirection("OUT", start, end);

        // 将结果转为 Map<hour, count>
        Map<Integer, Long> inMap = new HashMap<>();
        for (Object[] row : inStats) {
            inMap.put(((Number) row[0]).intValue(), ((Number) row[1]).longValue());
        }

        Map<Integer, Long> outMap = new HashMap<>();
        for (Object[] row : outStats) {
            outMap.put(((Number) row[0]).intValue(), ((Number) row[1]).longValue());
        }

        // 构造 0~23 小时的完整数据
        List<HourlyStat> result = new ArrayList<>();
        for (int h = 0; h < 24; h++) {
            HourlyStat stat = new HourlyStat();
            stat.setHour(h);
            stat.setInCount(inMap.getOrDefault(h, 0L));
            stat.setOutCount(outMap.getOrDefault(h, 0L));
            result.add(stat);
        }
        return result;
    }

    /**
     * 获取某天的详细进出记录（不分页）
     */
    public List<VisitorRecord> getRecordsByDate(LocalDate date) {
        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = date.atTime(LocalTime.MAX);
        return visitorRecordRepository.findByDateBetween(start, end);
    }

    /**
     * 分页获取某天的详细进出记录
     */
    public Page<VisitorRecord> getRecordsByDatePaged(LocalDate date, int page, int size) {
        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = date.atTime(LocalTime.MAX);
        Pageable pageable = PageRequest.of(page, size);
        return visitorRecordRepository.findByDateBetween(start, end, pageable);
    }

    // ==============================================================
    //  内部 VO 类
    // ==============================================================

    /**
     * 仪表盘视图对象
     */
    public static class DashboardVO {
        private int currentCount;
        private long todayIn;
        private long todayOut;
        private List<HourlyStat> hourlyStats;

        public int getCurrentCount() { return currentCount; }
        public void setCurrentCount(int currentCount) { this.currentCount = currentCount; }
        public long getTodayIn() { return todayIn; }
        public void setTodayIn(long todayIn) { this.todayIn = todayIn; }
        public long getTodayOut() { return todayOut; }
        public void setTodayOut(long todayOut) { this.todayOut = todayOut; }
        public List<HourlyStat> getHourlyStats() { return hourlyStats; }
        public void setHourlyStats(List<HourlyStat> hourlyStats) { this.hourlyStats = hourlyStats; }
    }

    /**
     * 小时级统计数据
     */
    public static class HourlyStat {
        private int hour;
        private long inCount;
        private long outCount;

        public int getHour() { return hour; }
        public void setHour(int hour) { this.hour = hour; }
        public long getInCount() { return inCount; }
        public void setInCount(long inCount) { this.inCount = inCount; }
        public long getOutCount() { return outCount; }
        public void setOutCount(long outCount) { this.outCount = outCount; }
    }
}
