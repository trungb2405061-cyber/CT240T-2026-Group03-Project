package com.ctu.datvephim.service;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;

import com.ctu.datvephim.model.NguoiDung;
import com.ctu.datvephim.repository.IGenericRepository;

/**
 * Sinh mã tài khoản khách hàng duy nhất ở backend theo định dạng {@code KH001}, {@code KH002}, ...
 *
 * Bộ đếm sử dụng {@link AtomicLong} an toàn đa luồng và tự động bỏ qua các mã đã tồn tại
 * trong Repository (ví dụ dữ liệu nạp sẵn hoặc dữ liệu fixture kiểm thử).
 */
public class AccountIdGenerator {

    private final IGenericRepository<NguoiDung, String> nguoiDungRepository;
    private final AtomicLong boDem = new AtomicLong();

    /**
     * Khởi tạo bộ sinh mã tài khoản gắn với Repository người dùng dùng chung.
     *
     * @param nguoiDungRepository Repository người dùng
     */
    public AccountIdGenerator(IGenericRepository<NguoiDung, String> nguoiDungRepository) {
        this.nguoiDungRepository = Objects.requireNonNull(
                nguoiDungRepository, "Repository người dùng không được null!");
    }

    /**
     * Tạo mã khách hàng mới chưa tồn tại trong Repository.
     *
     * @return mã tài khoản duy nhất (ví dụ {@code KH001})
     */
    public String taoMaKhachHang() {
        String ma;
        do {
            ma = String.format("KH%03d", boDem.incrementAndGet());
        } while (nguoiDungRepository.existsById(ma));
        return ma;
    }
}
