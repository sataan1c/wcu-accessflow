package az.wcu.accessflow.domain;

public enum HistoryAction {
    SUBMITTED("Submitted"),
    APPROVED("Approved"),
    REJECTED("Rejected"),
    CANCELLED("Cancelled"),
    SUSPENDED("Suspended");

    private final String label;

    HistoryAction(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
