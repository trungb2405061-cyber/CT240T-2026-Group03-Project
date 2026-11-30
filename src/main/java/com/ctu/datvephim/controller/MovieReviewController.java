package com.ctu.datvephim.controller;

import java.util.List;
import java.util.Objects;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ctu.datvephim.concurrent.BookingOperationCoordinator;

import com.ctu.datvephim.dto.request.ReviewRequest;
import com.ctu.datvephim.dto.response.ReviewResponse;

import com.ctu.datvephim.exception.BookingNotAllowedException;
import com.ctu.datvephim.exception.DuplicateKeyException;
import com.ctu.datvephim.exception.EntityNotFoundException;
import com.ctu.datvephim.exception.InvalidRequestParameterException;
import com.ctu.datvephim.exception.ReviewOwnershipException;

import com.ctu.datvephim.model.DanhGiaPhim;
import com.ctu.datvephim.model.KhachHang;
import com.ctu.datvephim.model.NguoiDung;

import com.ctu.datvephim.security.CurrentUserService;

import com.ctu.datvephim.service.DanhGiaService;
import com.ctu.datvephim.service.MovieService;

/**
 * REST Controller cung cấp các API đánh giá phim.
 *
 * API đọc được truy cập công khai.
 * API tạo, sửa và xóa chỉ dành cho KHACH_HANG.
 *
 * Nghiệp vụ được thực hiện thông qua DanhGiaService và cơ chế phối hợp xử lý đồng thời dùng chung.
 */
@RestController
@RequestMapping("/api")
public class MovieReviewController {

    private final DanhGiaService danhGiaService;
    private final MovieService movieService;
    private final CurrentUserService currentUserService;
    private final BookingOperationCoordinator coordinator;

    /**
     * Khởi tạo Controller thông qua Constructor Injection.
     */
    public MovieReviewController(
            DanhGiaService danhGiaService,
            MovieService movieService,
            CurrentUserService currentUserService,
            BookingOperationCoordinator coordinator) {

        this.danhGiaService = Objects.requireNonNull(
                danhGiaService,
                "DanhGiaService không được null!");

        this.movieService = Objects.requireNonNull(
                movieService,
                "MovieService không được null!");

        this.currentUserService = Objects.requireNonNull(
                currentUserService,
                "CurrentUserService không được null!");

        this.coordinator = Objects.requireNonNull(
                coordinator,
                "BookingOperationCoordinator không được null!");
    }

    // =====================================================
    // 1. XEM DANH SÁCH ĐÁNH GIÁ CỦA PHIM
    // GET /api/movies/{maPhim}/reviews
    // =====================================================

    /**
     * Lấy danh sách đánh giá của một phim đang được công khai.
     *
     * Nếu chưa có đánh giá, trả danh sách rỗng.
     * Nếu khách hàng đã xác thực, xác định đánh giá của họ.
     */
    @GetMapping("/movies/{maPhim}/reviews")
    public ResponseEntity<List<ReviewResponse>> layDanhSachDanhGia(
            @PathVariable("maPhim") String maPhim)
            throws EntityNotFoundException {

        String maPhimHopLe = kiemTraMaBatBuoc(
                maPhim, "Mã phim");

        List<ReviewResponse> ketQua;

        // Giữ ổn định dữ liệu phim và đánh giá trong lúc đọc.
        try (BookingOperationCoordinator.LockLease ignored =
                coordinator.chiemKhoaDoc()) {

            // Kiểm tra phim tồn tại và đang kinh doanh.
            movieService.timPhimDangKinhDoanhTheoMa(
                    maPhimHopLe);

            // Token là tùy chọn đối với API công khai.
            String maKhachHangHienTai =
                    layMaKhachHangNeuCo();

            // Giữ nguyên thứ tự sắp xếp do Service cung cấp.
            ketQua = danhGiaService
                    .layDanhGiaTheoPhim(maPhimHopLe)
                    .stream()
                    .map(danhGia -> ReviewResponse.from(
                            danhGia,
                            maKhachHangHienTai))
                    .toList();
        }

        // Response có cuaToi phụ thuộc vào phiên đăng nhập.
        // Không cho phép lưu vào bộ nhớ đệm dùng chung.
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .varyBy(HttpHeaders.AUTHORIZATION)
                .body(ketQua);
    }

    // =====================================================
    // 2. GỬI ĐÁNH GIÁ MỚI
    // POST /api/movies/{maPhim}/reviews
    // =====================================================

    /**
     * Gửi đánh giá phim bằng tài khoản khách hàng hiện tại.
     *
     * DanhGiaService chịu trách nhiệm kiểm tra vé, suất chiếu, đánh giá trùng và cập nhật thống kê.
     */
    @PostMapping("/movies/{maPhim}/reviews")
    public ResponseEntity<ReviewResponse> guiDanhGia(
            @PathVariable("maPhim") String maPhim,
            @RequestBody ReviewRequest request)
            throws EntityNotFoundException,
                   DuplicateKeyException,
                   BookingNotAllowedException {

        String maPhimHopLe = kiemTraMaBatBuoc(
                maPhim, "Mã phim");

        kiemTraRequest(request);

        ReviewResponse response;

        // Bảo vệ toàn bộ thao tác tạo đánh giá
        // và cập nhật thống kê phim.
        try (BookingOperationCoordinator.LockLease ignored =
                coordinator.chiemKhoaGhi()) {

            // Không lấy mã khách hàng từ Request Body.
            KhachHang khachHang =
                    currentUserService.layKhachHangHienTai();

            // Chỉ cho gửi đánh giá mới đối với phim công khai.
            movieService.timPhimDangKinhDoanhTheoMa(
                    maPhimHopLe);

            // Tái sử dụng toàn bộ nghiệp vụ Java Core.
            DanhGiaPhim danhGiaMoi =
                    danhGiaService.guiDanhGia(
                            khachHang,
                            maPhimHopLe,
                            request.diem(),
                            request.noiDung());

            // Tạo DTO trước khi giải phóng khóa.
            response = ReviewResponse.from(
                    danhGiaMoi,
                    khachHang.getId());
        }

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .cacheControl(CacheControl.noStore())
                .body(response);
    }

    // =====================================================
    // 3. CẬP NHẬT ĐÁNH GIÁ
    // PUT /api/reviews/{maDanhGia}
    // =====================================================

    /**
     * Cập nhật điểm và nội dung đánh giá.
     *
     * Chỉ khách hàng sở hữu đánh giá mới được cập nhật.
     * Thành công trả HTTP 204 No Content.
     */
    @PutMapping("/reviews/{maDanhGia}")
    public ResponseEntity<Void> capNhatDanhGia(
            @PathVariable("maDanhGia") String maDanhGia,
            @RequestBody ReviewRequest request)
            throws EntityNotFoundException,
                   BookingNotAllowedException {

        String maDanhGiaHopLe = kiemTraMaBatBuoc(
                maDanhGia, "Mã đánh giá");

        kiemTraRequest(request);

        try (BookingOperationCoordinator.LockLease ignored =
                coordinator.chiemKhoaGhi()) {

            KhachHang khachHang =
                    currentUserService.layKhachHangHienTai();

            // Service kiểm tra quyền sở hữu và cập nhật thống kê.
            danhGiaService.capNhatDanhGia(
                    maDanhGiaHopLe,
                    khachHang,
                    request.diem(),
                    request.noiDung());

        } catch (ReviewOwnershipException ex) {

            // Không tiết lộ sự tồn tại của đánh giá
            // thuộc khách hàng khác.
            throw new EntityNotFoundException(
                    "Không tìm thấy đánh giá: " + maDanhGiaHopLe);
        }

        return ResponseEntity.noContent().build();
    }

    // =====================================================
    // 4. XÓA ĐÁNH GIÁ
    // DELETE /api/reviews/{maDanhGia}
    // =====================================================

    /**
     * Xóa đánh giá thuộc khách hàng hiện tại.
     *
     * DanhGiaService chịu trách nhiệm kiểm tra quyền sở hữu và tính toán lại thống kê phim.
     */
    @DeleteMapping("/reviews/{maDanhGia}")
    public ResponseEntity<Void> xoaDanhGia(
            @PathVariable("maDanhGia") String maDanhGia)
            throws EntityNotFoundException,
                   BookingNotAllowedException {

        String maDanhGiaHopLe = kiemTraMaBatBuoc(
                maDanhGia, "Mã đánh giá");

        try (BookingOperationCoordinator.LockLease ignored =
                coordinator.chiemKhoaGhi()) {

            KhachHang khachHang =
                    currentUserService.layKhachHangHienTai();

            danhGiaService.xoaDanhGia(
                    maDanhGiaHopLe,
                    khachHang);

        } catch (ReviewOwnershipException ex) {

            throw new EntityNotFoundException(
                    "Không tìm thấy đánh giá: " + maDanhGiaHopLe);
        }

        return ResponseEntity.noContent().build();
    }

    // =====================================================
    // CÁC PHƯƠNG THỨC HỖ TRỢ
    // =====================================================

    /**
     * Lấy mã khách hàng hiện tại nếu request công khai có thông tin xác thực hợp lệ.
     *
     * Nếu chưa đăng nhập hoặc là quản lý, trả về null để cuaToi có giá trị false.
     */
    private String layMaKhachHangNeuCo() {

        Authentication authentication =
                SecurityContextHolder.getContext()
                        .getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication
                        instanceof AnonymousAuthenticationToken) {

            return null;
        }

        try {
            NguoiDung nguoiDung =
                    currentUserService.layNguoiDungHienTai();

            if (nguoiDung instanceof KhachHang khachHang) {
                return khachHang.getId();
            }

            return null;

        } catch (AuthenticationCredentialsNotFoundException ex) {

            // API GET vẫn là API công khai.
            // Nếu thông tin phiên không còn hợp lệ,
            // tiếp tục trả dữ liệu như người chưa đăng nhập.
            return null;
        }
    }

    /**
     * Kiểm tra mã định danh bắt buộc từ Path Variable.
     */
    private String kiemTraMaBatBuoc(
            String giaTri,
            String tenThuocTinh) {

        if (giaTri == null || giaTri.isBlank()) {

            throw new InvalidRequestParameterException(
                    tenThuocTinh + " không được để trống");
        }

        return giaTri.trim();
    }

    /**
     * Kiểm tra Request Body.
     *
     * ReviewRequest đã chịu trách nhiệm kiểm tra điểm và kiểu dữ liệu nhận từ JSON.
     */
    private void kiemTraRequest(ReviewRequest request) {

        if (request == null) {

            throw new InvalidRequestParameterException(
                    "Dữ liệu đánh giá không được để trống");
        }
    }
}