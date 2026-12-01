package com.ctu.datvephim.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ctu.datvephim.dto.request.ChangePasswordRequest;
import com.ctu.datvephim.dto.request.UpdateProfileRequest;
import com.ctu.datvephim.dto.response.AccountResponse;
import com.ctu.datvephim.exception.AuthenticationException;
import com.ctu.datvephim.exception.DuplicateKeyException;
import com.ctu.datvephim.exception.EntityNotFoundException;
import com.ctu.datvephim.exception.InvalidRequestParameterException;
import com.ctu.datvephim.exception.ValidationException;
import com.ctu.datvephim.model.NguoiDung;
import com.ctu.datvephim.model.snapshot.AccountSnapshot;
import com.ctu.datvephim.security.CurrentUserService;
import com.ctu.datvephim.security.SessionTokenService;
import com.ctu.datvephim.service.AuthService;

/**
 * REST Controller quản lý hồ sơ và mật khẩu của tài khoản đang đăng nhập ({@code /api/users/me}).
 *
 * Mọi thao tác đều lấy danh tính từ {@link CurrentUserService} (Spring Security),
 * không chấp nhận mã tài khoản của người khác từ client.
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final AuthService authService;
    private final CurrentUserService currentUserService;
    private final SessionTokenService sessionTokenService;

    /**
     * Khởi tạo UserController với các dịch vụ tài khoản và bảo mật.
     *
     * @param authService dịch vụ nghiệp vụ tài khoản Java Core
     * @param currentUserService dịch vụ lấy tài khoản hiện tại từ Spring Security
     * @param sessionTokenService dịch vụ thu hồi phiên khi đổi mật khẩu
     */
    public UserController(
            AuthService authService,
            CurrentUserService currentUserService,
            SessionTokenService sessionTokenService) {
        this.authService = authService;
        this.currentUserService = currentUserService;
        this.sessionTokenService = sessionTokenService;
    }

    /**
     * Xem thông tin hồ sơ của tài khoản đang đăng nhập.
     *
     * @return HTTP 200 OK cùng {@link AccountResponse}
     */
    @GetMapping("/me")
    public ResponseEntity<AccountResponse> xemHoSoHienTai() {
        NguoiDung nguoiDung = currentUserService.layNguoiDungHienTai();
        return ResponseEntity.ok(AccountResponse.from(nguoiDung));
    }

    /**
     * Cập nhật đầy đủ hồ sơ cá nhân của chính tài khoản đang đăng nhập.
     *
     * Không cho phép thay đổi mã tài khoản, vai trò, trạng thái tài khoản hay mật khẩu.
     *
     * @param request thông tin hồ sơ mới
     * @return HTTP 200 OK cùng {@link AccountResponse} sau cập nhật
     * @throws EntityNotFoundException nếu tài khoản không còn tồn tại (HTTP 404)
     * @throws DuplicateKeyException nếu email mới đã thuộc tài khoản khác (HTTP 409)
     * @throws ValidationException nếu dữ liệu email, số điện thoại hoặc ngày sinh sai quy tắc (HTTP 400)
     */
    @PutMapping("/me")
    public ResponseEntity<AccountResponse> capNhatHoSoHienTai(@RequestBody UpdateProfileRequest request)
            throws EntityNotFoundException, DuplicateKeyException, ValidationException {
        if (request == null) {
            throw new InvalidRequestParameterException("Dữ liệu cập nhật hồ sơ không được để trống");
        }
        kiemTraBatBuoc(request.hoTen(), "Họ tên không được để trống");
        kiemTraBatBuoc(request.email(), "Email không được để trống");
        kiemTraBatBuoc(request.soDienThoai(), "Số điện thoại không được để trống");

        String maTaiKhoan = currentUserService.layMaTaiKhoanHienTai();
        AccountSnapshot daCapNhat = authService.capNhatThongTinCaNhanSnapshot(
                maTaiKhoan, request.hoTen(), request.email(), request.soDienThoai(),
                request.ngaySinh(), request.diaChi(), request.gioiTinh());

        return ResponseEntity.ok(AccountResponse.fromSnapshot(daCapNhat));
    }

    /**
     * /**
     * Đổi mật khẩu cho tài khoản hiện tại và vô hiệu hóa các token thuộc phiên bản xác thực trước khi đổi mật khẩu.
     *
     * @param request mật khẩu cũ và mật khẩu mới
     * @return HTTP 204 No Content
     * @throws ValidationException nếu mật khẩu mới không đạt quy tắc hoặc trùng mật khẩu cũ (HTTP 400)
     * @throws AuthenticationException nếu mật khẩu cũ không đúng hoặc tài khoản không hoạt động (HTTP 401)
     * @throws EntityNotFoundException nếu tài khoản không còn tồn tại (HTTP 404)
     */
    @PutMapping("/me/password")
    public ResponseEntity<Void> doiMatKhau(@RequestBody ChangePasswordRequest request)
            throws ValidationException, AuthenticationException, EntityNotFoundException {
        if (request == null) {
            throw new InvalidRequestParameterException("Dữ liệu đổi mật khẩu không được để trống");
        }
        kiemTraBatBuoc(request.matKhauCu(), "Mật khẩu hiện tại không được để trống");
        kiemTraBatBuoc(request.matKhauMoi(), "Mật khẩu mới không được để trống");

        NguoiDung hienTai = currentUserService.layNguoiDungHienTai();
        authService.doiMatKhauTheoMa(hienTai.getId(), request.matKhauCu(), request.matKhauMoi());
        sessionTokenService.donDepTokenLoiThoi(hienTai.getId());

        return ResponseEntity.noContent().build();
    }

    private static void kiemTraBatBuoc(String giaTri, String thongBaoLoi) {
        if (giaTri == null || giaTri.isBlank()) {
            throw new InvalidRequestParameterException(thongBaoLoi);
        }
    }
}
