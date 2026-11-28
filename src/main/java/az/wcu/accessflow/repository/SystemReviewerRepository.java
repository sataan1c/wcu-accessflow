package az.wcu.accessflow.repository;

import az.wcu.accessflow.domain.ApplicationSystem;
import az.wcu.accessflow.domain.SystemReviewer;
import az.wcu.accessflow.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SystemReviewerRepository extends JpaRepository<SystemReviewer, Long> {

    boolean existsBySystemAndReviewer(ApplicationSystem system, User reviewer);

    List<SystemReviewer> findByReviewer(User reviewer);
}
