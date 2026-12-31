package com.example.board.exception;

import com.example.board.dto.ApiErrorResponse;

import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.dao.PessimisticLockingFailureException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiErrorResponse> handleApi(ApiException e) {
        var response = ResponseEntity.status(e.getStatus());
        if (e.getStatus() == HttpStatus.UNAUTHORIZED) {
            response.header(HttpHeaders.WWW_AUTHENTICATE, "Basic realm=\"Realm\"");
        }
        return response.body(ApiErrorResponse.fail(e.getCode(), e.getMessage()));
    }

    // 존재하지 않는 게시글
    @ExceptionHandler(PostNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleNotFound(
            PostNotFoundException e
    ) {

        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiErrorResponse.fail(
                        "POST_NOT_FOUND",
                        e.getMessage()
                ));
    }

    // 입력값 검증 실패
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(
            MethodArgumentNotValidException e
    ) {

        Map<String, String> errors = new LinkedHashMap<>();

        e.getBindingResult().getFieldErrors()
                .forEach(error ->
                        errors.putIfAbsent(
                                error.getField(),
                                error.getDefaultMessage()
                        )
                );

        return ResponseEntity.badRequest()
                .body(new ApiErrorResponse(
                        false,
                        "VALIDATION_ERROR",
                        "입력값이 올바르지 않습니다.",
                        errors
                ));
    }

    // 잘못된 JSON 요청
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidJson(
            HttpMessageNotReadableException e
    ) {

        return ResponseEntity.badRequest()
                .body(ApiErrorResponse.fail(
                        "INVALID_JSON",
                        "요청 형식이 올바르지 않습니다."
                ));
    }

    // 잘못된 ID 자료형
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiErrorResponse> handleTypeMismatch(
            MethodArgumentTypeMismatchException e
    ) {

        return ResponseEntity.badRequest()
                .body(ApiErrorResponse.fail(
                        "INVALID_PARAMETER",
                        "요청 파라미터가 올바르지 않습니다."
                ));
    }

    @ExceptionHandler(PessimisticLockingFailureException.class)
    public ResponseEntity<ApiErrorResponse> handleLockFailure(PessimisticLockingFailureException e,
                                                                 HttpServletRequest request) {
        if (request.getRequestURI().startsWith(request.getContextPath() + "/api/v2/")) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(ApiErrorResponse.fail("REQUEST_RETRY_REQUIRED", "요청 상태를 확인한 후 다시 시도해주세요."));
        }
        return handleException(e);
    }

    // 기타 예외
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleException(
            Exception e
    ) {

        if (e instanceof org.springframework.web.ErrorResponse error) {

            return ResponseEntity.status(error.getStatusCode())
                    .headers(error.getHeaders())
                    .body(ApiErrorResponse.fail(
                            "HTTP_ERROR",
                            "요청을 처리할 수 없습니다."
                    ));
        }

        log.error("서버 내부 오류 발생", e);

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiErrorResponse.fail(
                        "INTERNAL_SERVER_ERROR",
                        "서버 내부 오류가 발생했습니다."
                ));
    }
}
