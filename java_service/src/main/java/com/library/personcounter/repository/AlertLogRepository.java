package com.library.personcounter.repository;

import com.library.personcounter.entity.AlertLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * 告警日志数据访问层
 */
public interface AlertLogRepository extends JpaRepository<AlertLog, Long> {

    /** 按时间倒序获取告警列表 */
    List<AlertLog> findAllByOrderByCreatedAtDesc();

    /** 获取未处理的告警 */
    List<AlertLog> findByResolvedFalseOrderByCreatedAtDesc();
}
