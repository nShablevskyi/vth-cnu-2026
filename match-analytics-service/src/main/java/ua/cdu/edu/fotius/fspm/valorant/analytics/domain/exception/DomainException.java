package ua.cdu.edu.fotius.fspm.valorant.analytics.domain.exception;

/**
 * Порушення бізнес-правила контексту Match History.
 * Код помилки ({@code code}) читає REST-адаптер і за його префіксом обирає HTTP-статус,
 * тому домен нічого не знає про HTTP (так само, як у roster-service).
 */
public class DomainException extends RuntimeException {
    private final String code;

    public DomainException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
