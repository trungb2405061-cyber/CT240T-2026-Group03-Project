package com.ctu.datvephim.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ctu.datvephim.dto.response.MovieResponse;
import com.ctu.datvephim.service.MovieService;

@RestController
@RequestMapping("/api/movies")
public class MovieController {

    private final MovieService movieService;

    // Constructor Injection
    public MovieController(MovieService movieService) {
        this.movieService = movieService;
    }

    // API lấy danh sách phim đang kinh doanh
    @GetMapping
    public ResponseEntity<List<MovieResponse>> layDanhSachPhim() {

        List<MovieResponse> danhSachPhim =
                movieService.layPhimDangKinhDoanh()
                        .stream()
                        .map(MovieResponse::from)
                        .toList();

        return ResponseEntity.ok(danhSachPhim);
    }
}
