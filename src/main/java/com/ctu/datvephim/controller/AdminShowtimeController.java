package com.ctu.datvephim.controller;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ctu.datvephim.concurrent.BookingOperationCoordinator;
import com.ctu.datvephim.dto.request.CreateShowtimeRequest;
import com.ctu.datvephim.dto.request.UpdateShowtimePriceRequest;
import com.ctu.datvephim.dto.request.UpdateShowtimeRoomRequest;
import com.ctu.datvephim.dto.request.UpdateShowtimeStatusRequest;
import com.ctu.datvephim.dto.request.UpdateShowtimeTimeRequest;
import com.ctu.datvephim.dto.response.SuatChieuResponse;
import com.ctu.datvephim.exception.AdminOperationNotAllowedException;
import com.ctu.datvephim.exception.DuplicateKeyException;
import com.ctu.datvephim.exception.EntityNotFoundException;
import com.ctu.datvephim.exception.ScheduleConflictException;
import com.ctu.datvephim.exception.ValidationException;
import com.ctu.datvephim.model.Phim;
import com.ctu.datvephim.model.PhongChieu;
import com.ctu.datvephim.model.SuatChieu;
import com.ctu.datvephim.model.TrangThaiSuatChieu;
import com.ctu.datvephim.service.MovieService;
import com.ctu.datvephim.service.PhongChieuService;
import com.ctu.datvephim.service.SuatChieuService;

/**
 * REST API quản lý suất chiếu dành cho QUAN_LY.
 *
 * Sử dụng các Service và BookingOperationCoordinator dùng chung.
 */
@RestController
@RequestMapping("/api/admin/showtimes")
public class AdminShowtimeController {
    private final SuatChieuService suatChieuService;
    private final MovieService movieService;
    private final PhongChieuService phongChieuService;
    private final BookingOperationCoordinator coordinator;
    public AdminShowtimeController(
            SuatChieuService suatChieuService,
            MovieService movieService,
            PhongChieuService phongChieuService,
            BookingOperationCoordinator coordinator) {
        this.suatChieuService = suatChieuService;
        this.movieService = movieService;
        this.phongChieuService = phongChieuService;
        this.coordinator = coordinator;
    }

    /**
     * Kiểm tra chuỗi bắt buộc.
     */
    private static String kiemTraChuoi(
            String giaTri,
            String tenThuocTinh) throws ValidationException {
        if (giaTri == null || giaTri.isBlank()) {
            throw new ValidationException( tenThuocTinh + " không được để trống!");
        }
        return giaTri.trim();
    }
    /**
     * Chuyển chuỗi thành enum TrangThaiSuatChieu.
     */
    private static TrangThaiSuatChieu chuyenTrangThai(
            String giaTri) throws ValidationException {
        try {
            String giaTriHopLe = kiemTraChuoi( giaTri, "Trạng thái suất chiếu");
            return TrangThaiSuatChieu.valueOf(  giaTriHopLe.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new ValidationException( "Trạng thái suất chiếu không hợp lệ!");
        }
    }

    /**
     * Kiểm tra khoảng thời gian đầu vào.
     */
    private static void kiemTraKhoangThoiGian(
            LocalDateTime batDau,
            LocalDateTime ketThuc) throws ValidationException {
        if (batDau == null || ketThuc == null) {
            throw new ValidationException( "Thời gian bắt đầu và kết thúc không được để trống!");
        }
        if (!batDau.isAfter(LocalDateTime.now())) {
            throw new ValidationException( "Thời gian bắt đầu phải ở tương lai!");
        }
        if (!ketThuc.isAfter(batDau)) {
            throw new ValidationException( "Thời gian kết thúc phải sau thời gian bắt đầu!");
        }
    }

    /**
     * Kiểm tra khoảng thời gian có đủ để chiếu hết phim hay không.
     */
    private static void kiemTraThoiLuongPhim(
            Phim phim,
            LocalDateTime batDau,
            LocalDateTime ketThuc) throws ValidationException {
        long soPhutChieu = Duration.between( batDau,ketThuc).toMinutes();
        if (soPhutChieu < phim.getThoiLuong()) {
            throw new ValidationException("Khoảng thời gian suất chiếu ngắn hơn thời lượng phim!");
        }
    }

    /**
     * Kiểm tra giá vé phải lớn hơn 0.
     */
    private static BigDecimal kiemTraGiaVe(
            BigDecimal giaVe) throws ValidationException {
        if (giaVe == null || giaVe.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("Giá vé cơ bản phải lớn hơn 0!");
        }
        return giaVe;
    }

    /**
     * GET /api/admin/showtimes
     *
     * Lấy toàn bộ suất chiếu, bao gồm cả suất đã kết thúc và đã hủy.
     */
    @GetMapping
    public ResponseEntity<List<SuatChieuResponse>> layDanhSachSuatChieu() {
        List<SuatChieuResponse> ketQua =
                coordinator.thucThiDoc(() ->
                        suatChieuService.layTatCaSuatChieu().stream().map(SuatChieuResponse::from).toList());
        return ResponseEntity.ok(ketQua);
    }

    /**
     * GET /api/admin/showtimes/{maSuatChieu}
     *
     * Lấy chi tiết một suất chiếu.
     */
    @GetMapping("/{maSuatChieu}")
    public ResponseEntity<SuatChieuResponse> layChiTietSuatChieu(
            @PathVariable String maSuatChieu)
            throws EntityNotFoundException, ValidationException {
        String maHopLe = kiemTraChuoi( maSuatChieu,"Mã suất chiếu");
        try (BookingOperationCoordinator.LockLease ignored =coordinator.chiemKhoaDoc()) {
            SuatChieu suatChieu = suatChieuService.timSuatChieuTheoMa(maHopLe);
            return ResponseEntity.ok( SuatChieuResponse.from(suatChieu));
        }
    }

    /**
     * POST /api/admin/showtimes
     *
     * Tạo suất chiếu mới.
     *
     * Trạng thái ban đầu luôn là SAP_CHIEU.
     */
    @PostMapping
    public ResponseEntity<SuatChieuResponse> themSuatChieu(
            @RequestBody CreateShowtimeRequest request)
            throws EntityNotFoundException,
                   ValidationException,
                   DuplicateKeyException,
                   ScheduleConflictException {
        String maSuatChieu = kiemTraChuoi(request.maSuatChieu(), "Mã suất chiếu");
        String maPhim = kiemTraChuoi( request.maPhim(), "Mã phim");
        String maPhong = kiemTraChuoi(request.maPhongChieu(),"Mã phòng chiếu");
        LocalDateTime batDau = request.thoiGianBatDau();
        LocalDateTime ketThuc = request.thoiGianKetThuc();
        kiemTraKhoangThoiGian(batDau, ketThuc);
        BigDecimal giaVe = kiemTraGiaVe( request.giaVeCoBan());
        try (BookingOperationCoordinator.LockLease ignored =
                     coordinator.chiemKhoaGhi()) {
            // Lấy đối tượng phim thật từ Service.
            Phim phim = movieService.timPhimTheoMa(maPhim);
            // Kiểm tra thời lượng phim trước khi tạo Model.
            kiemTraThoiLuongPhim(phim, batDau, ketThuc);
            // Lấy đối tượng phòng thật từ Service.
            PhongChieu phong = phongChieuService.timPhongChieuTheoMa(maPhong);
            SuatChieu suatChieuMoi = new SuatChieu( maSuatChieu, batDau, ketThuc, giaVe, phong,
                    TrangThaiSuatChieu.SAP_CHIEU, phim );
            try {
                suatChieuService.themSuatChieu(suatChieuMoi);
            } catch (ValidationException e) {
                throw new AdminOperationNotAllowedException( e.getMessage(),e);
            }
            return ResponseEntity
                    .status(HttpStatus.CREATED)
                    .body(SuatChieuResponse.from(suatChieuMoi));
        }
    }

    /**
     * PUT /api/admin/showtimes/{maSuatChieu}/time
     *
     * Cập nhật thời gian chiếu.
     */
    @PutMapping("/{maSuatChieu}/time")
    public ResponseEntity<SuatChieuResponse> capNhatThoiGian(
            @PathVariable String maSuatChieu,
            @RequestBody UpdateShowtimeTimeRequest request)
            throws EntityNotFoundException,
                   ValidationException,
                   ScheduleConflictException {
        String maHopLe = kiemTraChuoi( maSuatChieu, "Mã suất chiếu");
        LocalDateTime batDau = request.thoiGianBatDau();
        LocalDateTime ketThuc = request.thoiGianKetThuc();
        kiemTraKhoangThoiGian(batDau, ketThuc);
        try (BookingOperationCoordinator.LockLease ignored =coordinator.chiemKhoaGhi()) {
            SuatChieu suat = suatChieuService.timSuatChieuTheoMa(maHopLe);
            kiemTraThoiLuongPhim( suat.getPhim(), batDau, ketThuc);
            try {
                suatChieuService.capNhatThoiGian( maHopLe, batDau, ketThuc);
            } catch (ValidationException e) {
                throw new AdminOperationNotAllowedException( e.getMessage(),e);
            }
            return ResponseEntity.ok( SuatChieuResponse.from(suat));
        }
    }

    /**
     * PUT /api/admin/showtimes/{maSuatChieu}/price
     *
     * Cập nhật giá vé cơ bản.
     */
    @PutMapping("/{maSuatChieu}/price")
    public ResponseEntity<SuatChieuResponse> capNhatGiaVe(
            @PathVariable String maSuatChieu,
            @RequestBody UpdateShowtimePriceRequest request)
            throws EntityNotFoundException, ValidationException {

        String maHopLe = kiemTraChuoi( maSuatChieu, "Mã suất chiếu");
        BigDecimal giaVe = kiemTraGiaVe(request.giaVeCoBan());
        try (BookingOperationCoordinator.LockLease ignored = coordinator.chiemKhoaGhi()) {
            try {
                suatChieuService.capNhatGiaVeCoBan( maHopLe, giaVe);
            } catch (ValidationException e) {
                throw new AdminOperationNotAllowedException( e.getMessage(), e);
            }
            SuatChieu suat = suatChieuService.timSuatChieuTheoMa(maHopLe);
            return ResponseEntity.ok( SuatChieuResponse.from(suat));
        }
    }

    /**
     * PUT /api/admin/showtimes/{maSuatChieu}/room
     *
     * Đổi phòng chiếu.
     */
    @PutMapping("/{maSuatChieu}/room")
    public ResponseEntity<SuatChieuResponse> doiPhongChieu(
            @PathVariable String maSuatChieu,
            @RequestBody UpdateShowtimeRoomRequest request)
            throws EntityNotFoundException,
                   ValidationException,
                   ScheduleConflictException {

        String maHopLe = kiemTraChuoi( maSuatChieu, "Mã suất chiếu");
        String maPhong = kiemTraChuoi( request.maPhongChieu(), "Mã phòng chiếu");
        try (BookingOperationCoordinator.LockLease ignored = coordinator.chiemKhoaGhi()) {
            PhongChieu phongMoi = phongChieuService.timPhongChieuTheoMa(maPhong);
            try {
                suatChieuService.doiPhongChieu( maHopLe, phongMoi);
            } catch (ValidationException e) {
                throw new AdminOperationNotAllowedException(  e.getMessage(), e);
            }
            SuatChieu suat = suatChieuService.timSuatChieuTheoMa(maHopLe);
            return ResponseEntity.ok( SuatChieuResponse.from(suat));
        }
    }

    /**
     * PUT /api/admin/showtimes/{maSuatChieu}/status
     *
     * Chuyển trạng thái theo đúng thứ tự nghiệp vụ.
     */
    @PutMapping("/{maSuatChieu}/status")
    public ResponseEntity<SuatChieuResponse> capNhatTrangThai(
            @PathVariable String maSuatChieu,
            @RequestBody UpdateShowtimeStatusRequest request)
            throws EntityNotFoundException, ValidationException {
        String maHopLe = kiemTraChuoi(maSuatChieu, "Mã suất chiếu");
        TrangThaiSuatChieu trangThaiMoi = chuyenTrangThai(request.trangThai());
        // Hủy phải dùng endpoint /cancel riêng.
        if (trangThaiMoi == TrangThaiSuatChieu.DA_HUY) {
            throw new ValidationException( "Hãy sử dụng chức năng hủy suất chiếu!");
        }
        try (BookingOperationCoordinator.LockLease ignored = coordinator.chiemKhoaGhi()) {
            try {
                suatChieuService.capNhatTrangThai( maHopLe, trangThaiMoi);
            } catch (ValidationException e) {
                throw new AdminOperationNotAllowedException( e.getMessage(), e);
            }
            SuatChieu suat = suatChieuService.timSuatChieuTheoMa(maHopLe);
            return ResponseEntity.ok(SuatChieuResponse.from(suat));
        }
    }

    /**
     * POST /api/admin/showtimes/{maSuatChieu}/cancel
     *
     * Hủy suất chiếu nhưng không xóa dữ liệu.
     */
    @PostMapping("/{maSuatChieu}/cancel")
    public ResponseEntity<SuatChieuResponse> huySuatChieu(
            @PathVariable String maSuatChieu)
            throws EntityNotFoundException, ValidationException {
        String maHopLe = kiemTraChuoi( maSuatChieu,"Mã suất chiếu");
        try (BookingOperationCoordinator.LockLease ignored = coordinator.chiemKhoaGhi()) {

            try {
                suatChieuService.huySuatChieu(maHopLe);

            } catch (ValidationException e) {
                throw new AdminOperationNotAllowedException( e.getMessage(),e);
            }
            SuatChieu suat = suatChieuService.timSuatChieuTheoMa(maHopLe);
            return ResponseEntity.ok(SuatChieuResponse.from(suat));
        }
    }
}