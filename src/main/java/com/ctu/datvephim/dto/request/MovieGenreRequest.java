package com.ctu.datvephim.dto.request;

/**
 * DTO biểu diễn một thể loại phim trong yêu cầu thêm hoặc cập nhật phim.
 */
public record MovieGenreRequest(
        String maTheLoai,
        String tenTheLoai,
        String moTa) {
}
