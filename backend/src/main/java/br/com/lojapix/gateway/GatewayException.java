package br.com.lojapix.gateway;

public class GatewayException extends RuntimeException {
    private final Reason reason;

    public GatewayException(Reason reason) {
        super("Falha ao processar o pagamento no gateway.");
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }

    public enum Reason {
        AUTHENTICATION, REJECTED, RATE_LIMITED, UNAVAILABLE, TIMEOUT, INVALID_RESPONSE
    }
}
