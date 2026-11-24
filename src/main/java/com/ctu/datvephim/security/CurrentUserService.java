package com.ctu.datvephim.security;

import java.util.Objects;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;

import com.ctu.datvephim.model.KhachHang;
import com.ctu.datvephim.model.NguoiDung;
import com.ctu.datvephim.repository.IGenericRepository;

/**
 * Dịch vụ cung cấp thông tin người dùng đã xác thực từ Spring Security {@link SecurityContextHolder}.
 *
 * Luôn truy vấn lại từ Repository người dùng dùng chung để bảo đảm dữ liệu và trạng thái hoạt động
 * là mới nhất; được dùng chung cho TV1 (tài khoản), TV2 (đặt vé) và TV3 (quản lý đơn).
 */
public class CurrentUserService {

    private final IGenericRepository<NguoiDung, String> nguoiDungRepository;

    /**
     * Khởi tạo dịch vụ tra cứu người dùng hiện tại.
     *
     * @param nguoiDungRepository Repository người dùng dùng chung
     */
    public CurrentUserService(IGenericRepository<NguoiDung, String> nguoiDungRepository) {
        this.nguoiDungRepository = Objects.requireNonNull(
                nguoiDungRepository, "Repository người dùng không được null!");
    }

    /**
     * Lấy đối tượng {@link NguoiDung} đang đăng nhập hiện tại từ Repository.
     *
     * @return người dùng đang hoạt động gắn với phiên hiện tại
     * @throws AuthenticationCredentialsNotFoundException nếu yêu cầu chưa xác thực hoặc tài khoản không hoạt động
     */
    public NguoiDung layNguoiDungHienTai() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            throw new AuthenticationCredentialsNotFoundException("Vui lòng đăng nhập để tiếp tục");
        }

        Object principal = authentication.getPrincipal();
        NguoiDung nguoiDung;
        if (principal instanceof AuthenticatedUser user) {
            nguoiDung = nguoiDungRepository.findById(user.maTaiKhoan())
                    .orElseThrow(() -> new AuthenticationCredentialsNotFoundException("Phiên đăng nhập không hợp lệ"));
        } else if (principal instanceof NguoiDung daXacThuc) {
            nguoiDung = nguoiDungRepository.findById(daXacThuc.getId()).orElse(daXacThuc);
        } else if (principal instanceof UserDetails userDetails) {
            nguoiDung = nguoiDungRepository.findById(userDetails.getUsername())
                    .orElseThrow(() -> new AuthenticationCredentialsNotFoundException("Phiên đăng nhập không hợp lệ"));
        } else if (principal instanceof String maTaiKhoan) {
            nguoiDung = nguoiDungRepository.findById(maTaiKhoan)
                    .orElseThrow(() -> new AuthenticationCredentialsNotFoundException("Phiên đăng nhập không hợp lệ"));
        } else {
            throw new AuthenticationCredentialsNotFoundException("Phiên đăng nhập không hợp lệ");
        }

        if (!nguoiDung.isTaiKhoanHoatDong()) {
            throw new AuthenticationCredentialsNotFoundException("Tài khoản hiện không còn hoạt động");
        }

        return nguoiDung;
    }

    /**
     * Lấy đối tượng {@link KhachHang} đang đăng nhập hiện tại.
     *
     * Dùng cho các chức năng chỉ dành riêng cho vai trò khách hàng như đặt vé, xem lịch sử và hủy đơn.
     *
     * @return khách hàng đang đăng nhập
     * @throws AccessDeniedException nếu người dùng hiện tại không có vai trò khách hàng
     */
    public KhachHang layKhachHangHienTai() {
        NguoiDung nguoiDung = layNguoiDungHienTai();
        if (nguoiDung instanceof KhachHang khachHang) {
            return khachHang;
        }
        throw new AccessDeniedException("Chức năng này chỉ dành cho tài khoản khách hàng");
    }

    /**
     * Lấy mã tài khoản của người dùng đang đăng nhập hiện tại.
     *
     * @return mã định danh tài khoản hiện tại
     */
    public String layMaTaiKhoanHienTai() {
        return layNguoiDungHienTai().getId();
    }
}
