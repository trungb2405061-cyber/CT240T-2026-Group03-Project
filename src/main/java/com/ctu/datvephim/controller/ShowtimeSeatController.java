package com.ctu.datvephim.controller;

import java.util.List;
import java.util.Objects;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ctu.datvephim.concurrent.BookingOperationCoordinator;
import com.ctu.datvephim.dto.response.SeatResponse;
import com.ctu.datvephim.exception.BookingNotAllowedException;
import com.ctu.datvephim.exception.EntityNotFoundException;
import com.ctu.datvephim.exception.InvalidRequestParameterException;
import com.ctu.datvephim.exception.ValidationException;
import com.ctu.datvephim.model.snapshot.SeatAvailabilitySnapshot;
import com.ctu.datvephim.service.BookingService;
import com.ctu.datvephim.service.SuatChieuService;

/**
 * Controller cung cấp API xem trạng thái ghế theo suất chiếu.
 * BookingService chịu trách nhiệm tạo snapshot nhất quán dưới các khóa nghiệp vụ.
 */
@RestController
@RequestMapping("/api/showtimes")
public class ShowtimeSeatController {
    private final BookingService bookingService;

    public ShowtimeSeatController(SuatChieuService suatChieuService, BookingService bookingService) {
        this(suatChieuService, bookingService, new BookingOperationCoordinator());
    }

    public ShowtimeSeatController(SuatChieuService suatChieuService, BookingService bookingService, BookingOperationCoordinator coordinator) {
        Objects.requireNonNull(suatChieuService, "SuatChieuService không được null!");
        this.bookingService = Objects.requireNonNull(bookingService, "BookingService không được null!");
        Objects.requireNonNull(coordinator, "BookingOperationCoordinator không được null!");
    }

    @Autowired
    public ShowtimeSeatController(SuatChieuService suatChieuService, BookingService bookingService, ObjectProvider<BookingOperationCoordinator> coordinatorProvider) {
        this(suatChieuService, bookingService, coordinatorProvider.getIfAvailable(BookingOperationCoordinator::new));
    }

    /**
     * Lấy danh sách tất cả ghế và trạng thái ghế của một suất chiếu.
     *
     * @param maSuatChieu mã suất chiếu
     * @return HTTP 200 cùng danh sách SeatResponse
     * @throws EntityNotFoundException nếu không tìm thấy suất chiếu
     * @throws ValidationException nếu mã suất chiếu không hợp lệ
     * @throws BookingNotAllowedException nếu suất chiếu không đủ điều kiện đặt vé
     */
    @GetMapping("/{maSuatChieu}/seats")
    public ResponseEntity<List<SeatResponse>> layDanhSachGhe(@PathVariable("maSuatChieu") String maSuatChieu) throws EntityNotFoundException, ValidationException, BookingNotAllowedException {
        if (maSuatChieu == null || maSuatChieu.isBlank()) throw new InvalidRequestParameterException("Mã suất chiếu không được để trống");
        String maSuatHopLe = maSuatChieu.trim();
        SeatAvailabilitySnapshot snapshot = bookingService.laySoDoGheSnapshot(maSuatHopLe);
        List<SeatResponse> response = snapshot.danhSachGhe().stream().map(SeatResponse::from).toList();
        return ResponseEntity.ok(response);
    }
}