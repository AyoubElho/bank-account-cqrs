package ma.enset.bank.common;

import org.axonframework.commandhandling.CommandExecutionException;
import org.axonframework.modelling.command.AggregateNotFoundException;
import org.axonframework.queryhandling.QueryExecutionException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeoutException;
import org.axonframework.messaging.HandlerExecutionException;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler({BusinessException.class, AccountNotFoundException.class, AggregateNotFoundException.class,
            CommandExecutionException.class, QueryExecutionException.class, CompletionException.class, TimeoutException.class})
    public ResponseEntity<ProblemDetail> domain(Exception exception) {
        FailureDetails details = HandlerExecutionException.<FailureDetails>resolveDetails(exception).orElse(null);
        if (details != null) {
            HttpStatus status = HttpStatus.valueOf(details.status());
            return ResponseEntity.status(status).body(ProblemDetail.forStatusAndDetail(status, details.message()));
        }
        Throwable cause = exception;
        while (cause.getCause() != null) cause = cause.getCause();
        HttpStatus status = cause instanceof AccountNotFoundException || cause instanceof AggregateNotFoundException
                ? HttpStatus.NOT_FOUND : cause instanceof BusinessException ? HttpStatus.BAD_REQUEST : HttpStatus.SERVICE_UNAVAILABLE;
        String message = status == HttpStatus.SERVICE_UNAVAILABLE ? "Message processing unavailable; check service health before retrying" : cause.getMessage();
        return ResponseEntity.status(status).body(ProblemDetail.forStatusAndDetail(status, message));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> validation(MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .reduce((a, b) -> a + "; " + b).orElse("Invalid request");
        return ResponseEntity.badRequest().body(ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, message));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ProblemDetail> malformed() {
        return ResponseEntity.badRequest().body(ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Invalid JSON or enum value"));
    }
}
