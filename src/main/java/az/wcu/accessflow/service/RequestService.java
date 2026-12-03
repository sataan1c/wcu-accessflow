package az.wcu.accessflow.service;

import az.wcu.accessflow.domain.AccessGrant;
import az.wcu.accessflow.domain.AccessLevel;
import az.wcu.accessflow.domain.AccessRequest;
import az.wcu.accessflow.domain.ApplicationSystem;
import az.wcu.accessflow.domain.HistoryAction;
import az.wcu.accessflow.domain.RequestHistory;
import az.wcu.accessflow.domain.RequestStatus;
import az.wcu.accessflow.domain.Role;
import az.wcu.accessflow.domain.User;
import az.wcu.accessflow.repository.AccessGrantRepository;
import az.wcu.accessflow.repository.AccessRequestRepository;
import az.wcu.accessflow.repository.RequestHistoryRepository;
import az.wcu.accessflow.repository.SystemReviewerRepository;
import az.wcu.accessflow.web.RequestForm;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

// Заявки со стороны заявителя: черновик, отправка, отмена, просмотр
@Service
public class RequestService {

    public static final int MAX_DAYS = 30;

    private final AccessRequestRepository requests;
    private final AccessGrantRepository grants;
    private final RequestHistoryRepository history;
    private final SystemReviewerRepository reviewers;
    private final CatalogService catalog;
    private final UserService userService;

    public RequestService(AccessRequestRepository requests,
                          AccessGrantRepository grants,
                          RequestHistoryRepository history,
                          SystemReviewerRepository reviewers,
                          CatalogService catalog,
                          UserService userService) {
        this.requests = requests;
        this.grants = grants;
        this.history = history;
        this.reviewers = reviewers;
        this.catalog = catalog;
        this.userService = userService;
    }

    public List<AccessRequest> myRequests(String username) {
        return requests.findByAuthorOrderByIdDesc(userService.getByUsername(username));
    }

    public List<AccessGrant> myGrants(String username) {
        return grants.findByAuthor(userService.getByUsername(username));
    }

    // Список заявок с поиском и фильтрами. Права те же, что при просмотре по ссылке (getForView).
    // Этот же метод можно использовать для отчёта и CSV, чтобы цифры совпадали со списком
    public List<AccessRequest> search(String username, RequestFilter filter) {
        User user = userService.getByUsername(username);

        LocalDate from = filter.getFrom();
        LocalDate to = filter.getTo();
        if (from != null && to != null && from.isAfter(to)) {
            throw new RuleViolationException("The 'from' date must not be after the 'to' date");
        }

        // Одно поле поиска: цифры = номер заявки, иначе часть имени пользователя
        Long number = null;
        String name = null;
        String q = filter.getQ() == null ? "" : filter.getQ().trim();
        if (!q.isEmpty()) {
            if (q.matches("\\d{1,18}")) {
                number = Long.parseLong(q);
            } else {
                name = "%" + q.toLowerCase() + "%";
            }
        }

        LocalDateTime fromTime = from == null ? null : from.atStartOfDay();
        LocalDateTime toTime = to == null ? null : to.plusDays(1).atStartOfDay(); // весь день "to" входит

        return requests.search(user, user.getRole() == Role.ADMIN, RequestStatus.DRAFT,
                number, name, filter.getSystemId(), filter.getStatus(), fromTime, toTime);
    }

    public List<RequestHistory> historyOf(AccessRequest request) {
        return history.findByRequestOrderByIdAsc(request);
    }

    // Просмотр: автор, согласующий этой системы или админ. Черновик видит только автор
    public AccessRequest getForView(String username, Long id) {
        User user = userService.getByUsername(username);
        AccessRequest request = find(id);
        if (isAuthor(request, user)) {
            return request;
        }
        boolean staff = user.getRole() == Role.ADMIN
                || reviewers.existsBySystemAndReviewer(request.getSystem(), user);
        if (request.isDraft() || !staff) {
            throw new AccessDeniedException("You are not allowed to view this request");
        }
        return request;
    }

    // Свой черновик для редактирования
    public AccessRequest getOwnDraft(String username, Long id) {
        AccessRequest request = getOwn(username, id);
        if (!request.isDraft()) {
            throw new RuleViolationException("Only a draft can be changed");
        }
        return request;
    }

    public boolean isAuthor(AccessRequest request, String username) {
        return request.getAuthor().getUsername().equals(username);
    }

    @Transactional
    public AccessRequest createDraft(String username, Long systemId, RequestForm form) {
        User author = userService.getByUsername(username);
        AccessLevel level = usableLevel(form.getLevelId());
        checkLevelBelongsTo(level, systemId);
        checkEndDate(form.getEndDate());
        return requests.save(new AccessRequest(author, level, form.getJustification().trim(), form.getEndDate()));
    }

    @Transactional
    public AccessRequest updateDraft(String username, Long id, RequestForm form) {
        AccessRequest request = getOwnDraft(username, id);
        AccessLevel level = usableLevel(form.getLevelId());
        checkLevelBelongsTo(level, request.getSystem().getId());
        checkEndDate(form.getEndDate());
        request.edit(level, form.getJustification().trim(), form.getEndDate());
        return request;
    }

    @Transactional
    public void deleteDraft(String username, Long id) {
        requests.delete(getOwnDraft(username, id));
    }

    @Transactional
    public void submit(String username, Long id) {
        AccessRequest request = getOwnDraft(username, id);
        User author = request.getAuthor();
        ApplicationSystem system = request.getSystem();

        if (system.isArchived()) {
            throw new RuleViolationException("This system is archived and does not accept new requests");
        }
        checkEndDate(request.getEndDate());
        if (requests.countByAuthorAndSystemAndStatus(author, system, RequestStatus.SUBMITTED) > 0) {
            throw new RuleViolationException("You already have a pending request for this system");
        }
        if (grants.countActive(author, system, LocalDate.now()) > 0) {
            throw new RuleViolationException("You already have active access to this system");
        }

        request.markSubmitted();
        history.save(new RequestHistory(request, author, HistoryAction.SUBMITTED, null));
    }

    // Отменить можно только свою заявку, по которой ещё нет решения
    @Transactional
    public void cancel(String username, Long id) {
        AccessRequest request = getOwn(username, id);
        if (!request.isSubmitted()) {
            throw new RuleViolationException("Only a pending request can be cancelled");
        }
        request.markCancelled();
        history.save(new RequestHistory(request, request.getAuthor(), HistoryAction.CANCELLED, null));
    }

    private AccessRequest find(Long id) {
        return requests.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private AccessRequest getOwn(String username, Long id) {
        AccessRequest request = find(id);
        if (!isAuthor(request, username)) {
            throw new AccessDeniedException("This is not your request");
        }
        return request;
    }

    private boolean isAuthor(AccessRequest request, User user) {
        return request.getAuthor().getId().equals(user.getId());
    }

    private AccessLevel usableLevel(Long levelId) {
        AccessLevel level = catalog.getLevel(levelId);
        if (level.getSystem().isArchived()) {
            throw new RuleViolationException("This system is archived and does not accept new requests");
        }
        return level;
    }

    // The access level must belong to the system the request is made for
    private void checkLevelBelongsTo(AccessLevel level, Long systemId) {
        if (!level.getSystem().getId().equals(systemId)) {
            throw new RuleViolationException("This access level does not belong to the selected system");
        }
    }

    // Конечная дата: от завтра до сегодня + 30 дней
    private void checkEndDate(LocalDate endDate) {
        LocalDate today = LocalDate.now();
        if (endDate == null || !endDate.isAfter(today) || endDate.isAfter(today.plusDays(MAX_DAYS))) {
            throw new RuleViolationException("End date must be from 1 to " + MAX_DAYS + " days from today");
        }
    }
}
