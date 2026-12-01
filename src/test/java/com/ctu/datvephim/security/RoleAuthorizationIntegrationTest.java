package com.ctu.datvephim.security;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Set;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.method.HandlerMethod;

import com.ctu.datvephim.testutil.AdminApiTestBase;

/**
 * Kiểm thử ma trận phân quyền của các REST API quản lý, đặt vé và ghi đánh giá phim.
 *
 * Sử dụng Spring Security, tài khoản và Bearer Token thực tế.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("authorization-integration-test")
@DirtiesContext(
        classMode = DirtiesContext.ClassMode.AFTER_CLASS
)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@DisplayName("Role Authorization Integration Tests")
class RoleAuthorizationIntegrationTest extends AdminApiTestBase {
    private String managerToken;
    private String customerToken;

    @BeforeAll
    void setUpAccounts() throws Exception {
        managerToken = tokenQuanLy();
        customerToken = tokenKhachHang();
    }

    /**
     * Kiểm tra toàn bộ 23 endpoint quản lý.
     */
    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {

        // Quản lý phim.
        "GET /api/admin/movies",
        "GET /api/admin/movies/P-MATRIX",
        "POST /api/admin/movies",
        "PUT /api/admin/movies/P-MATRIX",
        "POST /api/admin/movies/P-MATRIX/deactivate",
        "POST /api/admin/movies/P-MATRIX/activate",

        // Quản lý phòng.
        "GET /api/admin/rooms",
        "GET /api/admin/rooms/PC-MATRIX",
        "POST /api/admin/rooms",
        "PUT /api/admin/rooms/PC-MATRIX",
        "PUT /api/admin/rooms/PC-MATRIX/status",

        // Quản lý ghế.
        "GET /api/admin/rooms/PC-MATRIX/seats",
        "POST /api/admin/rooms/PC-MATRIX/seats",
        "PUT /api/admin/rooms/PC-MATRIX/seats/G-MATRIX",
        "DELETE /api/admin/rooms/PC-MATRIX/seats/G-MATRIX",

        // Quản lý suất chiếu.
        "GET /api/admin/showtimes",
        "GET /api/admin/showtimes/SC-MATRIX",
        "POST /api/admin/showtimes",
        "PUT /api/admin/showtimes/SC-MATRIX/time",
        "PUT /api/admin/showtimes/SC-MATRIX/price",
        "PUT /api/admin/showtimes/SC-MATRIX/room",
        "PUT /api/admin/showtimes/SC-MATRIX/status",
        "POST /api/admin/showtimes/SC-MATRIX/cancel"
    })
    @DisplayName("Admin endpoints require manager role")
    void adminEndpointsRequireManager(String endpoint) throws Exception {

        // Không có token.
        assertDenied(
                endpoint,
                null,
                401,
                "UNAUTHENTICATED"
        );

        // Token không hợp lệ.
        assertDenied(
                endpoint,
                "invalid-integration-token",
                401,
                "UNAUTHENTICATED"
        );

        // Khách hàng không được truy cập API quản lý.
        assertDenied(
                endpoint,
                customerToken,
                403,
                "FORBIDDEN"
        );

        // Quản lý được phép chuyển request đến Controller.
        assertAllowed(endpoint, managerToken);
    }

    /**
     * Kiểm tra toàn bộ 7 endpoint dành riêng cho khách hàng.
     */
    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {

        // Đặt vé và quản lý đơn.
        "POST /api/bookings",
        "GET /api/bookings/me",
        "GET /api/bookings/HD-MATRIX",
        "POST /api/bookings/HD-MATRIX/cancel",

        // Ghi đánh giá phim.
        "POST /api/movies/P-MATRIX/reviews",
        "PUT /api/reviews/DG-MATRIX",
        "DELETE /api/reviews/DG-MATRIX"
    })
    @DisplayName("Customer endpoints require customer role")
    void customerEndpointsRequireCustomer(String endpoint) throws Exception {

        // Không có token.
        assertDenied(
                endpoint,
                null,
                401,
                "UNAUTHENTICATED"
        );

        // Token không hợp lệ.
        assertDenied(
                endpoint,
                "invalid-integration-token",
                401,
                "UNAUTHENTICATED"
        );

        // Quản lý không được sử dụng nghiệp vụ khách hàng.
        assertDenied(
                endpoint,
                managerToken,
                403,
                "FORBIDDEN"
        );

        // Khách hàng được phép chuyển request đến Controller.
        assertAllowed(endpoint, customerToken);
    }

    /**
     * Tạo request theo HTTP Method và đường dẫn.
     *
     * Dữ liệu rỗng được sử dụng có chủ đích vì lớp này kiểm tra phân quyền, không thực hiện nghiệp vụ ghi.
     */
    private MockHttpServletRequestBuilder buildRequest(String endpoint, String token) {

        String[] parts = endpoint.split(" ", 2);
        HttpMethod method = HttpMethod.valueOf(parts[0]);
        String path = parts[1];
        MockHttpServletRequestBuilder builder = request(method, path);
        if (token != null) {
            builder.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }

        if (HttpMethod.POST.equals(method) || HttpMethod.PUT.equals(method)) {

            builder.contentType(MediaType.APPLICATION_JSON);
            builder.content("{}");
        }

        return builder;
    }

    /**
     * Xác nhận request bị từ chối và trả đúng cấu trúc lỗi REST API.
     */
    private void assertDenied(
            String endpoint,
            String token,
            int expectedStatus,
            String expectedError
    ) throws Exception {

        String path = endpoint.split(" ", 2)[1];

        mockMvc.perform(
                    buildRequest(endpoint, token)
                )
                .andExpect(
                    status().is(expectedStatus)
                )
                .andExpect(
                    jsonPath("$.status")
                        .value(expectedStatus)
                )
                .andExpect(
                    jsonPath("$.error")
                        .value(expectedError)
                )
                .andExpect(
                    jsonPath("$.message").isString()
                )
                .andExpect(
                    jsonPath("$.path").value(path)
                );
    }

    /**
     * Xác nhận request đúng vai trò được chuyển đến một phương thức Controller thực tế.
     */
    private void assertAllowed(String endpoint, String token) throws Exception {

        MvcResult result = mockMvc.perform(
                    buildRequest(endpoint, token)
                )
                .andReturn();

        int actualStatus =
                result.getResponse().getStatus();

        assertInstanceOf(
                HandlerMethod.class,
                result.getHandler(),
                "Không tìm thấy Controller cho " + endpoint
        );

        // Request cố ý dùng mã không tồn tại hoặc body rỗng.
        // Vì vậy 400 và 404 là các kết quả hợp lệ ở đây.
        assertTrue(
                Set.of(200, 400, 404)
                    .contains(actualStatus),

                () -> endpoint
                    + " trả về HTTP "
                    + actualStatus
                    + " ngoài dự kiến"
        );
    }
}