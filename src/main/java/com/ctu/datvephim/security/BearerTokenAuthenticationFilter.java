package com.ctu.datvephim.security;

import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import com.ctu.datvephim.model.NguoiDung;

/**
 * Bộ lọc Spring Security đọc header {@code Authorization: Bearer <token>},
 * xác thực phiên qua {@link SessionTokenService} và nạp {@link AuthenticatedUser}
 * (không chứa mật khẩu hay hash mật khẩu) vào {@link SecurityContextHolder}.
 *
 * Lớp này không gắn {@code @Component} để tránh Spring Boot tự đăng ký lặp thành Servlet Filter;
 * bộ lọc được gắn trực tiếp vào {@code SecurityFilterChain} trong {@code SecurityConfig}.
 */
public class BearerTokenAuthenticationFilter extends OncePerRequestFilter {

    private final SessionTokenService sessionTokenService;

    /**
     * Khởi tạo bộ lọc xác thực Bearer Token.
     *
     * @param sessionTokenService dịch vụ kiểm tra phiên đăng nhập
     */
    public BearerTokenAuthenticationFilter(SessionTokenService sessionTokenService) {
        this.sessionTokenService = Objects.requireNonNull(
                sessionTokenService, "SessionTokenService không được null!");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        if (SecurityContextHolder.getContext().getAuthentication() == null) {
            String authorizationHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
            Optional<String> tokenOpt = SessionTokenService.trichXuatBearerToken(authorizationHeader);

            if (tokenOpt.isPresent()) {
                Optional<NguoiDung> nguoiDungOpt = sessionTokenService.xacThucToken(tokenOpt.get());
                if (nguoiDungOpt.isPresent()) {
                    NguoiDung nguoiDung = nguoiDungOpt.get();
                    AuthenticatedUser principal = new AuthenticatedUser(nguoiDung.getId(), nguoiDung.getVaiTro());
                    SimpleGrantedAuthority quyen = new SimpleGrantedAuthority("ROLE_" + principal.vaiTro());
                    UsernamePasswordAuthenticationToken authentication =
                            UsernamePasswordAuthenticationToken.authenticated(principal, null, List.of(quyen));
                    authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                    SecurityContext context = SecurityContextHolder.createEmptyContext();
                    context.setAuthentication(authentication);
                    SecurityContextHolder.setContext(context);
                }
            }
        }

        filterChain.doFilter(request, response);
    }
}
