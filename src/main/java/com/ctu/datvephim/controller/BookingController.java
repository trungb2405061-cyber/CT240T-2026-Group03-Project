package com.ctu.datvephim.controller;

import com.ctu.datvephim.model.snapshot.BookingSnapshot;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ctu.datvephim.dto.request.CreateBookingRequest;
import com.ctu.datvephim.dto.response.BookingResponse;
import com.ctu.datvephim.exception.BookingNotAllowedException;
import com.ctu.datvephim.exception.DuplicateKeyException;
import com.ctu.datvephim.exception.EntityNotFoundException;
import com.ctu.datvephim.exception.InvalidRequestParameterException;
import com.ctu.datvephim.exception.SeatUnavailableException;
import com.ctu.datvephim.model.KhachHang;
import com.ctu.datvephim.security.CurrentUserService;
import com.ctu.datvephim.service.BookingService;

/**
 * Controller cung cấp API tạo đơn đặt vé.
 *
 * API này chỉ dành cho khách hàng đã đăng nhập.
 */
@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;
    private final CurrentUserService currentUserService;

    /**
     * Khởi tạo Controller.
     *
     * @param bookingService dịch vụ đặt vé
     * @param currentUserService dịch vụ lấy khách hàng hiện tại
     */
    public BookingController(
            BookingService bookingService,
            CurrentUserService currentUserService) {

        this.bookingService = bookingService;
        this.currentUserService = currentUserService;
    }

    /**
     * Tạo đơn đặt vé cho một hoặc nhiều ghế.
     *
     * @param request thông tin đặt vé
     * @return HTTP 201 cùng thông tin đơn đặt vé
     * @throws EntityNotFoundException nếu không tìm thấy suất chiếu hoặc ghế
     * @throws BookingNotAllowedException nếu không đủ điều kiện đặt vé
     * @throws SeatUnavailableException nếu ghế đã được đặt
     * @throws DuplicateKeyException nếu mã dữ liệu bị trùng
     */
    @PostMapping
    public ResponseEntity<BookingResponse> taoDonDatVe(
            @RequestBody CreateBookingRequest request)
            throws EntityNotFoundException,
                   BookingNotAllowedException,
                   SeatUnavailableException,
                   DuplicateKeyException {

        // 1. Kiểm tra và chuẩn hóa Request
        List<String> danhSachMaGhe =kiemTraVaChuanHoaRequest(request);

        // 2. Lấy khách hàng từ tài khoản đã đăng nhập
        // Không lấy maKhachHang từ Request Body.
        KhachHang khachHang =currentUserService.layKhachHangHienTai();

        // 3. Gọi nghiệp vụ đặt vé có sẵn
        BookingSnapshot snapshot = bookingService.taoDonDatVeSnapshot(khachHang, request.maSuatChieu().trim(), danhSachMaGhe);
       
        // 4. Chuyển HoaDon thành BookingResponse
        BookingResponse response = BookingResponse.from(snapshot);

        // 5. Trả HTTP 201 Created
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Kiểm tra Request và chuẩn hóa danh sách mã ghế.
     *
     * Phương thức này được thực hiện trước khi gọi BookingService,
     * nên dữ liệu sai sẽ không làm thay đổi Repository.
     *
     * @param request Request từ client
     * @return danh sách mã ghế hợp lệ
     */
    private List<String> kiemTraVaChuanHoaRequest(
            CreateBookingRequest request) {

        // Kiểm tra Request
        if (request == null) {
            throw new InvalidRequestParameterException("Thông tin đặt vé không được để trống");
        }

        // Kiểm tra mã suất chiếu
        if (request.maSuatChieu() == null|| request.maSuatChieu().isBlank()) {
            throw new InvalidRequestParameterException("Mã suất chiếu không được để trống");
        }

        // Kiểm tra danh sách ghế
        if (request.danhSachMaGhe() == null|| request.danhSachMaGhe().isEmpty()) {

            throw new InvalidRequestParameterException("Danh sách ghế không được để trống");
        }

        List<String> danhSachDaChuanHoa =new ArrayList<>();

        Set<String> maGheDaChon =new HashSet<>();

        for (String maGhe : request.danhSachMaGhe()) {

            // Kiểm tra mã ghế
            if (maGhe == null || maGhe.isBlank()) {
                throw new InvalidRequestParameterException("Mã ghế không được để trống");
            }

            String maGheHopLe = maGhe.trim();

            // Kiểm tra ghế trùng
            if (!maGheDaChon.add(maGheHopLe)) {
                throw new InvalidRequestParameterException("Mã ghế bị chọn trùng: " + maGheHopLe);
            }
            danhSachDaChuanHoa.add(maGheHopLe);
        }
        return List.copyOf(danhSachDaChuanHoa);
    }
}