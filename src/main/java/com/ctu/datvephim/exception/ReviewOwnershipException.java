package com.ctu.datvephim.exception;

/**
 * Ngoại lệ báo khách hàng không sở hữu đánh giá đang được yêu cầu sửa hoặc xóa.
 *
 * Kế thừa BookingNotAllowedException để giữ tương thích với hợp đồng Java Core hiện có.
 *
 * Tại tầng REST API, ngoại lệ này được chuyển thành HTTP 404 NOT_FOUND.
 */
public class ReviewOwnershipException extends BookingNotAllowedException {

    private static final long serialVersionUID = 1L;

    public ReviewOwnershipException(String message) {
        super(message);
    }
}