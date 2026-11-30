package com.ctu.datvephim.dto.request;
/**
 * Dữ liệu client gửi lên khi tạo phòng chiếu.
 */
public record CreateRoomRequest(
        String maPhongChieu,
        String tenPhongChieu
) {
}