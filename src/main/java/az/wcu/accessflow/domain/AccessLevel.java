package az.wcu.accessflow.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

// Уровень доступа; всегда принадлежит одной системе
@Entity
@Table(name = "access_levels",
        uniqueConstraints = @UniqueConstraint(columnNames = {"system_id", "name"}))
public class AccessLevel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "system_id", nullable = false)
    private ApplicationSystem system;

    @Column(nullable = false, length = 100)
    private String name;

    protected AccessLevel() {
        // нужен JPA
    }

    public AccessLevel(ApplicationSystem system, String name) {
        this.system = system;
        this.name = name;
    }

    public Long getId() {
        return id;
    }

    public ApplicationSystem getSystem() {
        return system;
    }

    public String getName() {
        return name;
    }
}
