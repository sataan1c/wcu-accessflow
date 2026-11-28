package az.wcu.accessflow.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.LocalDateTime;

// Выданный доступ: на одну заявку не больше одного
@Entity
@Table(name = "access_grants")
public class AccessGrant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "request_id", nullable = false, unique = true)
    private AccessRequest request;

    @Column(name = "granted_at", nullable = false)
    private LocalDateTime grantedAt;

    @Column(name = "expires_on", nullable = false)
    private LocalDate expiresOn;

    @Column(name = "suspended_at")
    private LocalDateTime suspendedAt;

    @ManyToOne
    @JoinColumn(name = "suspended_by_id")
    private User suspendedBy;

    @Column(name = "suspend_reason", length = 500)
    private String suspendReason;

    protected AccessGrant() {
        // нужен JPA
    }

    public AccessGrant(AccessRequest request) {
        this.request = request;
        this.grantedAt = LocalDateTime.now();
        this.expiresOn = request.getEndDate();
    }

    public void suspend(User admin, String reason) {
        this.suspendedAt = LocalDateTime.now();
        this.suspendedBy = admin;
        this.suspendReason = reason;
    }

    // Истечение срока считается по дате, без таймеров
    public GrantState getState() {
        if (suspendedAt != null) {
            return GrantState.SUSPENDED;
        }
        if (expiresOn.isBefore(LocalDate.now())) {
            return GrantState.EXPIRED;
        }
        return GrantState.ACTIVE;
    }

    public Long getId() {
        return id;
    }

    public AccessRequest getRequest() {
        return request;
    }

    public LocalDateTime getGrantedAt() {
        return grantedAt;
    }

    public LocalDate getExpiresOn() {
        return expiresOn;
    }

    public LocalDateTime getSuspendedAt() {
        return suspendedAt;
    }

    public User getSuspendedBy() {
        return suspendedBy;
    }

    public String getSuspendReason() {
        return suspendReason;
    }
}
