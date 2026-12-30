package com.krev.finances.infrastructure.adapter.out.persistence;

import com.krev.finances.application.event.MovementConfirmatedRequestedEvent;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "movement_confirmation_outbox",
        indexes = @Index(
                name = "idx_movement_confirmation_outbox_pending",
                columnList = "published_at, id"
        )
)
@EntityListeners(AuditingEntityListener.class)
@Data
@NoArgsConstructor
public class MovementConfirmationOutboxEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "movement_id", nullable = false, unique = true)
    private String movementId;

    @Column(name = "movement_type", nullable = false)
    private String movementType;

    @Column(nullable = false)
    private Long amount;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    public MovementConfirmationOutboxEntity(
            MovementConfirmatedRequestedEvent event,
            String movementId
    ) {
        this.movementId = movementId;
        this.movementType = event.movementType();
        this.amount = event.amount();
        this.userId = event.userId();
    }

    @PrePersist
    void setCreatedAt() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    public MovementConfirmatedRequestedEvent toEvent() {
        return new MovementConfirmatedRequestedEvent(movementType, amount, userId);
    }
}
