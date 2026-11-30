package com.ctu.datvephim.dto.request;
/**
 * Dữ liệu client gửi lên khi cập nhật tên phòng chiếu.
 */
public record UpdateRoomRequest(
        String tenPhongChieu) {
}