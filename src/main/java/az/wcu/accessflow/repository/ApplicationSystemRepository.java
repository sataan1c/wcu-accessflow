package az.wcu.accessflow.repository;

import az.wcu.accessflow.domain.ApplicationSystem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ApplicationSystemRepository extends JpaRepository<ApplicationSystem, Long> {

    List<ApplicationSystem> findByArchivedFalseOrderByNameAsc();

    List<ApplicationSystem> findAllByOrderByNameAsc();

    boolean existsByNameIgnoreCase(String name);
}
