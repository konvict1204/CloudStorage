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

import java.util.Optional;

import static org.malvo.cloudstorage.exception.ErrorMessages.*;
import static org.springframework.http.HttpStatus.*;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionAdvice {

    @ExceptionHandler({UserAlreadyExistException.class,
             ResourceAlreadyExistsException.class})
    public ResponseEntity<ErrorDto> handleUserAlreadyExistException(Exception ex) {
        log.warn(ex.getMessage(), ex);
        return buildConflictDto(ex.getMessage());
    }
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorDto> handleAuthException(Exception ex) {
        log.warn(USER_NOT_AUTHORIZED, ex);
        return buildUnauthorizedDto(USER_NOT_AUTHORIZED);
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorDto> handleBadCredentialsException(BadCredentialsException ex) {
        log.warn(USERNAME_OR_PASSWORD_IS_WRONG, ex);
        return buildUnauthorizedDto(USERNAME_OR_PASSWORD_IS_WRONG);
    }

    @ExceptionHandler(UserNotAuthenticated.class)
    public ResponseEntity<ErrorDto> handleUserNotAuthenticated(UserNotAuthenticated ex) {
        log.warn(USER_NOT_AUTHENTICATED, ex);
        return buildUnauthorizedDto(USER_NOT_AUTHENTICATED);
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorDto> handleResourceNotFoundException(ResourceNotFoundException ex) {
        log.warn(ex.getMessage(), ex);
        return ResponseEntity.status(NOT_FOUND).body(new ErrorDto(ex.getMessage()));
    }

    @ExceptionHandler({HandlerMethodValidationException.class,
            MissingServletRequestParameterException.class})
    public ResponseEntity<ErrorDto> handleValidationException(Exception ex, HttpServletRequest request) {
        log.warn(ex.getMessage(), ex);
        if (request.getRequestURI().equals("/api/resource/search")) {
            return buildBadRequestDto(INVALID_OR_MISSING_QUERY);
        } else if (request.getRequestURI().equals("/api/directory") && request.getMethod().equals("POST")) {
            return buildBadRequestDto(INVALID_OR_MISSING_PATH_TO_NEW_DIRECTORY);
        }

        return buildBadRequestDto(INVALID_OR_MISSING_PATH);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorDto> handleValidationException(MethodArgumentNotValidException ex) {
        Optional<String> message = Optional.ofNullable(ex.getBindingResult().getFieldError().getDefaultMessage());

        return buildBadRequestDto(message.orElse(VALIDATION_EXCEPTION));
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ErrorDto> handleMissingServletRequestParameterException(Exception ex) {
        log.warn(INVALID_REQUEST_BODY, ex);
        return buildBadRequestDto(INVALID_REQUEST_BODY);
    }

    @ExceptionHandler(Throwable.class)
    public ResponseEntity<ErrorDto> handleException(Throwable ex) {
        log.error(UNKNOWN_EXCEPTION, ex);
        return buildBadRequestDto(UNKNOWN_EXCEPTION);
    }

    private ResponseEntity<ErrorDto> buildBadRequestDto(String message) {
        return ResponseEntity.status(BAD_REQUEST).body(new ErrorDto(message));
    }

    private ResponseEntity<ErrorDto> buildConflictDto(String message) {
        return ResponseEntity.status(CONFLICT).body(new ErrorDto(message));
    }
    private ResponseEntity<ErrorDto> buildUnauthorizedDto(String message) {
        return ResponseEntity.status(UNAUTHORIZED).body(new ErrorDto(message));
    }


}
