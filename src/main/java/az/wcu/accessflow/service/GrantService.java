package az.wcu.accessflow.service;

import az.wcu.accessflow.domain.AccessGrant;
import az.wcu.accessflow.domain.GrantState;
import az.wcu.accessflow.domain.HistoryAction;
import az.wcu.accessflow.domain.RequestHistory;
import az.wcu.accessflow.domain.User;
import az.wcu.accessflow.repository.AccessGrantRepository;
import az.wcu.accessflow.repository.RequestHistoryRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

// Access grants: list for the admin and suspension
@Service
public class GrantService {

    private final AccessGrantRepository grants;
    private final RequestHistoryRepository history;
    private final UserService userService;

    public GrantService(AccessGrantRepository grants,
                        RequestHistoryRepository history,
                        UserService userService) {
        this.grants = grants;
        this.history = history;
        this.userService = userService;
    }

    public List<AccessGrant> findAll() {
        return grants.findAllByOrderByIdDesc();
    }

    // Only an active grant can be suspended; the reason goes to the history
    @Transactional
    public void suspend(String adminUsername, Long grantId, String reason) {
        User admin = userService.getByUsername(adminUsername);
        AccessGrant grant = grants.findById(grantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        if (grant.getState() != GrantState.ACTIVE) {
            throw new RuleViolationException("Only an active access can be suspended");
        }
        if (reason == null || reason.isBlank()) {
            throw new RuleViolationException("A reason is required to suspend access");
        }
        String text = reason.trim();
        if (text.length() > 500) {
            throw new RuleViolationException("The reason must be at most 500 characters");
        }

        grant.suspend(admin, text);
        history.save(new RequestHistory(grant.getRequest(), admin, HistoryAction.SUSPENDED, text));
    }
}
