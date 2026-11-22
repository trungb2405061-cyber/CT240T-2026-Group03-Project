package com.ctu.datvephim.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ctu.datvephim.dto.response.SuatChieuResponse;
import com.ctu.datvephim.exception.EntityNotFoundException;
import com.ctu.datvephim.exception.ValidationException;
import com.ctu.datvephim.model.SuatChieu;
import com.ctu.datvephim.pattern.strategy.SapXepSuatChieuStrategy;
import com.ctu.datvephim.service.SuatChieuService;

/**
 * REST Controller cung cấp các API tra cứu suất chiếu công khai cho khách hàng.
 */
@RestController
@RequestMapping("/api/showtimes")
public class SuatChieuController {

    private final SuatChieuService suatChieuService;

    /**
     * Khởi tạo SuatChieuController với SuatChieuService do Spring quản lý.
     *
     * @param suatChieuService dịch vụ nghiệp vụ suất chiếu
     */
    public SuatChieuController(SuatChieuService suatChieuService) {
        this.suatChieuService = suatChieuService;
    }

    /**
     * Lấy danh sách tất cả suất chiếu có thể đặt vé, hỗ trợ sắp xếp theo thời gian hoặc giá vé.
     *
     * @param sort tiêu chí sắp xếp tùy chọn ({@code time} hoặc {@code price}); mặc định {@code time}
     * @return HTTP 200 cùng danh sách suất chiếu dạng {@link SuatChieuResponse}
     */
    @GetMapping("/available")
    public ResponseEntity<List<SuatChieuResponse>> layDanhSachSuatChieuCoTheDatVe(
            @RequestParam(name = "sort", required = false) String sort) {
        SapXepSuatChieuStrategy strategy = ShowtimeSortStrategyResolver.chonStrategy(sort);
        List<SuatChieuResponse> danhSach = suatChieuService.laySuatChieuCoTheDatVe(strategy)
                .stream()
                .map(SuatChieuResponse::from)
                .toList();
        return ResponseEntity.ok(danhSach);
    }

    /**
     * Lấy thông tin chi tiết một suất chiếu công khai còn có thể đặt vé theo mã.
     *
     * @param maSuatChieu mã suất chiếu cần xem chi tiết
     * @return HTTP 200 cùng thông tin suất chiếu dạng {@link SuatChieuResponse}
     * @throws EntityNotFoundException nếu suất chiếu không tồn tại hoặc không còn điều kiện đặt vé
     * @throws ValidationException nếu mã suất chiếu không hợp lệ
     */
    @GetMapping("/{maSuatChieu}")
    public ResponseEntity<SuatChieuResponse> layChiTietSuatChieu(
            @PathVariable String maSuatChieu) throws EntityNotFoundException, ValidationException {
        SuatChieu suatChieu = suatChieuService.timSuatChieuCoTheDatVeTheoMa(maSuatChieu);
        return ResponseEntity.ok(SuatChieuResponse.from(suatChieu));
    }
}
