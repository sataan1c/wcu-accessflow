package az.wcu.accessflow.domain;

public enum RequestStatus {
    DRAFT("Draft"),
    SUBMITTED("Pending"),
    APPROVED("Approved"),
    REJECTED("Rejected"),
    CANCELLED("Cancelled");

    private final String label; // текст для экрана

    RequestStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
