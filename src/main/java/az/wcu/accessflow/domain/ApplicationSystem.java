package az.wcu.accessflow.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;

// Система, к которой можно запросить доступ
@Entity
@Table(name = "application_systems")
public class ApplicationSystem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(length = 500)
    private String description;

    @Column(nullable = false)
    private boolean archived;

    // Только для чтения: уровни и согласующие этой системы
    @OneToMany(mappedBy = "system")
    @OrderBy("name")
    private List<AccessLevel> levels = new ArrayList<>();

    @OneToMany(mappedBy = "system")
    private List<SystemReviewer> reviewers = new ArrayList<>();

    protected ApplicationSystem() {
        // нужен JPA
    }

    public ApplicationSystem(String name, String description) {
        this.name = name;
        this.description = description;
    }

    public void rename(String name, String description) {
        this.name = name;
        this.description = description;
    }

    public void setArchived(boolean archived) {
        this.archived = archived;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public boolean isArchived() {
        return archived;
    }

    public List<AccessLevel> getLevels() {
        return levels;
    }

    public List<SystemReviewer> getReviewers() {
        return reviewers;
    }
}
