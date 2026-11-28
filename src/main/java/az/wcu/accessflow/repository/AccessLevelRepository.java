package az.wcu.accessflow.repository;

import az.wcu.accessflow.domain.AccessLevel;
import az.wcu.accessflow.domain.ApplicationSystem;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccessLevelRepository extends JpaRepository<AccessLevel, Long> {

    boolean existsBySystemAndNameIgnoreCase(ApplicationSystem system, String name);
}
