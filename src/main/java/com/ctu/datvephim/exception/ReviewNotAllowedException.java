package com.ctu.datvephim.exception;

/**
 * Ngoại lệ báo thao tác đánh giá phim bị từ chối do chưa đáp ứng điều kiện nghiệp vụ.
 *
 * Kế thừa {@link BookingNotAllowedException} để bảo toàn khả năng tương thích ngược
 * với các kiểm thử Java Core hiện có, đồng thời cho phép {@code GlobalExceptionHandler}
 * phân biệt chính xác và ánh xạ thành HTTP 409 với mã lỗi {@code REVIEW_NOT_ALLOWED}.
 */
public class ReviewNotAllowedException extends BookingNotAllowedException {

    /**
     * Khởi tạo ngoại lệ với thông báo chi tiết.
     *
     * @param message nội dung mô tả nguyên nhân không đủ điều kiện đánh giá
     */
    public ReviewNotAllowedException(String message) {
        super(message);
    }
}
