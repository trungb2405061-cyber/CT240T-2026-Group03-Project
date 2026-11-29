package com.ctu.datvephim.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.ctu.datvephim.dto.response.ApiErrorResponse;
import com.ctu.datvephim.security.BearerTokenAuthenticationFilter;
import com.ctu.datvephim.security.SessionTokenService;

import tools.jackson.databind.ObjectMapper;

/**
 * Cấu hình Spring Security cho REST API stateless sử dụng Bearer Token.
 *
 * Quy tắc phân quyền Bước III:
 * - Công khai: tra cứu phim, tra cứu suất chiếu, xem tình trạng ghế, đăng ký và đăng nhập.
 * - Yêu cầu đăng nhập (KHACH_HANG hoặc QUAN_LY): đăng xuất, xem/cập nhật hồ sơ và đổi mật khẩu.
 * - Chỉ vai trò KHACH_HANG: tạo đơn, xem lịch sử/chi tiết và hủy đơn đặt vé.
 * - Lỗi 401 và 403 trong Filter Chain trả JSON theo đúng cấu trúc {@link ApiErrorResponse}.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final SessionTokenService sessionTokenService;
    private final ObjectMapper objectMapper;

    /**
     * Khởi tạo cấu hình bảo mật.
     *
     * @param sessionTokenService dịch vụ xác thực Bearer Token
     * @param objectMapper bộ chuyển đổi JSON dùng để ghi phản hồi lỗi chuẩn
     */
    public SecurityConfig(SessionTokenService sessionTokenService, ObjectMapper objectMapper) {
        this.sessionTokenService = sessionTokenService;
        this.objectMapper = objectMapper;
    }

    /**
     * Cấu hình chuỗi bộ lọc bảo mật cho toàn bộ REST API.
     *
     * @param http đối tượng cấu hình HttpSecurity
     * @return SecurityFilterChain đã cấu hình
     * @throws Exception nếu quá trình cấu hình gặp lỗi
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        BearerTokenAuthenticationFilter bearerFilter =
                new BearerTokenAuthenticationFilter(sessionTokenService);

        http
            // REST API stateless dùng Authorization Bearer header (không dùng cookie session)
            .csrf(AbstractHttpConfigurer::disable)
            .httpBasic(AbstractHttpConfigurer::disable)
            .formLogin(AbstractHttpConfigurer::disable)
            .logout(AbstractHttpConfigurer::disable)
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
            	    // Tài nguyên giao diện tĩnh - Bước IV
            	    .requestMatchers(
            	            HttpMethod.GET,
            	            "/",
            	            "/index.html",
            	            "/pages/**",
            	            "/css/**",
            	            "/js/**",
            	            "/images/**",
            	            "/favicon.ico"
            	    ).permitAll()
            	    // API công khai Bước I, II và xem ghế Bước III
            	    .requestMatchers(
            	            HttpMethod.GET,
            	            "/api/movies",
            	            "/api/movies/*"
            	    ).permitAll()
            	    .requestMatchers(
            	            HttpMethod.GET,
            	            "/api/movies/*/showtimes"
            	    ).permitAll()
            	    .requestMatchers(
            	            HttpMethod.GET,
            	            "/api/showtimes/available",
            	            "/api/showtimes/*",
            	            "/api/showtimes/*/seats"
            	    ).permitAll()
            	    // API đăng ký và đăng nhập công khai
            	    .requestMatchers(
            	            HttpMethod.POST,
            	            "/api/auth/register",
            	            "/api/auth/login"
            	    ).permitAll()
            	    // API yêu cầu đăng nhập
            	    // KHACH_HANG hoặc QUAN_LY
            	    .requestMatchers(
            	            HttpMethod.POST,
            	            "/api/auth/logout"
            	    ).authenticated()
            	    .requestMatchers(
            	            "/api/users/me",
            	            "/api/users/me/**"
            	    ).authenticated()
            	    // API đặt vé và quản lý đơn chỉ dành cho khách hàng
            	    .requestMatchers(
            	            "/api/bookings",
            	            "/api/bookings/**"
            	    ).hasRole("KHACH_HANG")
            	    // API đánh giá phim - Bước V
            	    .requestMatchers(
            	            HttpMethod.GET,
            	            "/api/movies/*/reviews"
            	    ).permitAll()
            	    .requestMatchers(
            	            HttpMethod.POST,
            	            "/api/movies/*/reviews"
            	    ).hasRole("KHACH_HANG")
            	    .requestMatchers(
            	            HttpMethod.PUT,
            	            "/api/reviews/*"
            	    ).hasRole("KHACH_HANG")
            	    .requestMatchers(
            	            HttpMethod.DELETE,
            	            "/api/reviews/*"
            	    ).hasRole("KHACH_HANG")
            	    // API quản trị chỉ dành cho QUAN_LY - Bước V
            	    .requestMatchers(
            	            "/api/admin",
            	            "/api/admin/**"
            	    ).hasRole("QUAN_LY")
            	    // Mặc định các endpoint khác yêu cầu xác thực
            	    .anyRequest().authenticated()
            	)
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(authenticationEntryPoint())
                .accessDeniedHandler(accessDeniedHandler())
            )
            .addFilterBefore(bearerFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    /**
     * Xử lý yêu cầu chưa xác thực hoặc token sai/hết hạn trong Spring Security Filter Chain.
     *
     * @return AuthenticationEntryPoint trả HTTP 401 với mã lỗi UNAUTHENTICATED
     */
    @Bean
    public AuthenticationEntryPoint authenticationEntryPoint() {
        return (request, response, authException) -> ghiLoiJson(
                request,
                response,
                HttpStatus.UNAUTHORIZED,
                "UNAUTHENTICATED",
                "Vui lòng đăng nhập để tiếp tục");
    }

    /**
     * Xử lý yêu cầu không đủ quyền truy cập trong Spring Security Filter Chain.
     *
     * @return AccessDeniedHandler trả HTTP 403 với mã lỗi FORBIDDEN
     */
    @Bean
    public AccessDeniedHandler accessDeniedHandler() {
        return (request, response, accessDeniedException) -> ghiLoiJson(
                request,
                response,
                HttpStatus.FORBIDDEN,
                "FORBIDDEN",
                "Bạn không có quyền truy cập tài nguyên này");
    }

    /**
     * Vô hiệu hóa UserDetailsService mặc định sinh mật khẩu ngẫu nhiên của Spring Boot
     * vì hệ thống xác thực thông qua AuthService và Bearer Token.
     *
     * @return UserDetailsService tối giản không tạo tài khoản mặc định
     */
    @Bean
    public UserDetailsService userDetailsService() {
        return username -> {
            throw new UsernameNotFoundException("Không hỗ trợ xác thực mặc định qua UserDetailsService");
        };
    }

    private void ghiLoiJson(
            HttpServletRequest request,
            HttpServletResponse response,
            HttpStatus status,
            String error,
            String message) throws IOException {
        response.setStatus(status.value());
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        ApiErrorResponse body = new ApiErrorResponse(
                status.value(),
                error,
                message,
                request.getRequestURI());
        objectMapper.writeValue(response.getWriter(), body);
    }
}
