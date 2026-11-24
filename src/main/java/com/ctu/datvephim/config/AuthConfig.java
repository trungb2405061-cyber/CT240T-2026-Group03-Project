package com.ctu.datvephim.config;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.ctu.datvephim.model.NguoiDung;
import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.repository.InMemoryRepository;
import com.ctu.datvephim.security.CurrentUserService;
import com.ctu.datvephim.security.SessionTokenService;
import com.ctu.datvephim.service.AccountIdGenerator;
import com.ctu.datvephim.service.AuthService;

/**
 * Cấu hình Dependency Injection cho tầng tài khoản và xác thực.
 *
 * Đăng ký Repository người dùng dùng chung cùng các Bean AuthService, SessionTokenService,
 * CurrentUserService và AccountIdGenerator để Controller và bộ lọc Spring Security
 * cùng làm việc trên một kho người dùng duy nhất.
 */
@Configuration
public class AuthConfig {

    /**
     * Đăng ký Bean Repository quản lý người dùng (khách hàng và quản lý).
     *
     * @return Repository lưu trữ người dùng trong bộ nhớ
     */
    @Bean
    public IGenericRepository<NguoiDung, String> nguoiDungRepository() {
        return new InMemoryRepository<>();
    }

    /**
     * Đăng ký Bean AuthService tái sử dụng nghiệp vụ tài khoản từ Java Core.
     *
     * @param nguoiDungRepository Repository người dùng dùng chung
     * @return đối tượng AuthService được Spring quản lý
     */
    @Bean
    public AuthService authService(
            @Qualifier("nguoiDungRepository")
            IGenericRepository<NguoiDung, String> nguoiDungRepository) {
        return new AuthService(nguoiDungRepository);
    }

    /**
     * Đăng ký Bean quản lý Bearer Token phiên đăng nhập (thời hạn mặc định 2 giờ).
     *
     * @param nguoiDungRepository Repository người dùng dùng chung
     * @return đối tượng SessionTokenService
     */
    @Bean
    public SessionTokenService sessionTokenService(
            @Qualifier("nguoiDungRepository")
            IGenericRepository<NguoiDung, String> nguoiDungRepository) {
        return new SessionTokenService(nguoiDungRepository);
    }

    /**
     * Đăng ký Bean tra cứu người dùng đang đăng nhập từ Spring Security.
     *
     * @param nguoiDungRepository Repository người dùng dùng chung
     * @return đối tượng CurrentUserService
     */
    @Bean
    public CurrentUserService currentUserService(
            @Qualifier("nguoiDungRepository")
            IGenericRepository<NguoiDung, String> nguoiDungRepository) {
        return new CurrentUserService(nguoiDungRepository);
    }

    /**
     * Đăng ký Bean sinh mã tài khoản khách hàng duy nhất (KH001, KH002, ...).
     *
     * @param nguoiDungRepository Repository người dùng dùng chung
     * @return đối tượng AccountIdGenerator
     */
    @Bean
    public AccountIdGenerator accountIdGenerator(
            @Qualifier("nguoiDungRepository")
            IGenericRepository<NguoiDung, String> nguoiDungRepository) {
        return new AccountIdGenerator(nguoiDungRepository);
    }
}
