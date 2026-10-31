package com.ctu.datvephim.exception;

/**
 * Ngoại lệ báo lịch chiếu bị xung đột.
 */
public class ScheduleConflictException extends Exception{
		/**
	 * Khởi tạo ngoại lệ với thông báo chi tiết.
	 *
	 * Hậu điều kiện:
	 * - Thông báo được chuyển đến lớp Exception cha.
	 *
	 * @param message nội dung mô tả nguyên nhân lỗi
	 */
	public ScheduleConflictException (String message) {
		super(message);
	}
}
