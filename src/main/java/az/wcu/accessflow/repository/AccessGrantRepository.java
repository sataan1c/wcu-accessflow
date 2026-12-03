package az.wcu.accessflow.repository;

import az.wcu.accessflow.domain.AccessGrant;
import az.wcu.accessflow.domain.AccessRequest;
import az.wcu.accessflow.domain.ApplicationSystem;
import az.wcu.accessflow.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface AccessGrantRepository extends JpaRepository<AccessGrant, Long> {

    boolean existsByRequest(AccessRequest request);

    List<AccessGrant> findAllByOrderByIdDesc();

    @Query("select g from AccessGrant g where g.request.author = :author order by g.id desc")
    List<AccessGrant> findByAuthor(@Param("author") User author);

    // Активные доступы пользователя к системе: не приостановлены и срок не прошёл
    @Query("select count(g) from AccessGrant g "
            + "where g.request.author = :author and g.request.level.system = :system "
            + "and g.suspendedAt is null and g.expiresOn >= :today")
    long countActive(@Param("author") User author,
                     @Param("system") ApplicationSystem system,
                     @Param("today") LocalDate today);

    // Для отчёта: активные доступы, которые пользователь имеет право видеть.
    // Админ видит все; автор видит свои; согласующий видит доступы по своим системам.
    @Query("select count(g) from AccessGrant g "
            + "where g.suspendedAt is null and g.expiresOn >= :today "
            + "and (:admin = true "
            + "     or g.request.author = :user "
            + "     or exists (select sr.id from SystemReviewer sr "
            + "                where sr.system = g.request.level.system "
            + "                  and sr.reviewer = :user))")
    long countActiveVisibleTo(@Param("user") User user,
                              @Param("admin") boolean admin,
                              @Param("today") LocalDate today);
}