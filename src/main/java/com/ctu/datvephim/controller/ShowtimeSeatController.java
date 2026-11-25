package com.ctu.datvephim.controller;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ctu.datvephim.dto.response.SeatResponse;
import com.ctu.datvephim.exception.BookingNotAllowedException;
import com.ctu.datvephim.exception.EntityNotFoundException;
import com.ctu.datvephim.exception.InvalidRequestParameterException;
import com.ctu.datvephim.exception.ValidationException;
import com.ctu.datvephim.model.Ghe;
import com.ctu.datvephim.model.SuatChieu;
import com.ctu.datvephim.service.BookingService;
import com.ctu.datvephim.service.SuatChieuService;

/**
 * Controller cung cấp API xem trạng thái ghế theo suất chiếu.
 *
 * API này cho phép truy cập công khai.
 */
@RestController
@RequestMapping("/api/showtimes")
public class ShowtimeSeatController {

    private final SuatChieuService suatChieuService;
    private final BookingService bookingService;

    /**
     * Khởi tạo Controller.
     *
     * @param suatChieuService dịch vụ suất chiếu
     * @param bookingService dịch vụ đặt vé
     */
    public ShowtimeSeatController(
            SuatChieuService suatChieuService,
            BookingService bookingService) {
        this.suatChieuService = suatChieuService;
        this.bookingService = bookingService;
    }

    /**
     * Lấy danh sách tất cả ghế và trạng thái ghế của một suất chiếu.
     *
     * @param maSuatChieu mã suất chiếu
     * @return danh sách SeatResponse
     * @throws EntityNotFoundException nếu không tìm thấy suất chiếu
     * @throws ValidationException nếu mã suất chiếu không hợp lệ
     * @throws BookingNotAllowedException nếu suất chiếu không đủ điều kiện đặt vé
     */
    @GetMapping("/{maSuatChieu}/seats")
    public ResponseEntity<List<SeatResponse>> layDanhSachGhe(
            @PathVariable("maSuatChieu") String maSuatChieu)
            throws EntityNotFoundException,ValidationException,BookingNotAllowedException {

        // 1. Kiểm tra mã suất chiếu
        if (maSuatChieu == null || maSuatChieu.isBlank()) {
            throw new InvalidRequestParameterException("Mã suất chiếu không được để trống");
        }
        String maSuatHopLe = maSuatChieu.trim();

        // 2. Kiểm tra suất chiếu có tồn tại hay không
        // Không dùng timSuatChieuCoTheDatVeTheoMa()
        // vì cần phân biệt lỗi 404 và 409.
        SuatChieu suatChieu =suatChieuService.timSuatChieuTheoMa(maSuatHopLe);

        // 3. Lấy danh sách ghế còn trống.
        // Phương thức này cũng kiểm tra điều kiện đặt vé.
        List<Ghe> gheConTrong =bookingService.layDanhSachGheConTrong(maSuatHopLe);

        // 4. Lưu mã các ghế còn trống vào Set
        Set<String> maGheConTrong = new HashSet<>();

        for (Ghe ghe : gheConTrong) {
            maGheConTrong.add(ghe.getMaGhe());
        }

        // 5. Lấy toàn bộ ghế thuộc phòng chiếu
        // Sau đó xác định trạng thái của từng ghế.
        List<SeatResponse> response =
                suatChieu.getPhongChieu()
                        .getDanhSachGhe()
                        .stream()
                        .map(ghe -> SeatResponse.from(ghe,suatChieu.getGiaVe(),
                                maGheConTrong.contains(ghe.getMaGhe())? "TRONG": "DA_DAT")).toList();
        // 6. Trả HTTP 200
        return ResponseEntity.ok(response);
    }
}