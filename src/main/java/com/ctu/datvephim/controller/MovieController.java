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
import com.ctu.datvephim.dto.response.MovieDetailResponse;
import com.ctu.datvephim.dto.response.MovieResponse;
import com.ctu.datvephim.exception.EntityNotFoundException;
import com.ctu.datvephim.exception.InvalidRequestParameterException;
import com.ctu.datvephim.model.Phim;
import com.ctu.datvephim.service.MovieService;

/**
 * REST Controller cung cấp các API tra cứu phim công khai.
 *
 * Hỗ trợ lấy danh sách phim đang kinh doanh, tìm kiếm theo tên và xem thông tin chi tiết của một phim.
 *
 * Ủy nhiệm nghiệp vụ cho MovieService và chuyển đổi dữ liệu thành Response DTO trong phạm vi Read Lock của Coordinator để bảo đảm tính nhất quán khi đọc.
 */
@RestController
@RequestMapping("/api/movies")
public class MovieController {

    private final MovieService movieService;
    private final BookingOperationCoordinator coordinator;

    public MovieController(MovieService movieService) {
        this(movieService, new BookingOperationCoordinator());
    }

    public MovieController(MovieService movieService, BookingOperationCoordinator coordinator) {
        this.movieService = Objects.requireNonNull(movieService, "MovieService không được null!");
        this.coordinator = Objects.requireNonNull(coordinator, "BookingOperationCoordinator không được null!");
    }

    @Autowired
    public MovieController(
            MovieService movieService,
            ObjectProvider<BookingOperationCoordinator> coordinatorProvider) {
        this(movieService, coordinatorProvider.getIfAvailable(BookingOperationCoordinator::new));
    }

    /**
     * API lấy danh sách phim đang kinh doanh, có hỗ trợ tìm kiếm theo tên phim.
     *
     * Tạo Response DTO dưới Read Lock của {@link BookingOperationCoordinator} để bảo đảm dữ liệu phim và thống kê đánh giá nhất quán khi có thao tác ghi đồng thời.
     *
     * @param keyword từ khóa tìm kiếm, không bắt buộc
     * @return HTTP 200 cùng danh sách phim (có thể rỗng)
     * @throws InvalidRequestParameterException nếu keyword được truyền nhưng rỗng
     *         hoặc chỉ có khoảng trắng (GlobalExceptionHandler trả HTTP 400)
     */
    @GetMapping
    public ResponseEntity<List<MovieResponse>> layDanhSachPhim(
            @RequestParam(name = "keyword", required = false) String keyword) {
        if (keyword != null && keyword.trim().isEmpty()) {
            throw new InvalidRequestParameterException("Tham số keyword không được để trống");
        }
        String tuKhoa = keyword == null ? null : keyword.trim();

        List<MovieResponse> ketQua = coordinator.thucThiDoc(() -> {
            List<Phim> danhSachPhim = tuKhoa == null
                    ? movieService.layPhimDangKinhDoanh()
                    : movieService.timPhimDangKinhDoanhTheoTen(tuKhoa);
            return danhSachPhim.stream().map(MovieResponse::from).toList();
        });
        return ResponseEntity.ok(ketQua);
    }

    /**
     * API xem chi tiết một phim đang kinh doanh.
     *
     * Tạo {@link MovieDetailResponse} dưới Read Lock để bảo đảm các thuộc tính và thống kê nhất quán.
     *
     * @param maPhim mã phim lấy từ đường dẫn
     * @return HTTP 200 cùng thông tin chi tiết phim
     * @throws EntityNotFoundException nếu phim không tồn tại hoặc đã ngừng kinh doanh
     */
    @GetMapping("/{maPhim}")
    public ResponseEntity<MovieDetailResponse> xemChiTietPhim(
            @PathVariable("maPhim") String maPhim) throws EntityNotFoundException {
        MovieDetailResponse response = coordinator.thucThiDocCoNgoaiLe(() -> {
            Phim phim = movieService.timPhimDangKinhDoanhTheoMa(maPhim);
            return MovieDetailResponse.from(phim);
        });
        return ResponseEntity.ok(response);
    }
}
