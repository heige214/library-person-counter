package com.library.personcounter.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * 进出馆记录
 */
@Entity
@Table(name = "visitor_record")
public class VisitorRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 记录时间 */
    @Column(nullable = false)
    private LocalDateTime entryTime;

    /** 方向：IN（进馆）/ OUT（出馆） */
    @Column(nullable = false, length = 10)
    private String direction;

    // ========== 构造方法 ==========

    public VisitorRecord() {
    }

    // ========== Getter / Setter ==========

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDateTime getEntryTime() {
        return entryTime;
    }

    public void setEntryTime(LocalDateTime entryTime) {
        this.entryTime = entryTime;
    }

    public String getDirection() {
        return direction;
    }

    public void setDirection(String direction) {
        this.direction = direction;
    }

    // ========== equals / hashCode / toString ==========

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        VisitorRecord that = (VisitorRecord) o;
        return id != null && id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

    @Override
    public String toString() {
        return "VisitorRecord{" +
                "id=" + id +
                ", entryTime=" + entryTime +
                ", direction='" + direction + '\'' +
                '}';
    }
}
