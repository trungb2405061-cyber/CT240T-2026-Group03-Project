package com.ctu.datvephim.testutil;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import com.ctu.datvephim.exception.DuplicateKeyException;
import com.ctu.datvephim.model.Ghe;
import com.ctu.datvephim.model.LoaiGhe;
import com.ctu.datvephim.model.Phim;
import com.ctu.datvephim.model.PhongChieu;
import com.ctu.datvephim.model.SuatChieu;
import com.ctu.datvephim.model.TrangThaiPhongChieu;
import com.ctu.datvephim.repository.IGenericRepository;

/**
 * Dữ liệu kiểm thử tích hợp đặt vé.
 * Chỉ sử dụng trong src/test/java.
 */
public final class BookingTestFixture {

    private BookingTestFixture() {
    }

    /**
     * Tạo một phim, phòng, hai ghế và suất chiếu tương lai.
     */
    public static DuLieu napDuLieu(
            IGenericRepository<Phim, String> phimRepository,
            IGenericRepository<PhongChieu, String> phongRepository,
            IGenericRepository<SuatChieu, String> suatRepository)
            throws DuplicateKeyException {

        String ma = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        String maPhim = "P-" + ma;
        String maPhong = "PC-" + ma;
        String maSuat = "SC-" + ma;

        Phim phim = CatalogTestFixture.taoPhim(
                maPhim,
                "Phim kiểm thử đặt vé",
                true);

        PhongChieu phong = new PhongChieu(
                maPhong,
                "Phòng kiểm thử",
                TrangThaiPhongChieu.HOAT_DONG);

        Ghe gheThuong = new Ghe(
                "G01",
                "A1",
                LoaiGhe.GHE_THUONG,
                phong,
                BigDecimal.ZERO);

        Ghe gheVip = new Ghe(
                "G02",
                "A2",
                LoaiGhe.GHE_VIP,
                phong,
                new BigDecimal("20000"));

        phong.themGhe(gheThuong);
        phong.themGhe(gheVip);

        SuatChieu suat = CatalogTestFixture.taoSuat(
                maSuat,
                phim,
                phong,
                LocalDateTime.now().plusDays(2),
                "80000");

        phimRepository.save(maPhim, phim);
        phongRepository.save(maPhong, phong);
        suatRepository.save(maSuat, suat);

        return new DuLieu(
                maPhim,
                maPhong,
                maSuat,
                gheThuong.getMaGhe(),
                gheVip.getMaGhe());
    }

    public record DuLieu(
            String maPhim,
            String maPhong,
            String maSuat,
            String maGheThuong,
            String maGheVip) {
    }
}
