package az.wcu.accessflow.domain;

// Состояние доступа вычисляется, в базе не хранится
public enum GrantState {
    ACTIVE("Active"),
    EXPIRED("Expired"),
    SUSPENDED("Suspended");

    private final String label;

    GrantState(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
