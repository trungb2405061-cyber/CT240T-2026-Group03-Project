package com.ctu.datvephim.exception.handler;

import static org.springframework.test.web.servlet.request
        .MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request
        .MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result
        .MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result
        .MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;

import org.springframework.test.web.servlet.MockMvc;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ctu.datvephim.exception.EntityNotFoundException;
import com.ctu.datvephim.exception.InvalidRequestParameterException;
import com.ctu.datvephim.exception.ValidationException;

/**
 * Kiểm thử bộ xử lý lỗi HTTP dùng chung.
 *
 * Controller giả bên dưới chỉ được sử dụng trong môi trường kiểm thử.
 */
@WebMvcTest(controllers = GlobalExceptionHandlerTest.TestController.class)
@Import({
	GlobalExceptionHandler.class,
	GlobalExceptionHandlerTest.TestController.class
})
class GlobalExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    /**
     * Controller giả lập các ngoại lệ để kiểm tra GlobalExceptionHandler.
     */
    @RestController
    @RequestMapping("/api/test-errors")
    public static class TestController {
        @GetMapping("/invalid")
        public String invalid() {
            throw new InvalidRequestParameterException("Tham số sort chỉ chấp nhận time hoặc price");
        }

        @GetMapping("/validation")
        public String validation() throws ValidationException {
            throw new ValidationException("Dữ liệu đầu vào không hợp lệ");
        }

        @GetMapping("/not-found")
        public String notFound() throws EntityNotFoundException {
            throw new EntityNotFoundException("Không tìm thấy phim P999");
        }

        @GetMapping("/unexpected")
        public String unexpected() {
            throw new IllegalStateException("Chi tiết lỗi nội bộ cần được bảo vệ");
        }

        @GetMapping("/illegal-argument")
        public String illegalArgument() {
            throw new IllegalArgumentException("Lỗi lập trình nội bộ");
        }

        @GetMapping("/ok")
        public String ok() {
            return "OK";
        }
    }

    @Test
    @DisplayName("TC01: Tham số API sai trả HTTP 400")
    void tc01_invalidParameter() throws Exception {
        mockMvc.perform(get("/api/test-errors/invalid").param("sort", "abc"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.error").value("INVALID_PARAMETER"))
        .andExpect(jsonPath("$.message").value("Tham số sort chỉ chấp nhận time hoặc price"))
        .andExpect(jsonPath("$.path").value("/api/test-errors/invalid"));
    }

    @Test
    @DisplayName("TC02: ValidationException trả HTTP 400")
    void tc02_validation() throws Exception {
        mockMvc.perform(get("/api/test-errors/validation"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error").value("INVALID_PARAMETER"));
    }

    @Test
    @DisplayName("TC03: Không tìm thấy đối tượng trả HTTP 404")
    void tc03_notFound() throws Exception {
        mockMvc.perform(get("/api/test-errors/not-found"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.status").value(404))
        .andExpect(jsonPath("$.error").value("NOT_FOUND"))
        .andExpect(jsonPath("$.message").value("Không tìm thấy phim P999"))
        .andExpect(jsonPath("$.path").value("/api/test-errors/not-found"));
    }

    @Test
    @DisplayName("TC04: Lỗi hệ thống trả 500 và không lộ chi tiết")
    void tc04_unexpected() throws Exception {
        mockMvc.perform(get("/api/test-errors/unexpected"))
        .andExpect(status().isInternalServerError())
        .andExpect(jsonPath("$.status").value(500))
        .andExpect(jsonPath("$.error").value("INTERNAL_ERROR"))
        .andExpect(jsonPath("$.message").value("Đã xảy ra lỗi hệ thống"))
        .andExpect(jsonPath("$.path").value("/api/test-errors/unexpected"));
    }

    @Test
    @DisplayName("TC05: IllegalArgumentException bất ngờ không tự thành HTTP 400")
    void tc05_illegalArgument() throws Exception {
        mockMvc.perform(get("/api/test-errors/illegal-argument"))
        .andExpect(status().isInternalServerError())
        .andExpect(jsonPath("$.error").value("INTERNAL_ERROR"));
    }

    @Test
    @DisplayName("TC06: Sai HTTP Method trả 405")
    void tc06_methodNotAllowed() throws Exception {
        mockMvc.perform(post("/api/test-errors/ok"))
        .andExpect(status().isMethodNotAllowed())
        .andExpect(jsonPath("$.status").value(405))
        .andExpect(jsonPath("$.error").value("METHOD_NOT_ALLOWED"));
    }

    @Test
    @DisplayName("TC07: URL không tồn tại trả 404")
    void tc07_urlNotFound() throws Exception {
        mockMvc.perform(get("/api/test-errors/khong-ton-tai"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.error").value("NOT_FOUND"));
    }
}
