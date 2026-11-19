package com.ctu.datvephim.exception.handler;

import java.util.logging.Level;
import java.util.logging.Logger;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;

import org.springframework.web.servlet.mvc.method.annotation .ResponseEntityExceptionHandler;

import com.ctu.datvephim.dto.response.ApiErrorResponse;
import com.ctu.datvephim.exception.EntityNotFoundException;
import com.ctu.datvephim.exception.InvalidRequestParameterException;
import com.ctu.datvephim.exception.ValidationException;

/**
 * Bộ xử lý ngoại lệ tập trung cho REST API.
 *
 * Chuyển các exception thành HTTP Response với cấu trúc ApiErrorResponse thống nhất.
 *
 * Không thay đổi logic xử lý nghiệp vụ trong Service.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOGGER = Logger.getLogger(GlobalExceptionHandler.class.getName());

    /**
     * 1. Xử lý tham số HTTP không hợp lệ.
     *
     * Ví dụ: keyword rỗng hoặc sort sai.
     */
    @ExceptionHandler(InvalidRequestParameterException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidParameter(InvalidRequestParameterException ex, HttpServletRequest request) {
        return taoResponse(HttpStatus.BAD_REQUEST, "INVALID_PARAMETER", ex.getMessage(), request);
    }

    /**
     * 2. Xử lý lỗi kiểm tra dữ liệu đầu vào do Java Core báo về.
     */
    @ExceptionHandler(ValidationException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(ValidationException ex, HttpServletRequest request) {
        return taoResponse(HttpStatus.BAD_REQUEST, "INVALID_PARAMETER", ex.getMessage(), request);
    }

    /**
     * 3. Xử lý không tìm thấy đối tượng.
     *
     * Ví dụ: phim hoặc suất chiếu không tồn tại.
     */
    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleNotFound(EntityNotFoundException ex, HttpServletRequest request) {
        return taoResponse(HttpStatus.NOT_FOUND, "NOT_FOUND", ex.getMessage(), request);
    }

    /**
     * 4. Xử lý lỗi hệ thống ngoài dự kiến.
     *
     * Chỉ ghi chi tiết lỗi vào log.
     * Không trả stack trace cho client.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpected(Exception ex, HttpServletRequest request) {
        LOGGER.log(Level.SEVERE, "Lỗi hệ thống khi xử lý REST API", ex);
        return taoResponse(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Đã xảy ra lỗi hệ thống", request);
    }

    /**
     * 5. Chuẩn hóa những lỗi HTTP do Spring MVC tự phát hiện, giữ nguyên HTTP Status.
     *
     * Ví dụ:
     * - 400: Request không hợp lệ.
     * - 404: URL không tồn tại.
     * - 405: Phương thức HTTP không được hỗ trợ.
     */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        int status = statusCode.value();
        String error;
        String message;
        
        switch (status) {
            case 400:
                error = "INVALID_PARAMETER";
                message = "Yêu cầu không hợp lệ";
                break;

            case 404:
                error = "NOT_FOUND";
                message = "Không tìm thấy tài nguyên yêu cầu";
                break;

            case 405:
                error = "METHOD_NOT_ALLOWED";
                message = "Phương thức HTTP không được hỗ trợ";
                break;

            default:
                if (statusCode.is5xxServerError()) {
                    error = "INTERNAL_ERROR";
                    message = "Đã xảy ra lỗi hệ thống";
                    LOGGER.log(Level.SEVERE, "Lỗi Spring MVC", ex);
                } else {
                    error = "HTTP_ERROR";
                    message = "Không thể xử lý yêu cầu HTTP";
                }
                break;
        }

        String path = layDuongDan(request);

        ApiErrorResponse response = new ApiErrorResponse(status, error, message, path);
        return new ResponseEntity<>(response, headers, statusCode);
    }

    /**
     * Hàm dùng chung để tạo HTTP Response.
     */
    private ResponseEntity<ApiErrorResponse> taoResponse(HttpStatus status, String error, String message, HttpServletRequest request) {
        ApiErrorResponse response = new ApiErrorResponse(status.value(), error, message, request.getRequestURI());
        return ResponseEntity.status(status).body(response);
    }

    /**
     * Lấy đường dẫn của HTTP Request, không bao gồm Query String.
     */
    private String layDuongDan(WebRequest request) {
        if (request instanceof ServletWebRequest servletRequest) 
            return servletRequest.getRequest().getRequestURI();      
        return "";
    }
}
