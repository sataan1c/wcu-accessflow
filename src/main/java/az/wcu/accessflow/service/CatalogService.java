package az.wcu.accessflow.service;

import az.wcu.accessflow.domain.AccessLevel;
import az.wcu.accessflow.domain.ApplicationSystem;
import az.wcu.accessflow.domain.Role;
import az.wcu.accessflow.domain.SystemReviewer;
import az.wcu.accessflow.domain.User;
import az.wcu.accessflow.repository.AccessLevelRepository;
import az.wcu.accessflow.repository.AccessRequestRepository;
import az.wcu.accessflow.repository.ApplicationSystemRepository;
import az.wcu.accessflow.repository.SystemReviewerRepository;
import az.wcu.accessflow.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

// Каталог: системы, уровни доступа и согласующие
@Service
public class CatalogService {

    private final ApplicationSystemRepository systems;
    private final AccessLevelRepository levels;
    private final SystemReviewerRepository reviewers;
    private final AccessRequestRepository requests;
    private final UserRepository users;

    public CatalogService(ApplicationSystemRepository systems,
                          AccessLevelRepository levels,
                          SystemReviewerRepository reviewers,
                          AccessRequestRepository requests,
                          UserRepository users) {
        this.systems = systems;
        this.levels = levels;
        this.reviewers = reviewers;
        this.requests = requests;
        this.users = users;
    }

    public List<ApplicationSystem> activeSystems() {
        return systems.findByArchivedFalseOrderByNameAsc();
    }

    public List<ApplicationSystem> allSystems() {
        return systems.findAllByOrderByNameAsc();
    }

    public ApplicationSystem getSystem(Long id) {
        return systems.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    public AccessLevel getLevel(Long id) {
        return levels.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @Transactional
    public ApplicationSystem createSystem(String name, String description) {
        String cleanName = requireName(name, "System name");
        if (systems.existsByNameIgnoreCase(cleanName)) {
            throw new RuleViolationException("A system with this name already exists");
        }
        return systems.save(new ApplicationSystem(cleanName, clean(description)));
    }

    @Transactional
    public void updateSystem(Long id, String name, String description) {
        ApplicationSystem system = getSystem(id);
        String cleanName = requireName(name, "System name");
        boolean nameChanged = !system.getName().equalsIgnoreCase(cleanName);
        if (nameChanged && systems.existsByNameIgnoreCase(cleanName)) {
            throw new RuleViolationException("A system with this name already exists");
        }
        system.rename(cleanName, clean(description));
    }

    @Transactional
    public void setArchived(Long id, boolean archived) {
        getSystem(id).setArchived(archived);
    }

    // Систему с заявками удалять нельзя, только архивировать
    @Transactional
    public void deleteSystem(Long id) {
        ApplicationSystem system = getSystem(id);
        if (requests.countBySystem(system) > 0) {
            throw new RuleViolationException("This system has requests. Archive it instead of deleting.");
        }
        reviewers.deleteAll(system.getReviewers());
        levels.deleteAll(system.getLevels());
        systems.delete(system);
    }

    @Transactional
    public void addLevel(Long systemId, String name) {
        ApplicationSystem system = getSystem(systemId);
        String cleanName = requireName(name, "Level name");
        if (levels.existsBySystemAndNameIgnoreCase(system, cleanName)) {
            throw new RuleViolationException("This system already has a level with this name");
        }
        levels.save(new AccessLevel(system, cleanName));
    }

    // Возвращает id системы, чтобы вернуться на её страницу
    @Transactional
    public Long deleteLevel(Long levelId) {
        AccessLevel level = getLevel(levelId);
        if (requests.countByLevel(level) > 0) {
            throw new RuleViolationException("This level is used in requests and cannot be deleted");
        }
        Long systemId = level.getSystem().getId();
        levels.delete(level);
        return systemId;
    }

    @Transactional
    public void addReviewer(Long systemId, Long userId) {
        ApplicationSystem system = getSystem(systemId);
        User user = users.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (user.getRole() != Role.REVIEWER) {
            throw new RuleViolationException("Only users with the reviewer role can be assigned");
        }
        if (reviewers.existsBySystemAndReviewer(system, user)) {
            throw new RuleViolationException("This reviewer is already assigned to the system");
        }
        reviewers.save(new SystemReviewer(system, user));
    }

    @Transactional
    public Long removeReviewer(Long assignmentId) {
        SystemReviewer assignment = reviewers.findById(assignmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        Long systemId = assignment.getSystem().getId();
        reviewers.delete(assignment);
        return systemId;
    }

    private String requireName(String value, String field) {
        String text = clean(value);
        if (text == null) {
            throw new RuleViolationException(field + " is required");
        }
        if (text.length() > 100) {
            throw new RuleViolationException(field + " must be at most 100 characters");
        }
        return text;
    }

    // Пустую строку превращаем в null, пробелы по краям убираем
    private String clean(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String text = value.trim();
        return text.length() > 500 ? text.substring(0, 500) : text;
    }
}
