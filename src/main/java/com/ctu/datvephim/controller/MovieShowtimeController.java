package com.ctu.datvephim.controller;

import java.util.List;
import java.util.Objects;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ctu.datvephim.concurrent.BookingOperationCoordinator;
import com.ctu.datvephim.dto.response.SuatChieuResponse;
import com.ctu.datvephim.exception.EntityNotFoundException;
import com.ctu.datvephim.exception.ValidationException;
import com.ctu.datvephim.pattern.strategy.SapXepSuatChieuStrategy;
import com.ctu.datvephim.service.SuatChieuService;

/**
 * REST Controller cung cấp API tra cứu suất chiếu có thể đặt vé theo từng phim.
 *
 * Được tách riêng khỏi MovieController để tránh xung đột mã nguồn khi phát triển song song.
 */
@RestController
@RequestMapping("/api/movies")
public class MovieShowtimeController {

    private final SuatChieuService suatChieuService;
    private final BookingOperationCoordinator coordinator;

    public MovieShowtimeController(SuatChieuService suatChieuService) {
        this(suatChieuService, new BookingOperationCoordinator());
    }

    public MovieShowtimeController(
            SuatChieuService suatChieuService,
            BookingOperationCoordinator coordinator) {
        this.suatChieuService = Objects.requireNonNull(suatChieuService, "SuatChieuService không được null!");
        this.coordinator = Objects.requireNonNull(coordinator, "BookingOperationCoordinator không được null!");
    }

    @Autowired
    public MovieShowtimeController(
            SuatChieuService suatChieuService,
            ObjectProvider<BookingOperationCoordinator> coordinatorProvider) {
        this(suatChieuService, coordinatorProvider.getIfAvailable(BookingOperationCoordinator::new));
    }

    /**
     * Lấy danh sách suất chiếu có thể đặt vé của một phim đang kinh doanh,
     * hỗ trợ sắp xếp theo thời gian hoặc giá vé.
     *
     * @param maPhim mã phim cần tra cứu suất chiếu
     * @param sort tiêu chí sắp xếp tùy chọn ({@code time} hoặc {@code price}); mặc định {@code time}
     * @return HTTP 200 cùng danh sách suất chiếu dạng {@link SuatChieuResponse}
     * @throws EntityNotFoundException nếu phim không tồn tại hoặc đã ngừng kinh doanh
     * @throws ValidationException nếu mã phim không hợp lệ
     */
    @GetMapping("/{maPhim}/showtimes")
    public ResponseEntity<List<SuatChieuResponse>> laySuatChieuTheoPhim(
            @PathVariable String maPhim,
            @RequestParam(name = "sort", required = false) String sort)
            throws EntityNotFoundException, ValidationException {
        SapXepSuatChieuStrategy strategy = ShowtimeSortStrategyResolver.chonStrategy(sort);
        try (BookingOperationCoordinator.LockLease ignored = coordinator.chiemKhoaDoc()) {
            List<SuatChieuResponse> danhSach = suatChieuService.laySuatChieuCoTheDatVeTheoPhim(maPhim, strategy)
                    .stream()
                    .map(SuatChieuResponse::from)
                    .toList();
            return ResponseEntity.ok(danhSach);
        }
    }
}
