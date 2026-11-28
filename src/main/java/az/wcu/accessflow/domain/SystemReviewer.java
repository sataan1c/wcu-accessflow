package az.wcu.accessflow.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

// Назначение согласующего на систему (пара уникальна)
@Entity
@Table(name = "system_reviewers",
        uniqueConstraints = @UniqueConstraint(columnNames = {"system_id", "reviewer_id"}))
public class SystemReviewer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "system_id", nullable = false)
    private ApplicationSystem system;

    @ManyToOne(optional = false)
    @JoinColumn(name = "reviewer_id", nullable = false)
    private User reviewer;

    protected SystemReviewer() {
        // нужен JPA
    }

    public SystemReviewer(ApplicationSystem system, User reviewer) {
        this.system = system;
        this.reviewer = reviewer;
    }

    public Long getId() {
        return id;
    }

    public ApplicationSystem getSystem() {
        return system;
    }

    public User getReviewer() {
        return reviewer;
    }
}
