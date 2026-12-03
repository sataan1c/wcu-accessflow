package az.wcu.accessflow.service;

import az.wcu.accessflow.domain.RequestStatus;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

// Параметры поиска и фильтров для списка заявок.
// Spring сам заполняет поля из адреса: /requests?q=5&systemId=1&status=SUBMITTED&from=2026-11-01&to=2026-11-30
// Пустое поле = фильтр не применяется
public class RequestFilter {

    private String q;               // номер заявки или имя пользователя
    private Long systemId;
    private RequestStatus status;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate from;         // дата создания: с какого дня

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate to;           // дата создания: по какой день включительно

    public String getQ() {
        return q;
    }

    public void setQ(String q) {
        this.q = q;
    }

    public Long getSystemId() {
        return systemId;
    }

    public void setSystemId(Long systemId) {
        this.systemId = systemId;
    }

    public RequestStatus getStatus() {
        return status;
    }

    public void setStatus(RequestStatus status) {
        this.status = status;
    }

    public LocalDate getFrom() {
        return from;
    }

    public void setFrom(LocalDate from) {
        this.from = from;
    }

    public LocalDate getTo() {
        return to;
    }

    public void setTo(LocalDate to) {
        this.to = to;
    }
}
