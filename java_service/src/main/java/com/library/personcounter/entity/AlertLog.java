package com.library.personcounter.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * 告警日志
 */
@Entity
@Table(name = "alert_log")
public class AlertLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 告警信息 */
    @Column(nullable = false, length = 500)
    private String message;

    /** 告警时间 */
    @Column(nullable = false)
    private LocalDateTime createdAt;

    /** 是否已处理 */
    @Column(nullable = false)
    private Boolean resolved = false;

    // ========== 构造方法 ==========

    public AlertLog() {
    }

    // ========== Getter / Setter ==========

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public Boolean getResolved() {
        return resolved;
    }

    public void setResolved(Boolean resolved) {
        this.resolved = resolved;
    }

    // ========== equals / hashCode / toString ==========

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        AlertLog alertLog = (AlertLog) o;
        return id != null && id.equals(alertLog.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

    @Override
    public String toString() {
        return "AlertLog{" +
                "id=" + id +
                ", message='" + message + '\'' +
                ", createdAt=" + createdAt +
                ", resolved=" + resolved +
                '}';
    }
}
