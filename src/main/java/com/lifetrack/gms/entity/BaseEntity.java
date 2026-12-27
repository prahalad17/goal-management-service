package com.lifetrack.gms.entity;

import com.lifetrack.gms.enums.RecordStatus;

import jakarta.persistence.*;
import lombok.Getter;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.UUID;

@Getter
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Version
    @Column(nullable = false)
    private Long version;

    @Column(nullable = false, updatable = false)
    @CreatedDate
    private Instant createdAt;

    @Column(nullable = false)
    @LastModifiedDate
    private Instant updatedAt;

    @CreatedBy
    @Column(length = 255)
    private String createdBy;

    @LastModifiedBy
    @Column(length = 255)
    private String updatedBy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RecordStatus recordStatus = RecordStatus.ACTIVE;

    /* -------- lifecycle methods -------- */

    public void deactivate() {
        this.recordStatus = RecordStatus.INACTIVE;
    }

    public void activate() {
        this.recordStatus = RecordStatus.ACTIVE;
    }

    public boolean isActive() {
        return this.recordStatus == RecordStatus.ACTIVE;
    }

}
