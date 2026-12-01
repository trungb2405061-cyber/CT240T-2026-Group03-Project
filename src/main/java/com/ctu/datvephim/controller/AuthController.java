package com.ctu.datvephim.controller;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ctu.datvephim.dto.request.LoginRequest;
import com.ctu.datvephim.dto.request.RegisterRequest;
import com.ctu.datvephim.dto.response.AccountResponse;
import com.ctu.datvephim.dto.response.LoginResponse;
import com.ctu.datvephim.exception.AuthenticationException;
import com.ctu.datvephim.exception.DuplicateKeyException;
import com.ctu.datvephim.exception.InvalidRequestParameterException;
import com.ctu.datvephim.exception.ValidationException;
import com.ctu.datvephim.model.KhachHang;
import com.ctu.datvephim.security.SessionTokenService;
import com.ctu.datvephim.service.AccountIdGenerator;
import com.ctu.datvephim.service.AuthService;
import com.ctu.datvephim.service.AuthService.KetQuaXacThuc;

/**
 * REST Controller cung cấp các API đăng ký khách hàng, đăng nhập và đăng xuất.
 *
 * Mọi lỗi nghiệp vụ ({@link ValidationException}, {@link DuplicateKeyException},
 * {@link AuthenticationException}) và lỗi đầu vào HTTP ({@link InvalidRequestParameterException})
 * đều được xử lý tập trung tại {@code GlobalExceptionHandler}.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final SessionTokenService sessionTokenService;
    private final AccountIdGenerator accountIdGenerator;

    /**
     * Khởi tạo AuthController với các dịch vụ xác thực do Spring quản lý.
     *
     * @param authService dịch vụ nghiệp vụ tài khoản Java Core
     * @param sessionTokenService dịch vụ quản lý Bearer Token phiên đăng nhập
     * @param accountIdGenerator bộ sinh mã khách hàng duy nhất ở backend
     */
    public AuthController(
            AuthService authService,
            SessionTokenService sessionTokenService,
            AccountIdGenerator accountIdGenerator) {
        this.authService = authService;
        this.sessionTokenService = sessionTokenService;
        this.accountIdGenerator = accountIdGenerator;
    }

    /**
     * Đăng ký tài khoản khách hàng mới (công khai).
     *
     * Mã tài khoản được sinh duy nhất ở backend ({@code KH001}, {@code KH002}, ...)
     * và chỉ cho phép tạo vai trò {@code KHACH_HANG}.
     *
     * @param request dữ liệu đăng ký khách hàng
     * @return HTTP 201 Created cùng {@link AccountResponse} không chứa mật khẩu
     * @throws DuplicateKeyException nếu email đã được sử dụng (HTTP 409)
     * @throws ValidationException nếu email, mật khẩu, số điện thoại hoặc ngày sinh sai quy tắc (HTTP 400)
     */
    @PostMapping("/register")
    public ResponseEntity<AccountResponse> dangKy(@RequestBody RegisterRequest request)
            throws DuplicateKeyException, ValidationException {
        if (request == null) {
            throw new InvalidRequestParameterException("Dữ liệu đăng ký không được để trống");
        }
        kiemTraBatBuoc(request.hoTen(), "Họ tên không được để trống");
        kiemTraBatBuoc(request.email(), "Email không được để trống");
        kiemTraBatBuoc(request.matKhau(), "Mật khẩu không được để trống");
        kiemTraBatBuoc(request.soDienThoai(), "Số điện thoại không được để trống");

        String maTaiKhoan = accountIdGenerator.taoMaKhachHang();
        KhachHang khachHang = authService.dangKy(
                maTaiKhoan,
                request.matKhau(),
                request.hoTen(),
                request.email(),
                request.soDienThoai(),
                request.ngaySinh(),
                request.diaChi(),
                request.gioiTinh());

        return ResponseEntity.status(HttpStatus.CREATED).body(AccountResponse.from(khachHang));
    }

    /**
     * Đăng nhập tài khoản và cấp Bearer Token ngẫu nhiên có thời hạn 2 giờ (công khai).
     *
     * @param request email và mật khẩu đăng nhập
     * @return HTTP 200 OK cùng {@link LoginResponse}
     * @throws ValidationException nếu email hoặc mật khẩu sai định dạng (HTTP 400)
     * @throws AuthenticationException nếu sai thông tin đăng nhập hoặc tài khoản bị khóa (HTTP 401)
     */
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> dangNhap(@RequestBody LoginRequest request)
            throws ValidationException, AuthenticationException {
        if (request == null) {
            throw new InvalidRequestParameterException("Dữ liệu đăng nhập không được để trống");
        }
        kiemTraBatBuoc(request.email(), "Email không được để trống");
        kiemTraBatBuoc(request.matKhau(), "Mật khẩu không được để trống");

        KetQuaXacThuc ketQua = authService.xacThucDangNhap(request.email(), request.matKhau());
        String accessToken = sessionTokenService.taoTokenSauXacThuc(ketQua);
        LoginResponse response = LoginResponse.of(
                accessToken, sessionTokenService.getThoiHanGiay(), ketQua.nguoiDung());

        return ResponseEntity.ok(response);
    }

    /**
     * Đăng xuất và thu hồi ngay Bearer Token đang sử dụng (yêu cầu đăng nhập).
     *
     * @param authorizationHeader header {@code Authorization: Bearer <token>}
     * @return HTTP 204 No Content
     */
    @PostMapping("/logout")
    public ResponseEntity<Void> dangXuat(
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorizationHeader) {
        SessionTokenService.trichXuatBearerToken(authorizationHeader)
                .ifPresent(sessionTokenService::thuHoiToken);
        return ResponseEntity.noContent().build();
    }

    private static void kiemTraBatBuoc(String giaTri, String thongBaoLoi) {
        if (giaTri == null || giaTri.isBlank()) {
            throw new InvalidRequestParameterException(thongBaoLoi);
        }
    }
}
