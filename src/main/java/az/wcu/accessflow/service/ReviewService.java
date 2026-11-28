package az.wcu.accessflow.service;

import az.wcu.accessflow.domain.AccessGrant;
import az.wcu.accessflow.domain.AccessRequest;
import az.wcu.accessflow.domain.ApplicationSystem;
import az.wcu.accessflow.domain.HistoryAction;
import az.wcu.accessflow.domain.RequestHistory;
import az.wcu.accessflow.domain.RequestStatus;
import az.wcu.accessflow.domain.SystemReviewer;
import az.wcu.accessflow.domain.User;
import az.wcu.accessflow.repository.AccessGrantRepository;
import az.wcu.accessflow.repository.AccessRequestRepository;
import az.wcu.accessflow.repository.RequestHistoryRepository;
import az.wcu.accessflow.repository.SystemReviewerRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

// Решения согласующего: одобрить или отклонить
@Service
public class ReviewService {

    private final AccessRequestRepository requests;
    private final AccessGrantRepository grants;
    private final RequestHistoryRepository history;
    private final SystemReviewerRepository reviewers;
    private final UserService userService;

    public ReviewService(AccessRequestRepository requests,
                         AccessGrantRepository grants,
                         RequestHistoryRepository history,
                         SystemReviewerRepository reviewers,
                         UserService userService) {
        this.requests = requests;
        this.grants = grants;
        this.history = history;
        this.reviewers = reviewers;
        this.userService = userService;
    }

    // Системы, за которые отвечает согласующий
    public List<ApplicationSystem> systemsOf(String username) {
        User reviewer = userService.getByUsername(username);
        return reviewers.findByReviewer(reviewer).stream()
                .map(SystemReviewer::getSystem)
                .toList();
    }

    // Ожидающие заявки по своим системам, без собственных
    public List<AccessRequest> pendingFor(String username) {
        List<ApplicationSystem> systems = systemsOf(username);
        if (systems.isEmpty()) {
            return List.of();
        }
        User reviewer = userService.getByUsername(username);
        return requests.findForReview(RequestStatus.SUBMITTED, systems, reviewer);
    }

    // Статус и доступ меняются в одной транзакции
    @Transactional
    public void approve(String username, Long id) {
        User reviewer = userService.getByUsername(username);
        AccessRequest request = loadForDecision(reviewer, id);

        if (request.getSystem().isArchived()) {
            throw new RuleViolationException("The system is archived, the request cannot be approved");
        }
        if (request.getEndDate().isBefore(LocalDate.now())) {
            throw new RuleViolationException("The end date has passed, the request cannot be approved");
        }
        if (grants.existsByRequest(request)) {
            throw new RuleViolationException("Access for this request already exists");
        }

        request.markApproved(reviewer);
        grants.save(new AccessGrant(request));
        history.save(new RequestHistory(request, reviewer, HistoryAction.APPROVED, null));
    }

    @Transactional
    public void reject(String username, Long id, String reason) {
        User reviewer = userService.getByUsername(username);
        AccessRequest request = loadForDecision(reviewer, id);

        if (reason == null || reason.isBlank()) {
            throw new RuleViolationException("A reason is required to reject a request");
        }
        String text = reason.trim();
        if (text.length() > 500) {
            throw new RuleViolationException("The reason must be at most 500 characters");
        }

        request.markRejected(reviewer, text);
        history.save(new RequestHistory(request, reviewer, HistoryAction.REJECTED, text));
    }

    // Общие проверки: своя система, не своя заявка, решения ещё нет
    private AccessRequest loadForDecision(User reviewer, Long id) {
        AccessRequest request = requests.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!reviewers.existsBySystemAndReviewer(request.getSystem(), reviewer)) {
            throw new AccessDeniedException("You are not a reviewer of this system");
        }
        if (request.getAuthor().getId().equals(reviewer.getId())) {
            throw new AccessDeniedException("You cannot decide on your own request");
        }
        if (!request.isSubmitted()) {
            throw new RuleViolationException("This request has already been decided or cancelled");
        }
        return request;
    }
}
