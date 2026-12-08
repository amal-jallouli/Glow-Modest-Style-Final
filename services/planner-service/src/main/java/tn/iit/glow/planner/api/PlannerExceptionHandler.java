package tn.iit.glow.planner.api;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import tn.iit.glow.planner.api.ErrorResponse.FieldError;
import tn.iit.glow.planner.client.UpstreamExceptions.NoCandidateProducts;
import tn.iit.glow.planner.client.UpstreamExceptions.ProfileNotFound;
import tn.iit.glow.planner.client.UpstreamExceptions.Timeout;
import tn.iit.glow.planner.client.UpstreamExceptions.Unavailable;
import tn.iit.glow.planner.persistence.PlanNotFoundException;

@RestControllerAdvice
public class PlannerExceptionHandler {
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> validation(
            MethodArgumentNotValidException exception, HttpServletRequest request) {
        List<FieldError> details = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> new FieldError(error.getField(), error.getDefaultMessage()))
                .toList();
        return error(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                "The request contains invalid fields", request, details);
    }

    @ExceptionHandler(ProfileNotFound.class)
    public ResponseEntity<ErrorResponse> profileNotFound(
            ProfileNotFound exception, HttpServletRequest request) {
        return error(HttpStatus.NOT_FOUND, "PROFILE_NOT_FOUND", exception.getMessage(), request, List.of());
    }

    @ExceptionHandler(PlanNotFoundException.class)
    public ResponseEntity<ErrorResponse> planNotFound(
            PlanNotFoundException exception, HttpServletRequest request) {
        return error(HttpStatus.NOT_FOUND, "PLAN_NOT_FOUND", exception.getMessage(), request, List.of());
    }

    @ExceptionHandler(NoCandidateProducts.class)
    public ResponseEntity<ErrorResponse> noCandidates(
            NoCandidateProducts exception, HttpServletRequest request) {
        return error(HttpStatus.UNPROCESSABLE_ENTITY, "NO_CANDIDATE_PRODUCTS",
                exception.getMessage(), request, List.of());
    }

    @ExceptionHandler(Unavailable.class)
    public ResponseEntity<ErrorResponse> upstreamUnavailable(
            Unavailable exception, HttpServletRequest request) {
        String code = "Profile".equals(exception.service()) ? "PROFILE_UNAVAILABLE" : "CATALOG_UNAVAILABLE";
        return error(HttpStatus.SERVICE_UNAVAILABLE, code,
                exception.getMessage(), request, List.of());
    }

    @ExceptionHandler(Timeout.class)
    public ResponseEntity<ErrorResponse> upstreamTimeout(
            Timeout exception, HttpServletRequest request) {
        return error(HttpStatus.GATEWAY_TIMEOUT, "UPSTREAM_TIMEOUT",
                exception.getMessage(), request, List.of());
    }

    private ResponseEntity<ErrorResponse> error(
            HttpStatus status, String code, String message, HttpServletRequest request, List<FieldError> details) {
        ErrorResponse body = new ErrorResponse(
                Instant.now(), status.value(), status.getReasonPhrase(), code, message, request.getRequestURI(), details);
        return ResponseEntity.status(status).body(body);
    }
}
