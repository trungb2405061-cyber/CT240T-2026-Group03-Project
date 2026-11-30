package com.ctu.datvephim.dto.request;

/**
 * Dữ liệu cập nhật trạng thái suất chiếu.
 *
 * Không sử dụng DTO này để hủy suất chiếu.
 * Hủy suất chiếu phải gọi endpoint /cancel.
 */
public record UpdateShowtimeStatusRequest(
        String trangThai
) {
}