package com.ctu.datvephim.controller;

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
import com.ctu.datvephim.dto.request.CreateRoomRequest;
import com.ctu.datvephim.dto.request.UpdateRoomRequest;
import com.ctu.datvephim.dto.request.UpdateRoomStatusRequest;
import com.ctu.datvephim.dto.response.AdminRoomResponse;
import com.ctu.datvephim.exception.AdminOperationNotAllowedException;
import com.ctu.datvephim.exception.DuplicateKeyException;
import com.ctu.datvephim.exception.EntityNotFoundException;
import com.ctu.datvephim.exception.ValidationException;
import com.ctu.datvephim.model.PhongChieu;
import com.ctu.datvephim.model.TrangThaiPhongChieu;
import com.ctu.datvephim.service.PhongChieuService;

/**
 * REST API quản lý phòng chiếu dành cho QUAN_LY.
 *
 * Sử dụng PhongChieuService và BookingOperationCoordinator
 * đã được Spring đăng ký dùng chung.
 */
@RestController
@RequestMapping("/api/admin/rooms")
public class AdminRoomController {

    private final PhongChieuService phongChieuService;
    private final BookingOperationCoordinator coordinator;
    public AdminRoomController(
            PhongChieuService phongChieuService,
            BookingOperationCoordinator coordinator) {
        this.phongChieuService = phongChieuService;
        this.coordinator = coordinator;
    }

    /**
     * Chuyển Model PhongChieu thành DTO phản hồi.
     */
    private AdminRoomResponse taoResponse(PhongChieu phong) {
        return new AdminRoomResponse(
                phong.getMaPhongChieu(),
                phong.getTenPhongChieu(),
                phong.getTrangThai().name(),
                phong.getSoLuongGhe());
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
     * Chuyển chuỗi thành enum trạng thái phòng.
     */
    private static TrangThaiPhongChieu chuyenTrangThai(
            String giaTri) throws ValidationException {

        try {
            String giaTriHopLe = kiemTraChuoi( giaTri, "Trạng thái phòng chiếu");
            return TrangThaiPhongChieu.valueOf(giaTriHopLe.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new ValidationException( "Trạng thái phòng chiếu không hợp lệ!");
        }
    }

    /**
     * GET /api/admin/rooms
     *
     * Lấy danh sách toàn bộ phòng chiếu.
     */
    @GetMapping
    public ResponseEntity<List<AdminRoomResponse>> layDanhSachPhong() {

        List<AdminRoomResponse> ketQua =
                coordinator.thucThiDoc(() ->
                        phongChieuService.layTatCaPhongChieu().stream() .map(this::taoResponse).toList());
        return ResponseEntity.ok(ketQua);
    }

    /**
     * GET /api/admin/rooms/{maPhong}
     *
     * Lấy chi tiết một phòng chiếu.
     */
    @GetMapping("/{maPhong}")
    public ResponseEntity<AdminRoomResponse> layChiTietPhong(
            @PathVariable String maPhong)
            throws EntityNotFoundException, ValidationException {
        String maHopLe = kiemTraChuoi(maPhong, "Mã phòng chiếu");
        try (BookingOperationCoordinator.LockLease ignored = coordinator.chiemKhoaDoc()) {
            PhongChieu phong = phongChieuService.timPhongChieuTheoMa(maHopLe);
            return ResponseEntity.ok(taoResponse(phong));
        }
    }

    /**
     * POST /api/admin/rooms
     *
     * Thêm phòng chiếu mới.
     *
     * Phòng mới mặc định có trạng thái HOAT_DONG
     * và danh sách ghế rỗng.
     */
    @PostMapping
    public ResponseEntity<AdminRoomResponse> themPhong(
            @RequestBody CreateRoomRequest request)
            throws ValidationException, DuplicateKeyException {
        String maPhong = kiemTraChuoi(request.maPhongChieu(),"Mã phòng chiếu");
        String tenPhong = kiemTraChuoi(request.tenPhongChieu(), "Tên phòng chiếu");
        try (BookingOperationCoordinator.LockLease ignored = coordinator.chiemKhoaGhi()) {
            PhongChieu phongMoi = new PhongChieu( maPhong,tenPhong, TrangThaiPhongChieu.HOAT_DONG);
            phongChieuService.themPhongChieu(phongMoi);
            return ResponseEntity.status(HttpStatus.CREATED).body(taoResponse(phongMoi));
        }
    }

    /**
     * PUT /api/admin/rooms/{maPhong}
     *
     * Chỉ cập nhật tên phòng.
     * Không thay đổi mã phòng.
     */
    @PutMapping("/{maPhong}")
    public ResponseEntity<AdminRoomResponse> capNhatTenPhong(
            @PathVariable String maPhong,
            @RequestBody UpdateRoomRequest request)
            throws EntityNotFoundException, ValidationException {
        String maHopLe = kiemTraChuoi( maPhong, "Mã phòng chiếu");
        String tenMoi = kiemTraChuoi( request.tenPhongChieu(), "Tên phòng chiếu");
        try (BookingOperationCoordinator.LockLease ignored =coordinator.chiemKhoaGhi()) {
            try {
                phongChieuService.capNhatTenPhongChieu(maHopLe,tenMoi);
            } catch (ValidationException e) {
                throw new AdminOperationNotAllowedException( e.getMessage(), e);
            }
            PhongChieu phong =phongChieuService.timPhongChieuTheoMa(maHopLe);
            return ResponseEntity.ok(taoResponse(phong));
        }
    }

    /**
     * PUT /api/admin/rooms/{maPhong}/status
     *
     * Cập nhật trạng thái phòng chiếu.
     */
    @PutMapping("/{maPhong}/status")
    public ResponseEntity<AdminRoomResponse> capNhatTrangThaiPhong(
            @PathVariable String maPhong,
            @RequestBody UpdateRoomStatusRequest request)
            throws EntityNotFoundException, ValidationException {
        String maHopLe = kiemTraChuoi( maPhong,"Mã phòng chiếu");
        TrangThaiPhongChieu trangThaiMoi =chuyenTrangThai(request.trangThai());
        try (BookingOperationCoordinator.LockLease ignored =coordinator.chiemKhoaGhi()) {
            try {
                phongChieuService.capNhatTrangThai( maHopLe,trangThaiMoi);
            } catch (ValidationException e) {
                throw new AdminOperationNotAllowedException( e.getMessage(), e);
            }
            PhongChieu phong =phongChieuService.timPhongChieuTheoMa(maHopLe);
            return ResponseEntity.ok(taoResponse(phong));
        }
    }
}