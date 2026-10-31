package com.ctu.datvephim.exception;

/**
 * Ngoại lệ báo ghế không khả dụng để đặt vé.
 */
public class SeatUnavailableException extends Exception{
		/**
	 * Khởi tạo ngoại lệ với thông báo chi tiết.
	 *
	 * Hậu điều kiện:
	 * - Thông báo được chuyển đến lớp Exception cha.
	 *
	 * @param message nội dung mô tả nguyên nhân lỗi
	 */
	public SeatUnavailableException (String message) {
		super(message);
	}
}
