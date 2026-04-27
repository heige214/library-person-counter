package com.library.personcounter.task;

import com.library.personcounter.service.CountService;
import com.library.personcounter.service.PythonClientService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 定时同步任务
 * 每 5 秒从 Python 检测服务获取计数，将增量写入数据库并推送实时数据
 */
@Component
@EnableScheduling
public class CountSyncTask {

    @Autowired
    private PythonClientService pythonClientService;

    @Autowired
    private CountService countService;

    /**
     * 每隔 5 秒同步一次
     */
    @Scheduled(fixedRate = 5000)
    public void syncCount() {
        var result = pythonClientService.fetchCounts();
        if (result == null) {
            return; // Python 服务暂时不可用
        }

        int inDelta = result.inDelta();
        int outDelta = result.outDelta();
        int current = result.currentOccupancy();

        // 将增量写入数据库
        for (int i = 0; i < inDelta; i++) {
            countService.recordVisitor("IN");
        }
        for (int i = 0; i < outDelta; i++) {
            countService.recordVisitor("OUT");
        }

        // 通过 WebSocket 推送当前在馆人数
        countService.pushCurrentCount(current);

        // 检查是否超过告警阈值
        countService.checkAlert(current);
    }
}
