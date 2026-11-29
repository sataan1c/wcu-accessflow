package az.wcu.accessflow.config;

import az.wcu.accessflow.domain.AccessGrant;
import az.wcu.accessflow.domain.AccessLevel;
import az.wcu.accessflow.domain.AccessRequest;
import az.wcu.accessflow.domain.ApplicationSystem;
import az.wcu.accessflow.domain.HistoryAction;
import az.wcu.accessflow.domain.RequestHistory;
import az.wcu.accessflow.domain.Role;
import az.wcu.accessflow.domain.SystemReviewer;
import az.wcu.accessflow.domain.User;
import az.wcu.accessflow.repository.AccessGrantRepository;
import az.wcu.accessflow.repository.AccessLevelRepository;
import az.wcu.accessflow.repository.AccessRequestRepository;
import az.wcu.accessflow.repository.ApplicationSystemRepository;
import az.wcu.accessflow.repository.RequestHistoryRepository;
import az.wcu.accessflow.repository.SystemReviewerRepository;
import az.wcu.accessflow.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

// Demo data: created on startup if it does not exist yet
@Component
public class DataLoader implements CommandLineRunner {

    private static final String DEMO_PASSWORD = "demo123";

    private final UserRepository users;
    private final ApplicationSystemRepository systems;
    private final AccessLevelRepository levels;
    private final SystemReviewerRepository reviewers;
    private final AccessRequestRepository requests;
    private final AccessGrantRepository grants;
    private final RequestHistoryRepository history;
    private final PasswordEncoder encoder;

    public DataLoader(UserRepository users,
                      ApplicationSystemRepository systems,
                      AccessLevelRepository levels,
                      SystemReviewerRepository reviewers,
                      AccessRequestRepository requests,
                      AccessGrantRepository grants,
                      RequestHistoryRepository history,
                      PasswordEncoder encoder) {
        this.users = users;
        this.systems = systems;
        this.levels = levels;
        this.reviewers = reviewers;
        this.requests = requests;
        this.grants = grants;
        this.history = history;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        user("admin", "System Admin", Role.ADMIN);
        User reviewer1 = user("reviewer1", "Reviewer One", Role.REVIEWER);
        User reviewer2 = user("reviewer2", "Reviewer Two", Role.REVIEWER);
        user("user1", "User One", Role.USER);
        user("user2", "User Two", Role.USER);
        user("user3", "User Three", Role.USER);

        if (systems.count() == 0) {
            ApplicationSystem moodle = system("Moodle", "Learning platform", "Student", "Teacher");
            ApplicationSystem library = system("Library portal", "Digital library", "Reader", "Editor");
            ApplicationSystem lab = system("Lab servers", "SSH access for lab work", "SSH user", "Administrator");

            reviewers.save(new SystemReviewer(moodle, reviewer1));
            reviewers.save(new SystemReviewer(library, reviewer1));
            reviewers.save(new SystemReviewer(lab, reviewer2));
        }

        if (requests.count() == 0) {
            seedRequests(reviewer1, reviewer2);
        }
    }

    // 10 requests and 3 grants (one of them already expired)
    private void seedRequests(User reviewer1, User reviewer2) {
        User user1 = users.findByUsername("user1").orElseThrow();
        User user2 = users.findByUsername("user2").orElseThrow();
        User user3 = users.findByUsername("user3").orElseThrow();
        LocalDate today = LocalDate.now();

        // user1
        approved(user1, level("Moodle", "Student"), "Course materials for the semester", today.plusDays(20), reviewer1);
        pending(user1, level("Library portal", "Reader"), "Access to journals for the thesis", today.plusDays(10));
        rejected(user1, level("Lab servers", "SSH user"), "Need a server for a side project", today.plusDays(7),
                reviewer2, "Lab access is limited to course members");
        draft(user1, level("Lab servers", "Administrator"), "Set up the network lab", today.plusDays(15));

        // user2
        pending(user2, level("Moodle", "Teacher"), "Upload materials as a teaching assistant", today.plusDays(7));
        approved(user2, level("Lab servers", "SSH user"), "Networking lab work", today.plusDays(14), reviewer2);
        cancelled(user2, level("Library portal", "Editor"), "Add new books to the catalog", today.plusDays(5));

        // user3
        approved(user3, level("Moodle", "Student"), "Exam preparation", today.minusDays(5), reviewer1); // expired
        pending(user3, level("Library portal", "Reader"), "Research for a course project", today.plusDays(12));
        pending(user3, level("Lab servers", "Administrator"), "Maintenance during the lab week", today.plusDays(3));
    }

    private AccessRequest draft(User author, AccessLevel level, String reason, LocalDate endDate) {
        return requests.save(new AccessRequest(author, level, reason, endDate));
    }

    private AccessRequest pending(User author, AccessLevel level, String reason, LocalDate endDate) {
        AccessRequest request = draft(author, level, reason, endDate);
        request.markSubmitted();
        requests.save(request);
        history.save(new RequestHistory(request, author, HistoryAction.SUBMITTED, null));
        return request;
    }

    private void approved(User author, AccessLevel level, String reason, LocalDate endDate, User reviewer) {
        AccessRequest request = pending(author, level, reason, endDate);
        request.markApproved(reviewer);
        requests.save(request);
        grants.save(new AccessGrant(request));
        history.save(new RequestHistory(request, reviewer, HistoryAction.APPROVED, null));
    }

    private void rejected(User author, AccessLevel level, String reason, LocalDate endDate,
                          User reviewer, String decisionReason) {
        AccessRequest request = pending(author, level, reason, endDate);
        request.markRejected(reviewer, decisionReason);
        requests.save(request);
        history.save(new RequestHistory(request, reviewer, HistoryAction.REJECTED, decisionReason));
    }

    private void cancelled(User author, AccessLevel level, String reason, LocalDate endDate) {
        AccessRequest request = pending(author, level, reason, endDate);
        request.markCancelled();
        requests.save(request);
        history.save(new RequestHistory(request, author, HistoryAction.CANCELLED, null));
    }

    // Finds a level by system and level name
    private AccessLevel level(String systemName, String levelName) {
        return levels.findAll().stream()
                .filter(l -> l.getSystem().getName().equals(systemName) && l.getName().equals(levelName))
                .findFirst()
                .orElseThrow();
    }

    // Creates a user only if this username does not exist yet
    private User user(String username, String fullName, Role role) {
        return users.findByUsername(username)
                .orElseGet(() -> users.save(
                        new User(username, encoder.encode(DEMO_PASSWORD), fullName, role)));
    }

    private ApplicationSystem system(String name, String description, String... levelNames) {
        ApplicationSystem system = systems.save(new ApplicationSystem(name, description));
        for (String levelName : levelNames) {
            levels.save(new AccessLevel(system, levelName));
        }
        return system;
    }
}
