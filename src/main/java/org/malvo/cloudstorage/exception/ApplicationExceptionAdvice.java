package org.malvo.cloudstorage.exception;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.malvo.cloudstorage.dto.ErrorDto;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import static org.malvo.cloudstorage.exception.ErrorMessages.*;

@RestControllerAdvice
@Slf4j
public class ApplicationExceptionAdvice {

    @ExceptionHandler(UserAlreadyExistException.class)
    public ResponseEntity<ErrorDto> handleUserAlreadyExistException(UserAlreadyExistException ex) {
        log.warn(ex.getMessage(), ex);
        return ResponseEntity.status(409).body(new ErrorDto(ex.getMessage()));
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorDto> handleBadCredentialsException(BadCredentialsException ex) {
        log.warn(USERNAME_OR_PASSWORD_IS_WRONG, ex);
        return ResponseEntity.status(401).body(new ErrorDto(USERNAME_OR_PASSWORD_IS_WRONG));
    }

    @ExceptionHandler(UserNotAuthenticated.class)
    public ResponseEntity<ErrorDto> handleUserNotAuthenticated(UserNotAuthenticated ex) {
        log.warn(USER_NOT_AUTHENTICATED, ex);
        return ResponseEntity.status(401).body(new ErrorDto(USER_NOT_AUTHENTICATED));
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorDto> handleResourceNotFoundException(ResourceNotFoundException ex) {
        log.warn(ex.getMessage(), ex);
        return ResponseEntity.status(404).body(new ErrorDto(ex.getMessage()));
    }

    @ExceptionHandler({HandlerMethodValidationException.class,
            MissingServletRequestParameterException.class})
    public ResponseEntity<ErrorDto> handleValidationException(Exception ex, HttpServletRequest request) {
        log.warn(ex.getMessage(), ex);
        if (request.getRequestURI().equals("/api/resource/search")) {
            return ResponseEntity.status(400).body(new ErrorDto(INVALID_OR_MISSING_QUERY));
        } else if (request.getRequestURI().equals("/api/directory") && request.getMethod().equals("POST")) {
            return ResponseEntity.status(400).body(new ErrorDto(INVALID_OR_MISSING_PATH_TO_NEW_DIRECTORY));
        }

        return ResponseEntity.status(400).body(new ErrorDto(INVALID_OR_MISSING_PATH));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorDto> handleValidationException(MethodArgumentNotValidException ex) {
        log.warn(VALIDATION_EXCEPTION, ex);
        return ResponseEntity.status(400).body(new ErrorDto(VALIDATION_EXCEPTION));
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorDto> handleAuthException(Exception ex) {
        log.warn(USER_NOT_AUTHORIZED, ex);
        return ResponseEntity.status(401).body(new ErrorDto(USER_NOT_AUTHORIZED));
    }

    @ExceptionHandler(ResourceAlreadyExistsException.class)
    public ResponseEntity<ErrorDto> handleFileAlreadyExists(Exception ex) {
        log.warn(ex.getMessage(),ex);
        return ResponseEntity.status(409).body(new ErrorDto(ex.getMessage()));
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ErrorDto> handleMissingServletRequestParameterException(Exception ex) {
        log.warn(INVALID_REQUEST_BODY, ex);
        return ResponseEntity.status(400).body(new ErrorDto(INVALID_REQUEST_BODY));
    }

    @ExceptionHandler(Throwable.class)
    public ResponseEntity<ErrorDto> handleException(Throwable ex) {
        log.error(UNKNOWN_EXCEPTION, ex);
        return ResponseEntity.status(400).body(new ErrorDto(UNKNOWN_EXCEPTION));
    }
}
