package com.krev.finances.infrastructure.adapter.out.persistence;

import com.krev.finances.domain.valueobject.MovementType;
import jakarta.persistence.*;
import lombok.Data;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "movement")
@EntityListeners(AuditingEntityListener.class)
@Data
public class MovementEntity {
    @Id
    @GeneratedValue
    private Long id;

    @Column(name = "type", nullable = false)
    private MovementType type;

    @Column(name = "amount", nullable = false)
    private Long amount;

    @Column(name = "date", nullable = false)
    private LocalDate date;

    @Column(name = "description", nullable = true)
    private String description;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(nullable = false)
    private LocalDateTime lastModifiedDate;
}