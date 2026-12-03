package az.wcu.accessflow.service;

import az.wcu.accessflow.domain.RequestStatus;
import az.wcu.accessflow.domain.Role;
import az.wcu.accessflow.domain.User;
import az.wcu.accessflow.repository.AccessGrantRepository;
import az.wcu.accessflow.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

// Цифры для страницы отчёта. Обе считаются только в пределах того,
// что пользователь имеет право видеть.
@Service
@Transactional(readOnly = true)
public class ReportService {

    private final RequestService requestService;
    private final AccessGrantRepository grants;
    private final UserRepository users;

    public ReportService(RequestService requestService,
                         AccessGrantRepository grants,
                         UserRepository users) {
        this.requestService = requestService;
        this.grants = grants;
        this.users = users;
    }

    // Сколько ожидающих заявок видит пользователь.
    // Берём тот же search(), что и для списка, поэтому цифра всегда совпадает со списком.
    public long pendingCount(String username) {
        RequestFilter filter = new RequestFilter();
        filter.setStatus(RequestStatus.SUBMITTED);
        return requestService.search(username, filter).size();
    }

    // Сколько активных доступов видит пользователь.
    public long activeAccessCount(String username) {
        User user = users.findByUsername(username).orElseThrow();
        return grants.countActiveVisibleTo(user, user.getRole() == Role.ADMIN, LocalDate.now());
    }
}