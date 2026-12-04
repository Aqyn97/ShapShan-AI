package kz.shapshan.shared;

import org.slf4j.LoggerFactory;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class ApiErrors {
    @ExceptionHandler(ApiFailure.class)
    ResponseEntity<ProblemDetail> failure(ApiFailure ex) {
        var problem =
                ProblemDetail.forStatusAndDetail(
                        HttpStatusCode.valueOf(ex.status()), ex.publicMessage());
        problem.setProperty("code", ex.code());
        var response = ResponseEntity.status(ex.status()).cacheControl(CacheControl.noStore());
        if (ex.retryAfter() > 0) response.header("Retry-After", Long.toString(ex.retryAfter()));
        return response.body(problem);
    }

    @ExceptionHandler({
        MethodArgumentNotValidException.class,
        HttpMessageNotReadableException.class,
        MethodArgumentTypeMismatchException.class,
        IllegalArgumentException.class,
        org.springframework.web.bind.MissingServletRequestParameterException.class
    })
    ResponseEntity<ProblemDetail> invalid(Exception ex) {
        return failure(
                new ApiFailure(
                        400,
                        "Invalid request. Check the search mode, identifiers and input limits."));
    }

    @ExceptionHandler(org.springframework.web.HttpRequestMethodNotSupportedException.class)
    ResponseEntity<ProblemDetail> method(Exception ex) {
        return failure(new ApiFailure(405, "HTTP method not supported for this endpoint."));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<ProblemDetail> missing(Exception ex) {
        return failure(new ApiFailure(404, "Resource not found."));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ProblemDetail> unexpected(Exception ex) {
        LoggerFactory.getLogger(ApiErrors.class)
                .error("event=request_failed type={}", ex.getClass().getSimpleName());
        return failure(new ApiFailure(500, "The request could not be completed."));
    }
}
