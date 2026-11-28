package az.wcu.accessflow.service;

// Нарушено бизнес-правило; текст показывается пользователю
public class RuleViolationException extends RuntimeException {

    public RuleViolationException(String message) {
        super(message);
    }
}
