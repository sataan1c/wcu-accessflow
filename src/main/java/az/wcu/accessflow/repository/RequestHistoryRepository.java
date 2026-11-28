package az.wcu.accessflow.repository;

import az.wcu.accessflow.domain.AccessRequest;
import az.wcu.accessflow.domain.RequestHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RequestHistoryRepository extends JpaRepository<RequestHistory, Long> {

    List<RequestHistory> findByRequestOrderByIdAsc(AccessRequest request);
}
