package br.com.lojapix.shared;

import br.com.lojapix.gateway.GatewayException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {
    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(GatewayException.class)
    ResponseEntity<Object> handleGatewayFailure(GatewayException exception, WebRequest request) {
        var status = switch (exception.reason()) {
            case TIMEOUT -> HttpStatus.GATEWAY_TIMEOUT;
            case RATE_LIMITED, UNAVAILABLE -> HttpStatus.SERVICE_UNAVAILABLE;
            case AUTHENTICATION, REJECTED, INVALID_RESPONSE -> HttpStatus.BAD_GATEWAY;
        };
        LOG.atWarn().addKeyValue("gatewayFailure", exception.reason().name()).log("Payment gateway request failed");
        var problem = ProblemDetail.forStatusAndDetail(status, exception.getMessage());
        return createResponseEntity(problem, HttpHeaders.EMPTY, status, request);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Object> handleUnexpectedException(Exception exception, WebRequest request) {
        LOG.atError()
            .addKeyValue("exceptionType", exception.getClass().getName())
            .log("Unexpected request failure");
        var status = HttpStatus.INTERNAL_SERVER_ERROR;
        var problem = ProblemDetail.forStatusAndDetail(status, "Erro interno ao processar a requisição.");
        return createResponseEntity(problem, HttpHeaders.EMPTY, status, request);
    }

    @Override
    protected ResponseEntity<Object> createResponseEntity(
        Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request
    ) {
        if (body instanceof ProblemDetail problem) {
            problem.setProperty("requestId", MDC.get(RequestIdFilter.REQUEST_ID));
        }
        return super.createResponseEntity(body, headers, status, request);
    }
}
