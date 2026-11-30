package com.tx2.rental.exception;

import com.tx2.rental.api.ApiError;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.time.Instant;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(HttpClientErrorException.NotFound.class)
    public ResponseEntity<ApiError> handleProviderNotFound(HttpClientErrorException.NotFound exception,
                                                           HttpServletRequest request) {
        return error(
                HttpStatus.NOT_FOUND,
                "Không tìm thấy xe với mã ID tương ứng bên Vehicle Service",
                request
        );
    }

    @ExceptionHandler(HttpClientErrorException.Conflict.class)
    public ResponseEntity<ApiError> handleProviderConflict(HttpClientErrorException.Conflict exception,
                                                           HttpServletRequest request) {
        return error(HttpStatus.CONFLICT, "Xe không còn ở trạng thái sẵn sàng cho thuê", request);
    }

    @ExceptionHandler(ResourceAccessException.class)
    public ResponseEntity<ApiError> handleProviderUnavailable(ResourceAccessException exception,
                                                              HttpServletRequest request) {
        return error(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Dịch vụ Vehicle Service hiện không khả dụng hoặc quá thời gian phản hồi",
                request
        );
    }

    @ExceptionHandler(VehicleUnavailableException.class)
    public ResponseEntity<ApiError> handleVehicleUnavailable(VehicleUnavailableException exception,
                                                              HttpServletRequest request) {
        return error(HttpStatus.CONFLICT, exception.getMessage(), request);
    }

    @ExceptionHandler(InvalidProviderResponseException.class)
    public ResponseEntity<ApiError> handleInvalidProviderResponse(InvalidProviderResponseException exception,
                                                                  HttpServletRequest request) {
        return error(HttpStatus.BAD_GATEWAY, exception.getMessage(), request);
    }

    @ExceptionHandler(RestClientResponseException.class)
    public ResponseEntity<ApiError> handleProviderHttpError(RestClientResponseException exception,
                                                            HttpServletRequest request) {
        return error(HttpStatus.BAD_GATEWAY, "Vehicle Service trả về lỗi HTTP ngoài hợp đồng", request);
    }

    @ExceptionHandler(RestClientException.class)
    public ResponseEntity<ApiError> handleProviderClientError(RestClientException exception,
                                                              HttpServletRequest request) {
        return error(HttpStatus.BAD_GATEWAY, "Không thể đọc phản hồi hợp lệ từ Vehicle Service", request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException exception,
                                                     HttpServletRequest request) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .orElse("Dữ liệu đầu vào không hợp lệ");
        return error(HttpStatus.BAD_REQUEST, message, request);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleUnreadableBody(HttpMessageNotReadableException exception,
                                                         HttpServletRequest request) {
        return error(HttpStatus.BAD_REQUEST, "Request body không hợp lệ", request);
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<ApiError> handleDatabaseUnavailable(DataAccessException exception,
                                                              HttpServletRequest request) {
        return error(HttpStatus.SERVICE_UNAVAILABLE, "Rental database hiện không khả dụng", request);
    }

    private ResponseEntity<ApiError> error(HttpStatus status, String message,
                                           HttpServletRequest request) {
        return ResponseEntity.status(status).body(new ApiError(
                Instant.now(),
                status.value(),
                status.getReasonPhrase(),
                message,
                request.getRequestURI()
        ));
    }
}
