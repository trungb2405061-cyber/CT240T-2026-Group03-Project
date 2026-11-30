package com.ctu.datvephim.dto.request;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import com.ctu.datvephim.exception.InvalidRequestParameterException;

/**
 * DTO tiếp nhận yêu cầu tạo hoặc cập nhật đánh giá phim.
 *
 * Chỉ tiếp nhận điểm và nội dung nhận xét.
 * Khách hàng thực hiện đánh giá được xác định từ Spring Security.
 *
 * @param diem điểm đánh giá từ 1 đến 5
 * @param noiDung nội dung nhận xét, có thể để trống
 */
public record ReviewRequest(
        Integer diem,
        String noiDung) {

    /**
     * Kiểm tra dữ liệu khi khởi tạo DTO.
     */
    public ReviewRequest {
        if (diem == null) 
            throw new InvalidRequestParameterException("Điểm đánh giá không được để trống");
        
        if (diem < 1 || diem > 5) 
            throw new InvalidRequestParameterException("Điểm đánh giá phải nằm trong khoảng từ 1 đến 5");
        
    }

    /**
     * Tiếp nhận JSON và kiểm tra đúng kiểu dữ liệu.
     *
     * Không cho phép tự động chuyển điểm thập phân hoặc chuỗi ký tự thành số nguyên.
     */
    @JsonCreator(mode = JsonCreator.Mode.PROPERTIES)
    public static ReviewRequest fromJson(
            @JsonProperty("diem") Object diem,
            @JsonProperty("noiDung") Object noiDung) {

        if (!(diem instanceof Integer diemSo)) 
            throw new InvalidRequestParameterException("Điểm đánh giá phải là số nguyên từ 1 đến 5");
        
        if (noiDung != null && !(noiDung instanceof String)) 
            throw new InvalidRequestParameterException("Nội dung đánh giá phải là chuỗi ký tự");
        
        return new ReviewRequest(diemSo, (String) noiDung);
    }
}