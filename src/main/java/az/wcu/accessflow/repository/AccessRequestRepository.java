package az.wcu.accessflow.repository;

import az.wcu.accessflow.domain.AccessLevel;
import az.wcu.accessflow.domain.AccessRequest;
import az.wcu.accessflow.domain.ApplicationSystem;
import az.wcu.accessflow.domain.RequestStatus;
import az.wcu.accessflow.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface AccessRequestRepository extends JpaRepository<AccessRequest, Long> {

    List<AccessRequest> findByAuthorOrderByIdDesc(User author);

    long countByLevel(AccessLevel level);

    // Сколько заявок (любых) есть по системе
    @Query("select count(r) from AccessRequest r where r.level.system = :system")
    long countBySystem(@Param("system") ApplicationSystem system);

    // Сколько заявок автора по системе в данном статусе
    @Query("select count(r) from AccessRequest r "
            + "where r.author = :author and r.level.system = :system and r.status = :status")
    long countByAuthorAndSystemAndStatus(@Param("author") User author,
                                         @Param("system") ApplicationSystem system,
                                         @Param("status") RequestStatus status);

    // Заявки для панели согласующего: его системы, не его собственные
    @Query("select r from AccessRequest r "
            + "where r.status = :status and r.level.system in :systems and r.author <> :reviewer "
            + "order by r.id")
    List<AccessRequest> findForReview(@Param("status") RequestStatus status,
                                      @Param("systems") List<ApplicationSystem> systems,
                                      @Param("reviewer") User reviewer);
}
