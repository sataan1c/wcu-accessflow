package az.wcu.accessflow.config;

import az.wcu.accessflow.domain.AccessLevel;
import az.wcu.accessflow.domain.ApplicationSystem;
import az.wcu.accessflow.domain.Role;
import az.wcu.accessflow.domain.SystemReviewer;
import az.wcu.accessflow.domain.User;
import az.wcu.accessflow.repository.AccessLevelRepository;
import az.wcu.accessflow.repository.ApplicationSystemRepository;
import az.wcu.accessflow.repository.SystemReviewerRepository;
import az.wcu.accessflow.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

// Демо-данные: создаются при запуске, если их ещё нет
@Component
public class DataLoader implements CommandLineRunner {

    private static final String DEMO_PASSWORD = "demo123";

    private final UserRepository users;
    private final ApplicationSystemRepository systems;
    private final AccessLevelRepository levels;
    private final SystemReviewerRepository reviewers;
    private final PasswordEncoder encoder;

    public DataLoader(UserRepository users,
                      ApplicationSystemRepository systems,
                      AccessLevelRepository levels,
                      SystemReviewerRepository reviewers,
                      PasswordEncoder encoder) {
        this.users = users;
        this.systems = systems;
        this.levels = levels;
        this.reviewers = reviewers;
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

        if (systems.count() > 0) {
            return; // каталог уже заполнен
        }

        ApplicationSystem moodle = system("Moodle", "Learning platform", "Student", "Teacher");
        ApplicationSystem library = system("Library portal", "Digital library", "Reader", "Editor");
        ApplicationSystem lab = system("Lab servers", "SSH access for lab work", "SSH user", "Administrator");

        reviewers.save(new SystemReviewer(moodle, reviewer1));
        reviewers.save(new SystemReviewer(library, reviewer1));
        reviewers.save(new SystemReviewer(lab, reviewer2));
    }

    // Создаёт пользователя, только если такого логина ещё нет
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
