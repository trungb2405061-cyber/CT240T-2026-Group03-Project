package com.ctu.datvephim.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ctu.datvephim.dto.response.MovieDetailResponse;
import com.ctu.datvephim.dto.response.MovieResponse;
import com.ctu.datvephim.exception.EntityNotFoundException;
import com.ctu.datvephim.exception.InvalidRequestParameterException;
import com.ctu.datvephim.model.Phim;
import com.ctu.datvephim.service.MovieService;

@RestController
@RequestMapping("/api/movies")
public class MovieController {

    private final MovieService movieService;
    // Constructor Injection
    public MovieController(MovieService movieService) {
        this.movieService = movieService;
    }
    
    /**
     * API lấy danh sách phim đang kinh doanh, có hỗ trợ tìm kiếm theo tên phim.
     *
     * Ví dụ:
     * - GET /api/movies : tất cả phim đang kinh doanh.
     * - GET /api/movies?keyword=avatar : phim đang kinh doanh có tên chứa avatar.
     *
     * Quy tắc keyword:
     * - Không truyền keyword: lấy tất cả phim đang kinh doanh.
     * - Có truyền keyword: loại khoảng trắng đầu/cuối rồi tìm theo một phần tên,
     *   không phân biệt chữ hoa và chữ thường.
     * - keyword rỗng hoặc chỉ có khoảng trắng: bị từ chối.
     *
     * Việc lọc và tìm kiếm do MovieService thực hiện, Controller không tự lọc.
     *
     * @param keyword từ khóa tìm kiếm, không bắt buộc
     * @return HTTP 200 cùng danh sách phim (có thể rỗng)
     * @throws InvalidRequestParameterException nếu keyword được truyền nhưng rỗng
     *         hoặc chỉ có khoảng trắng (GlobalExceptionHandler trả HTTP 400)
     */
    @GetMapping
    public ResponseEntity<List<MovieResponse>> layDanhSachPhim(
            @RequestParam(name = "keyword", required = false) String keyword) {
        List<Phim> danhSachPhim;
        if (keyword == null) {
            // Không truyền keyword: lấy toàn bộ phim đang kinh doanh
            danhSachPhim = movieService.layPhimDangKinhDoanh();
        } else {
            // Có truyền keyword: loại khoảng trắng đầu/cuối rồi kiểm tra
            String tuKhoa = keyword.trim();
            if (tuKhoa.isEmpty()) {
                throw new InvalidRequestParameterException("Tham số keyword không được để trống");
            }
            danhSachPhim = movieService.timPhimDangKinhDoanhTheoTen(tuKhoa);
        }

        List<MovieResponse> ketQua = danhSachPhim.stream().map(MovieResponse::from).toList();
        return ResponseEntity.ok(ketQua);
    }

    /**
     * API xem chi tiết một phim đang kinh doanh.
     *
     * Ví dụ: GET /api/movies/P001
     *
     * @param maPhim mã phim lấy từ đường dẫn
     * @return HTTP 200 cùng thông tin chi tiết phim
     * @throws EntityNotFoundException nếu phim không tồn tại hoặc đã ngừng kinh doanh
     *         (GlobalExceptionHandler trả HTTP 404)
     */
    @GetMapping("/{maPhim}")
    public ResponseEntity<MovieDetailResponse> xemChiTietPhim(
            @PathVariable("maPhim") String maPhim) throws EntityNotFoundException {
        Phim phim = movieService.timPhimDangKinhDoanhTheoMa(maPhim);
        return ResponseEntity.ok(MovieDetailResponse.from(phim));
    }
}