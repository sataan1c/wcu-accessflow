package az.wcu.accessflow.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.LocalDateTime;

// Заявка на доступ. Системы здесь нет: она берётся из уровня
@Entity
@Table(name = "access_requests")
public class AccessRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "author_id", nullable = false)
    private User author;

    @ManyToOne(optional = false)
    @JoinColumn(name = "level_id", nullable = false)
    private AccessLevel level;

    @Column(nullable = false, length = 1000)
    private String justification;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RequestStatus status;

    @Column(name = "decision_reason", length = 500)
    private String decisionReason;

    @ManyToOne
    @JoinColumn(name = "decided_by_id")
    private User decidedBy;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected AccessRequest() {
        // нужен JPA
    }

    // Новая заявка всегда начинается как черновик
    public AccessRequest(User author, AccessLevel level, String justification, LocalDate endDate) {
        this.author = author;
        this.level = level;
        this.justification = justification;
        this.endDate = endDate;
        this.status = RequestStatus.DRAFT;
        this.createdAt = LocalDateTime.now();
    }

    public void edit(AccessLevel level, String justification, LocalDate endDate) {
        this.level = level;
        this.justification = justification;
        this.endDate = endDate;
    }

    public void markSubmitted() {
        this.status = RequestStatus.SUBMITTED;
    }

    public void markCancelled() {
        this.status = RequestStatus.CANCELLED;
    }

    public void markApproved(User reviewer) {
        this.status = RequestStatus.APPROVED;
        this.decidedBy = reviewer;
    }

    public void markRejected(User reviewer, String reason) {
        this.status = RequestStatus.REJECTED;
        this.decidedBy = reviewer;
        this.decisionReason = reason;
    }

    public boolean isDraft() {
        return status == RequestStatus.DRAFT;
    }

    public boolean isSubmitted() {
        return status == RequestStatus.SUBMITTED;
    }

    public ApplicationSystem getSystem() {
        return level.getSystem();
    }

    public Long getId() {
        return id;
    }

    public User getAuthor() {
        return author;
    }

    public AccessLevel getLevel() {
        return level;
    }

    public String getJustification() {
        return justification;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public RequestStatus getStatus() {
        return status;
    }

    public String getDecisionReason() {
        return decisionReason;
    }

    public User getDecidedBy() {
        return decidedBy;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
