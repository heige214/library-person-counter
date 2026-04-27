package com.library.personcounter.repository;

import com.library.personcounter.entity.VisitorRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 进出馆记录数据访问层
 */
public interface VisitorRecordRepository extends JpaRepository<VisitorRecord, Long> {

    /** 统计某段时间内某方向的记录数 */
    @Query("SELECT COUNT(v) FROM VisitorRecord v WHERE v.direction = :direction AND v.entryTime BETWEEN :start AND :end")
    long countByDirectionAndTimeBetween(
            @Param("direction") String direction,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end
    );

    /** 查询某天所有进出记录（按时间升序） */
    @Query("SELECT v FROM VisitorRecord v WHERE v.entryTime BETWEEN :start AND :end ORDER BY v.entryTime ASC")
    List<VisitorRecord> findByDateBetween(
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end
    );

    /** 分页查询某天的进出记录（按时间升序） */
    @Query("SELECT v FROM VisitorRecord v WHERE v.entryTime BETWEEN :start AND :end ORDER BY v.entryTime ASC")
    Page<VisitorRecord> findByDateBetween(
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end,
            Pageable pageable
    );

    /** 按小时统计某天某方向的进出人数 */
    @Query("SELECT HOUR(v.entryTime) as hour, COUNT(v) as cnt " +
           "FROM VisitorRecord v " +
           "WHERE v.direction = :direction AND v.entryTime BETWEEN :start AND :end " +
           "GROUP BY HOUR(v.entryTime) " +
           "ORDER BY HOUR(v.entryTime)")
    List<Object[]> hourlyStatsByDirection(
            @Param("direction") String direction,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end
    );
}
