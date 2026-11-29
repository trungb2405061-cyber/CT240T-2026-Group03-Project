package com.ctu.datvephim.exception.handler;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.test.web.servlet.MockMvc;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ctu.datvephim.exception.AdminOperationNotAllowedException;
import com.ctu.datvephim.exception.EntityNotFoundException;
import com.ctu.datvephim.exception.InvalidRequestParameterException;
import com.ctu.datvephim.exception.ReviewNotAllowedException;
import com.ctu.datvephim.exception.ScheduleConflictException;
import com.ctu.datvephim.exception.ValidationException;
import com.ctu.datvephim.exception.AuthenticationException;
import com.ctu.datvephim.exception.BookingNotAllowedException;
import com.ctu.datvephim.exception.DuplicateKeyException;
import com.ctu.datvephim.exception.SeatUnavailableException;

/**
 * Kiểm thử bộ xử lý lỗi HTTP dùng chung.
 *
 * Controller giả bên dưới chỉ được sử dụng trong môi trường kiểm thử.
 */
@WebMvcTest(controllers = GlobalExceptionHandlerTest.TestController.class)
@AutoConfigureMockMvc(addFilters = false)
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
        
		@GetMapping("/authentication")
		public String authentication() throws AuthenticationException {
		    throw new AuthenticationException("Email hoặc mật khẩu không đúng!");
		}
		
		@GetMapping("/authentication-locked")
		public String authenticationLocked() throws AuthenticationException {
		    throw new AuthenticationException("Tài khoản hiện không thể đăng nhập!");
		}
		
		@GetMapping("/duplicate")
		public String duplicate() throws DuplicateKeyException {
		    throw new DuplicateKeyException("Email đã tồn tại");
		}
		
		@GetMapping("/seat-unavailable")
		public String seatUnavailable() throws SeatUnavailableException {
		    throw new SeatUnavailableException("Ghế G01 đã được đặt");
		}
		
		@GetMapping("/booking-not-allowed")
		public String bookingNotAllowed() throws BookingNotAllowedException {
		    throw new BookingNotAllowedException("Suất chiếu đã bắt đầu");
		}

		@GetMapping("/unauthenticated-in-controller")
		public String unauthenticatedInController() {
		    throw new AuthenticationCredentialsNotFoundException("Chưa có phiên hợp lệ");
		}

		@GetMapping("/access-denied-in-controller")
		public String accessDeniedInController() {
		    throw new AccessDeniedException("Chỉ dành cho vai trò phù hợp");
		}

		@GetMapping("/schedule-conflict")
		public String scheduleConflict() throws ScheduleConflictException {
		    throw new ScheduleConflictException("Phòng chiếu đã có suất chiếu trùng thời gian.");
		}

		@GetMapping("/admin-not-allowed")
		public String adminNotAllowed() {
		    throw new AdminOperationNotAllowedException("Không thể ngừng kinh doanh phim vì còn suất chiếu.");
		}

		@GetMapping("/review-not-allowed")
		public String reviewNotAllowed() throws ReviewNotAllowedException {
		    throw new ReviewNotAllowedException("Khách hàng chưa đủ điều kiện đánh giá phim này.");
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
    
	@Test
	@DisplayName("TC08: Sai thông tin đăng nhập trả HTTP 401")
	void tc08_authentication() throws Exception {
	    mockMvc.perform(get("/api/test-errors/authentication"))
	    .andExpect(status().isUnauthorized())
	    .andExpect(jsonPath("$.status").value(401))
	    .andExpect(jsonPath("$.error").value("INVALID_CREDENTIALS"))
	    .andExpect(jsonPath("$.message").value("Thông tin đăng nhập không hợp lệ"))
	    .andExpect(jsonPath("$.path").value("/api/test-errors/authentication"));
	}
	
	@Test
	@DisplayName("TC09: Không tiết lộ tài khoản bị khóa")
	void tc09_authenticationLocked() throws Exception {
	    mockMvc.perform(get("/api/test-errors/authentication-locked"))
	    .andExpect(status().isUnauthorized())
	    .andExpect(jsonPath("$.error").value("INVALID_CREDENTIALS"))
	    .andExpect(jsonPath("$.message").value("Thông tin đăng nhập không hợp lệ"));
	}
	
	@Test
	@DisplayName("TC10: DuplicateKeyException trả HTTP 409")
	void tc10_duplicateKey() throws Exception {
	    mockMvc.perform(get("/api/test-errors/duplicate"))
	    .andExpect(status().isConflict())
	    .andExpect(jsonPath("$.status").value(409))
	    .andExpect(jsonPath("$.error").value("DUPLICATE_RESOURCE"))
	    .andExpect(jsonPath("$.message").value("Email đã tồn tại"))
	    .andExpect(jsonPath("$.path").value("/api/test-errors/duplicate"));
	}
	
	@Test
	@DisplayName("TC11: SeatUnavailableException trả HTTP 409")
	void tc11_seatUnavailable() throws Exception {
	    mockMvc.perform(get("/api/test-errors/seat-unavailable"))
	    .andExpect(status().isConflict())
	    .andExpect(jsonPath("$.status").value(409))
	    .andExpect(jsonPath("$.error").value("SEAT_UNAVAILABLE"))
	    .andExpect(jsonPath("$.message").value("Ghế G01 đã được đặt"));
	}
	
	@Test
	@DisplayName("TC12: BookingNotAllowedException trả HTTP 409")
	void tc12_bookingNotAllowed() throws Exception {
	    mockMvc.perform(get("/api/test-errors/booking-not-allowed"))
	    .andExpect(status().isConflict())
	    .andExpect(jsonPath("$.status").value(409))
	    .andExpect(jsonPath("$.error").value("BOOKING_NOT_ALLOWED"))
	    .andExpect(jsonPath("$.message").value("Suất chiếu đã bắt đầu"));
	}
	
	@Test
	@DisplayName("TC13: Đường dẫn lỗi không chứa Query String")
	void tc13_errorPathWithoutQueryString() throws Exception {
	    mockMvc.perform(get("/api/test-errors/seat-unavailable").param("debug", "true"))
	    .andExpect(status().isConflict())
	    .andExpect(jsonPath("$.path").value("/api/test-errors/seat-unavailable"));
	}

	@Test
	@DisplayName("D19 (BE-05): Ngoại lệ xác thực Spring Security trong Controller trả HTTP 401 UNAUTHENTICATED")
	void d19_springSecurityAuthenticationInController() throws Exception {
	    mockMvc.perform(get("/api/test-errors/unauthenticated-in-controller"))
	    .andExpect(status().isUnauthorized())
	    .andExpect(jsonPath("$.status").value(401))
	    .andExpect(jsonPath("$.error").value("UNAUTHENTICATED"))
	    .andExpect(jsonPath("$.message").value("Vui lòng đăng nhập để tiếp tục"))
	    .andExpect(jsonPath("$.path").value("/api/test-errors/unauthenticated-in-controller"));
	}

	@Test
	@DisplayName("D20 (BE-05): AccessDeniedException trong Controller trả HTTP 403 FORBIDDEN")
	void d20_accessDeniedInController() throws Exception {
	    mockMvc.perform(get("/api/test-errors/access-denied-in-controller"))
	    .andExpect(status().isForbidden())
	    .andExpect(jsonPath("$.status").value(403))
	    .andExpect(jsonPath("$.error").value("FORBIDDEN"))
	    .andExpect(jsonPath("$.message").value("Bạn không có quyền truy cập tài nguyên này"))
	    .andExpect(jsonPath("$.path").value("/api/test-errors/access-denied-in-controller"));
	}

	@Test
	@DisplayName("D21 (BE-05): ScheduleConflictException trả HTTP 409 SCHEDULE_CONFLICT")
	void d21_scheduleConflict() throws Exception {
	    mockMvc.perform(get("/api/test-errors/schedule-conflict"))
	    .andExpect(status().isConflict())
	    .andExpect(jsonPath("$.status").value(409))
	    .andExpect(jsonPath("$.error").value("SCHEDULE_CONFLICT"))
	    .andExpect(jsonPath("$.message").value("Phòng chiếu đã có suất chiếu trùng thời gian."))
	    .andExpect(jsonPath("$.path").value("/api/test-errors/schedule-conflict"));
	}

	@Test
	@DisplayName("AdminOperationNotAllowedException trả HTTP 409 ADMIN_OPERATION_NOT_ALLOWED")
	void adminOperationNotAllowed() throws Exception {
	    mockMvc.perform(get("/api/test-errors/admin-not-allowed"))
	    .andExpect(status().isConflict())
	    .andExpect(jsonPath("$.status").value(409))
	    .andExpect(jsonPath("$.error").value("ADMIN_OPERATION_NOT_ALLOWED"))
	    .andExpect(jsonPath("$.message").value("Không thể ngừng kinh doanh phim vì còn suất chiếu."));
	}

	@Test
	@DisplayName("ReviewNotAllowedException (kế thừa BookingNotAllowedException) trả HTTP 409 REVIEW_NOT_ALLOWED")
	void reviewNotAllowed() throws Exception {
	    mockMvc.perform(get("/api/test-errors/review-not-allowed"))
	    .andExpect(status().isConflict())
	    .andExpect(jsonPath("$.status").value(409))
	    .andExpect(jsonPath("$.error").value("REVIEW_NOT_ALLOWED"))
	    .andExpect(jsonPath("$.message").value("Khách hàng chưa đủ điều kiện đánh giá phim này."));
	}
}
