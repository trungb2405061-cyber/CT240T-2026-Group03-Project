package com.ctu.datvephim.controller;

import com.ctu.datvephim.model.snapshot.BookingSnapshot;
import java.util.List;
import java.util.Objects;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ctu.datvephim.dto.response.BookingResponse;
import com.ctu.datvephim.exception.BookingNotAllowedException;
import com.ctu.datvephim.exception.EntityNotFoundException;
import com.ctu.datvephim.exception.InvalidRequestParameterException;
import com.ctu.datvephim.model.KhachHang;
import com.ctu.datvephim.security.CurrentUserService;
import com.ctu.datvephim.service.BookingService;

/**
 * REST API quản lý các đơn đặt vé của khách hàng hiện tại.
 *
 * Chỉ khách hàng đã xác thực mới được truy cập.
 * Nghiệp vụ được tái sử dụng từ BookingService.
 */
@RestController
@RequestMapping("/api/bookings")
public class BookingManagementController {

    private final BookingService bookingService;
    private final CurrentUserService currentUserService;

    /**
     * Khởi tạo Controller bằng Dependency Injection.
     *
     * @param bookingService dịch vụ quản lý đặt vé
     * @param currentUserService dịch vụ lấy khách hàng hiện tại
     */
    public BookingManagementController(BookingService bookingService, CurrentUserService currentUserService) {
        this.bookingService = Objects.requireNonNull(bookingService);
        this.currentUserService = Objects.requireNonNull(currentUserService);
    }

    /**
     * Lấy lịch sử đặt vé của khách hàng đang đăng nhập.
     *
     * GET /api/bookings/me
     *
     * @return HTTP 200 cùng danh sách đơn đặt vé
     */
    @GetMapping("/me")
    public ResponseEntity<List<BookingResponse>> layLichSuDatVe() {
    	KhachHang khachHang = currentUserService.layKhachHangHienTai();
    	List<BookingSnapshot> danhSachDon = bookingService.layLichSuDatVeSnapshot(khachHang.getId());
    	List<BookingResponse> response = danhSachDon.stream().map(BookingResponse::from).toList();
    	return ResponseEntity.ok(response);
    }

    /**
     * Xem chi tiết đơn thuộc khách hàng hiện tại.
     *
     * GET /api/bookings/{maDon}
     *
     * @param maDon mã đơn đặt vé
     * @return HTTP 200 cùng thông tin đơn
     * @throws EntityNotFoundException nếu đơn không tồn tại hoặc không thuộc khách hàng hiện tại
     */
    @GetMapping("/{maDon}")
    public ResponseEntity<BookingResponse> layChiTietDon(@PathVariable("maDon") String maDon) throws EntityNotFoundException {
    	KhachHang khachHang = currentUserService.layKhachHangHienTai();
    	BookingSnapshot snapshot = layDonThuocKhachHang(maDon, khachHang);
    	return ResponseEntity.ok(BookingResponse.from(snapshot));
    }

    /**
     * Hủy toàn bộ đơn chưa thanh toán của khách hàng.
     *
     * POST /api/bookings/{maDon}/cancel
     *
     * @param maDon mã đơn cần hủy
     * @return HTTP 200 cùng trạng thái đơn sau khi hủy
     * @throws EntityNotFoundException nếu không tìm thấy đơn hoặc khách hàng không phải chủ đơn
     * @throws BookingNotAllowedException nếu không đủ điều kiện hủy
     */
    @PostMapping("/{maDon}/cancel")
    public ResponseEntity<BookingResponse> huyDonDatVe(@PathVariable("maDon") String maDon) throws EntityNotFoundException, BookingNotAllowedException {
    	KhachHang khachHang = currentUserService.layKhachHangHienTai();
    	BookingSnapshot hoaDon = layDonThuocKhachHang(maDon, khachHang);
    	bookingService.huyDonDatVe(hoaDon.maDon(), khachHang);
    	BookingSnapshot donSauKhiHuy = bookingService.layChiTietDonSnapshot(hoaDon.maDon());
    	if (!donSauKhiHuy.maKhachHang().equals(khachHang.getId())) throw new EntityNotFoundException("Không tìm thấy đơn đặt vé");
    	return ResponseEntity.ok(BookingResponse.from(donSauKhiHuy));
    }

    /**
     * Tìm đơn và xác minh quyền sở hữu.
     *
     * Không tiết lộ đơn của khách hàng khác.
     */
    private BookingSnapshot layDonThuocKhachHang(String maDon, KhachHang khachHang) throws EntityNotFoundException {
        if (maDon == null || maDon.isBlank()) throw new InvalidRequestParameterException("Mã đơn không được để trống");
        BookingSnapshot snapshot = bookingService.layChiTietDonSnapshot(maDon.trim());
        if (!snapshot.maKhachHang().equals(khachHang.getId())) throw new EntityNotFoundException("Không tìm thấy đơn đặt vé");
        return snapshot;
    }
}
