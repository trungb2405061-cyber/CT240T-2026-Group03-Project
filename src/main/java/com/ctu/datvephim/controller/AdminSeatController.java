package com.ctu.datvephim.controller;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ctu.datvephim.concurrent.BookingOperationCoordinator;
import com.ctu.datvephim.dto.request.CreateSeatRequest;
import com.ctu.datvephim.dto.request.UpdateSeatRequest;
import com.ctu.datvephim.dto.response.AdminSeatResponse;
import com.ctu.datvephim.exception.AdminOperationNotAllowedException;
import com.ctu.datvephim.exception.EntityNotFoundException;
import com.ctu.datvephim.exception.ValidationException;
import com.ctu.datvephim.model.Ghe;
import com.ctu.datvephim.model.LoaiGhe;
import com.ctu.datvephim.model.PhongChieu;
import com.ctu.datvephim.service.PhongChieuService;

/**
 * REST API quản lý ghế vật lý thuộc phòng chiếu.
 *
 * Chỉ dành cho QUAN_LY.
 * Không dùng API sơ đồ ghế theo suất chiếu của khách hàng.
 */
@RestController
@RequestMapping("/api/admin/rooms/{maPhong}/seats")
public class AdminSeatController {

    private final PhongChieuService phongChieuService;
    private final BookingOperationCoordinator coordinator;
    public AdminSeatController(
            PhongChieuService phongChieuService,
            BookingOperationCoordinator coordinator) {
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
            throw new ValidationException(tenThuocTinh + " không được để trống!");
        }
        return giaTri.trim();
    }
    /**
     * Chuyển chuỗi thành enum LoaiGhe.
     */
    private static LoaiGhe chuyenLoaiGhe(
            String giaTri) throws ValidationException {
        try {
            String giaTriHopLe = kiemTraChuoi( giaTri, "Loại ghế");
            return LoaiGhe.valueOf(giaTriHopLe.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new ValidationException( "Loại ghế không hợp lệ!");
        }
    }
    /**
     * Kiểm tra phụ phí.
     */
    private static BigDecimal kiemTraPhuPhi(
            BigDecimal phuPhi) throws ValidationException {
        if (phuPhi == null) {
            throw new ValidationException( "Phụ phí không được để trống!");
        }
        if (phuPhi.compareTo(BigDecimal.ZERO) < 0) {
            throw new ValidationException( "Phụ phí không được nhỏ hơn 0!");
        }
        return phuPhi;
    }

    /**
     * Chuyển Model Ghe thành DTO phản hồi.
     */
    private AdminSeatResponse taoResponse(Ghe ghe) {
        return new AdminSeatResponse(
                ghe.getMaGhe(),
                ghe.getSoGhe(),
                ghe.getPhongChieu().getMaPhongChieu(),
                ghe.getLoaiGhe().name(),
                ghe.getPhuPhi());
    }

    /**
     * GET /api/admin/rooms/{maPhong}/seats
     *
     * Lấy danh sách ghế vật lý thuộc phòng.
     */
    @GetMapping
    public ResponseEntity<List<AdminSeatResponse>> layDanhSachGhe(
            @PathVariable String maPhong)
            throws EntityNotFoundException, ValidationException {
        String maPhongHopLe = kiemTraChuoi( maPhong, "Mã phòng chiếu");
        try (BookingOperationCoordinator.LockLease ignored = coordinator.chiemKhoaDoc()) {
            List<AdminSeatResponse> ketQua =
                    phongChieuService.layDanhSachGhe(maPhongHopLe) .stream().map(this::taoResponse) .toList();
            return ResponseEntity.ok(ketQua);
        }
    }

    /**
     * POST /api/admin/rooms/{maPhong}/seats
     *
     * Thêm ghế vật lý vào phòng.
     */
    @PostMapping
    public ResponseEntity<AdminSeatResponse> themGhe(
            @PathVariable String maPhong,
            @RequestBody CreateSeatRequest request)
            throws EntityNotFoundException, ValidationException {
        String maPhongHopLe = kiemTraChuoi(maPhong, "Mã phòng chiếu");
        String maGhe = kiemTraChuoi( request.maGhe(), "Mã ghế");
        String soGhe = kiemTraChuoi(request.soGhe(),"Số ghế");
        LoaiGhe loaiGhe = chuyenLoaiGhe( request.loaiGhe());
        BigDecimal phuPhi = kiemTraPhuPhi( request.phuPhi());
        try (BookingOperationCoordinator.LockLease ignored = coordinator.chiemKhoaGhi()) {

            // Phải lấy phòng thật từ Repository.
            // Không dùng một đối tượng PhongChieu giả do client gửi lên.
            PhongChieu phong = phongChieuService.timPhongChieuTheoMa(maPhongHopLe);
            Ghe gheMoi = new Ghe( maGhe, soGhe, loaiGhe, phong, phuPhi);
            try {
                phongChieuService.themGhe( maPhongHopLe, gheMoi);
            } catch (ValidationException e) {
                throw new AdminOperationNotAllowedException(e.getMessage(), e);
            }
            return ResponseEntity.status(HttpStatus.CREATED) .body(taoResponse(gheMoi));
        }
    }

    /**
     * PUT /api/admin/rooms/{maPhong}/seats/{maGhe}
     *
     * Cập nhật loại ghế và phụ phí.
     *
     * Không thay đổi mã ghế hoặc số ghế.
     */
    @PutMapping("/{maGhe}")
    public ResponseEntity<AdminSeatResponse> capNhatGhe(
            @PathVariable String maPhong,
            @PathVariable String maGhe,
            @RequestBody UpdateSeatRequest request)
            throws EntityNotFoundException, ValidationException {

        String maPhongHopLe = kiemTraChuoi( maPhong, "Mã phòng chiếu");
        String maGheHopLe = kiemTraChuoi(maGhe, "Mã ghế");
        LoaiGhe loaiGheMoi = chuyenLoaiGhe( request.loaiGhe());
        BigDecimal phuPhiMoi = kiemTraPhuPhi( request.phuPhi());
        try (BookingOperationCoordinator.LockLease ignored =  coordinator.chiemKhoaGhi()) {
            try {
                phongChieuService.capNhatThongTinGhe( maPhongHopLe, maGheHopLe, loaiGheMoi, phuPhiMoi);
            } catch (ValidationException e) {
                throw new AdminOperationNotAllowedException( e.getMessage(),  e);
            }
            Ghe ghe = phongChieuService
                    .layDanhSachGhe(maPhongHopLe)
                    .stream()
                    .filter(item -> item.getMaGhe().equals(maGheHopLe))
                    .findFirst()
                    .orElseThrow(() ->  new EntityNotFoundException( "Không tìm thấy ghế " + maGheHopLe));
            return ResponseEntity.ok(taoResponse(ghe));
        }
    }

    /**
     * DELETE /api/admin/rooms/{maPhong}/seats/{maGhe}
     *
     * Xóa ghế khi đáp ứng đầy đủ điều kiện nghiệp vụ.
     */
    @DeleteMapping("/{maGhe}")
    public ResponseEntity<Void> xoaGhe(
            @PathVariable String maPhong,
            @PathVariable String maGhe)
            throws EntityNotFoundException, ValidationException {
        String maPhongHopLe = kiemTraChuoi( maPhong, "Mã phòng chiếu");
        String maGheHopLe = kiemTraChuoi( maGhe, "Mã ghế");
        try (BookingOperationCoordinator.LockLease ignored = coordinator.chiemKhoaGhi()) {
            try {
                phongChieuService.xoaGhe( maPhongHopLe,maGheHopLe);
            } catch (ValidationException e) {
                throw new AdminOperationNotAllowedException( e.getMessage(),  e);
            }
            return ResponseEntity.noContent().build();
        }
    }
}