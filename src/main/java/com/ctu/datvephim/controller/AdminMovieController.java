package com.ctu.datvephim.controller;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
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
import com.ctu.datvephim.dto.request.CreateMovieRequest;
import com.ctu.datvephim.dto.request.MovieGenreRequest;
import com.ctu.datvephim.dto.request.UpdateMovieRequest;
import com.ctu.datvephim.dto.response.AdminMovieResponse;
import com.ctu.datvephim.exception.AdminOperationNotAllowedException;
import com.ctu.datvephim.exception.DuplicateKeyException;
import com.ctu.datvephim.exception.EntityNotFoundException;
import com.ctu.datvephim.exception.InvalidRequestParameterException;
import com.ctu.datvephim.exception.ValidationException;
import com.ctu.datvephim.model.Phim;
import com.ctu.datvephim.model.TheLoai;
import com.ctu.datvephim.service.MovieService;
import com.ctu.datvephim.util.MovieImageValidator;

/**
 * REST API quản lý phim dành cho vai trò QUAN_LY (/api/admin/movies).
 *
 * Phối hợp với {@link MovieService} và {@link BookingOperationCoordinator}
 * dùng chung để bảo đảm tính nhất quán giữa quản lý phim, quản lý suất chiếu,
 * đặt vé và đánh giá phim.
 */
@RestController
@RequestMapping("/api/admin/movies")
public class AdminMovieController {

    private final MovieService movieService;
    private final BookingOperationCoordinator coordinator;

    public AdminMovieController(MovieService movieService) {
        this(movieService, new BookingOperationCoordinator());
    }

    public AdminMovieController(
            MovieService movieService,
            BookingOperationCoordinator coordinator) {
        this.movieService = Objects.requireNonNull(movieService, "MovieService không được null!");
        this.coordinator = Objects.requireNonNull(coordinator, "BookingOperationCoordinator không được null!");
    }

    @Autowired
    public AdminMovieController(
            MovieService movieService,
            ObjectProvider<BookingOperationCoordinator> coordinatorProvider) {
        this(movieService, coordinatorProvider.getIfAvailable(BookingOperationCoordinator::new));
    }

    /**
     * GET /api/admin/movies
     *
     * Lấy toàn bộ danh sách phim (bao gồm cả phim đang kinh doanh và đã ngừng kinh doanh).
     */
    @GetMapping
    public ResponseEntity<List<AdminMovieResponse>> layTatCaPhim() {
        List<AdminMovieResponse> ketQua = coordinator.thucThiDoc(() ->
                movieService.layTatCaPhim().stream()
                        .map(AdminMovieResponse::from)
                        .toList());
        return ResponseEntity.ok(ketQua);
    }

    /**
     * GET /api/admin/movies/{maPhim}
     *
     * Xem chi tiết một phim theo mã (bao gồm cả phim đã ngừng kinh doanh).
     */
    @GetMapping("/{maPhim}")
    public ResponseEntity<AdminMovieResponse> layChiTietPhim(
            @PathVariable("maPhim") String maPhim)
            throws EntityNotFoundException {
        String maHopLe = kiemTraChuoiBatBuoc(maPhim, "Mã phim");
        AdminMovieResponse ketQua = coordinator.thucThiDocCoNgoaiLe(() ->
                AdminMovieResponse.from(movieService.timPhimTheoMa(maHopLe)));
        return ResponseEntity.ok(ketQua);
    }

    /**
     * POST /api/admin/movies
     *
     * Thêm phim mới ở trạng thái đang kinh doanh.
     */
    @PostMapping
    public ResponseEntity<AdminMovieResponse> themPhim(
            @RequestBody CreateMovieRequest request)
            throws ValidationException, DuplicateKeyException {
        if (request == null) {
            throw new InvalidRequestParameterException("Dữ liệu thêm phim không được để trống");
        }

        String maPhim = kiemTraChuoiBatBuoc(request.maPhim(), "Mã phim");
        String tenPhim = kiemTraChuoiBatBuoc(request.tenPhim(), "Tên phim");
        LocalDate ngayPhatHanh = kiemTraNgayPhatHanh(request.ngayPhatHanh());
        int thoiLuong = kiemTraThoiLuong(request.thoiLuong());
        String tenDaoDien = kiemTraChuoiBatBuoc(request.tenDaoDien(), "Tên đạo diễn");
        String quocGia = kiemTraChuoiBatBuoc(request.quocGia(), "Quốc gia");
        String moTa = request.moTa() == null ? "" : request.moTa().trim();
        List<TheLoai> theLoai = chuyenDanhSachTheLoai(request.theLoai());
        List<String> dienVien = chuanHoaDanhSachDienVien(request.dienVien());
        byte[] hinhAnh = request.hinhAnh();
        MovieImageValidator.kiemTraHinhAnh(hinhAnh);

        Phim phimMoi = new Phim(
                maPhim,
                tenPhim,
                ngayPhatHanh,
                thoiLuong,
                tenDaoDien,
                quocGia,
                moTa,
                hinhAnh,
                theLoai,
                dienVien,
                true);

        try (BookingOperationCoordinator.LockLease ignored = coordinator.chiemKhoaGhi()) {
            movieService.themPhim(phimMoi);
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(AdminMovieResponse.from(phimMoi));
        }
    }

    /**
     * PUT /api/admin/movies/{maPhim}
     *
     * Cập nhật thông tin quản lý của phim.
     * Giữ nguyên mã phim, hình ảnh hiện có, điểm xếp hạng, số lượng đánh giá và trạng thái kinh doanh.
     */
    @PutMapping("/{maPhim}")
    public ResponseEntity<AdminMovieResponse> capNhatPhim(
            @PathVariable("maPhim") String maPhim,
            @RequestBody UpdateMovieRequest request)
            throws ValidationException, EntityNotFoundException {
        if (request == null) {
            throw new InvalidRequestParameterException("Dữ liệu cập nhật phim không được để trống");
        }

        String maHopLe = kiemTraChuoiBatBuoc(maPhim, "Mã phim");
        String tenPhim = kiemTraChuoiBatBuoc(request.tenPhim(), "Tên phim");
        LocalDate ngayPhatHanh = kiemTraNgayPhatHanh(request.ngayPhatHanh());
        int thoiLuong = kiemTraThoiLuong(request.thoiLuong());
        String tenDaoDien = kiemTraChuoiBatBuoc(request.tenDaoDien(), "Tên đạo diễn");
        String quocGia = kiemTraChuoiBatBuoc(request.quocGia(), "Quốc gia");
        String moTa = request.moTa() == null ? "" : request.moTa().trim();
        List<TheLoai> theLoai = chuyenDanhSachTheLoai(request.theLoai());
        List<String> dienVien = chuanHoaDanhSachDienVien(request.dienVien());
        byte[] hinhAnhMoi = request.hinhAnh();
        MovieImageValidator.kiemTraHinhAnh(hinhAnhMoi);

        try (BookingOperationCoordinator.LockLease ignored = coordinator.chiemKhoaGhi()) {
            Phim phimHienTai = movieService.timPhimTheoMa(maHopLe);
            byte[] hinhAnhCapNhat = hinhAnhMoi != null
                    ? hinhAnhMoi
                    : (phimHienTai != null ? phimHienTai.getHinhAnh() : null);
            boolean dangKinhDoanhHienTai = phimHienTai == null || phimHienTai.isDangKinhDoanh();

            Phim duLieuCapNhat = new Phim(
                    maHopLe,
                    tenPhim,
                    ngayPhatHanh,
                    thoiLuong,
                    tenDaoDien,
                    quocGia,
                    moTa,
                    hinhAnhCapNhat,
                    theLoai,
                    dienVien,
                    dangKinhDoanhHienTai);

            try {
                movieService.capNhatPhim(duLieuCapNhat);
            } catch (IllegalStateException ex) {
                throw new AdminOperationNotAllowedException(ex.getMessage(), ex);
            }

            Phim phimSauCapNhat = movieService.timPhimTheoMa(maHopLe);
            return ResponseEntity.ok(AdminMovieResponse.from(phimSauCapNhat));
        }
    }

    /**
     * POST /api/admin/movies/{maPhim}/deactivate
     *
     * Ngừng kinh doanh phim khi không còn suất chiếu sắp diễn ra hoặc đang diễn ra.
     */
    @PostMapping("/{maPhim}/deactivate")
    public ResponseEntity<AdminMovieResponse> ngungKinhDoanh(
            @PathVariable("maPhim") String maPhim)
            throws EntityNotFoundException {
        String maHopLe = kiemTraChuoiBatBuoc(maPhim, "Mã phim");

        try (BookingOperationCoordinator.LockLease ignored = coordinator.chiemKhoaGhi()) {
            try {
                movieService.ngungKinhDoanh(maHopLe);
            } catch (IllegalStateException ex) {
                throw new AdminOperationNotAllowedException(ex.getMessage(), ex);
            }

            Phim phimSauCapNhat = movieService.timPhimTheoMa(maHopLe);
            return ResponseEntity.ok(AdminMovieResponse.from(phimSauCapNhat));
        }
    }

    /**
     * POST /api/admin/movies/{maPhim}/activate
     *
     * Mở lại kinh doanh một phim đã ngừng kinh doanh.
     */
    @PostMapping("/{maPhim}/activate")
    public ResponseEntity<AdminMovieResponse> moKinhDoanh(
            @PathVariable("maPhim") String maPhim)
            throws EntityNotFoundException {
        String maHopLe = kiemTraChuoiBatBuoc(maPhim, "Mã phim");

        try (BookingOperationCoordinator.LockLease ignored = coordinator.chiemKhoaGhi()) {
            try {
                movieService.moKinhDoanh(maHopLe);
            } catch (IllegalStateException ex) {
                throw new AdminOperationNotAllowedException(ex.getMessage(), ex);
            }

            Phim phimSauCapNhat = movieService.timPhimTheoMa(maHopLe);
            return ResponseEntity.ok(AdminMovieResponse.from(phimSauCapNhat));
        }
    }

    private static String kiemTraChuoiBatBuoc(String giaTri, String tenTruong) {
        if (giaTri == null || giaTri.isBlank()) {
            throw new InvalidRequestParameterException(tenTruong + " không được để trống");
        }
        return giaTri.trim();
    }

    private static LocalDate kiemTraNgayPhatHanh(LocalDate ngayPhatHanh) {
        if (ngayPhatHanh == null) {
            throw new InvalidRequestParameterException("Ngày phát hành không được để trống");
        }
        return ngayPhatHanh;
    }

    private static int kiemTraThoiLuong(Integer thoiLuong) {
        if (thoiLuong == null || thoiLuong <= 0) {
            throw new InvalidRequestParameterException("Thời lượng phim phải lớn hơn 0");
        }
        return thoiLuong;
    }

    private static List<TheLoai> chuyenDanhSachTheLoai(List<MovieGenreRequest> danhSach) {
        if (danhSach == null || danhSach.isEmpty()) {
            return List.of();
        }

        List<TheLoai> ketQua = new ArrayList<>(danhSach.size());
        for (int i = 0; i < danhSach.size(); i++) {
            MovieGenreRequest item = danhSach.get(i);
            if (item == null) {
                throw new InvalidRequestParameterException("Thông tin thể loại thứ " + (i + 1) + " không được để trống");
            }
            String maTheLoai = kiemTraChuoiBatBuoc(item.maTheLoai(), "Mã thể loại");
            String tenTheLoai = kiemTraChuoiBatBuoc(item.tenTheLoai(), "Tên thể loại");
            String moTa = item.moTa() == null ? "" : item.moTa().trim();
            ketQua.add(new TheLoai(maTheLoai, tenTheLoai, moTa));
        }
        return ketQua;
    }

    private static List<String> chuanHoaDanhSachDienVien(List<String> danhSach) {
        if (danhSach == null || danhSach.isEmpty()) {
            return List.of();
        }

        List<String> ketQua = new ArrayList<>(danhSach.size());
        for (int i = 0; i < danhSach.size(); i++) {
            String tenDienVien = danhSach.get(i);
            if (tenDienVien == null || tenDienVien.isBlank()) {
                throw new InvalidRequestParameterException("Tên diễn viên thứ " + (i + 1) + " không được để trống");
            }
            ketQua.add(tenDienVien.trim());
        }
        return ketQua;
    }
}
