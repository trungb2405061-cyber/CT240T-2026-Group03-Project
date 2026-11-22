package com.ctu.datvephim.testutil;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.ctu.datvephim.exception.DuplicateKeyException;
import com.ctu.datvephim.model.Phim;
import com.ctu.datvephim.model.PhongChieu;
import com.ctu.datvephim.model.SuatChieu;
import com.ctu.datvephim.model.TrangThaiPhongChieu;
import com.ctu.datvephim.model.TrangThaiSuatChieu;
import com.ctu.datvephim.repository.IGenericRepository;

/**
 * Dữ liệu dùng chung cho kiểm thử tích hợp API catalog.
 *
 * Chỉ sử dụng trong src/test/java.
 */
public final class CatalogTestFixture {

    private CatalogTestFixture() {
    }

    public static Phim taoPhim(String maPhim, String tenPhim, boolean dangKinhDoanh) {
        return new Phim(maPhim, tenPhim, LocalDate.of(2025, 1, 1), 120, "Đạo diễn mẫu", "Việt Nam",
                "Nội dung kiểm thử", null, List.of(), List.of("Diễn viên mẫu"), dangKinhDoanh);
    }

    public static SuatChieu taoSuat(String ma, Phim phim, PhongChieu phong, LocalDateTime batDau, String giaVe) {
        return new SuatChieu(ma, batDau, batDau.plusMinutes(135), new BigDecimal(giaVe), phong, TrangThaiSuatChieu.SAP_CHIEU, phim);
    }

    /**
     * Xóa dữ liệu catalog để mỗi test có trạng thái riêng.
     */
    public static void reset(IGenericRepository<Phim, String> phimRepo, IGenericRepository<PhongChieu, String> phongRepo, IGenericRepository<SuatChieu, String> suatRepo) {
        suatRepo.findAll().forEach(s -> suatRepo.deleteById(s.getMaSuatChieu()));

        phongRepo.findAll().forEach(p -> phongRepo.deleteById(p.getMaPhongChieu()));

        phimRepo.findAll().forEach(p -> phimRepo.deleteById(p.getMaPhim()));
    }

    /**
     * Nạp dữ liệu theo quy ước Công việc II.
     */
    public static void napDuLieu(IGenericRepository<Phim, String> phimRepo, IGenericRepository<PhongChieu, String> phongRepo, IGenericRepository<SuatChieu, String> suatRepo)
            throws DuplicateKeyException {

        Phim p1 = taoPhim("P001", "Avatar", true);
        Phim p2 = taoPhim("P002", "Avengers", true);
        Phim p3 = taoPhim("P003", "Avatar cũ", false);

        phimRepo.save(p1.getMaPhim(), p1);
        phimRepo.save(p2.getMaPhim(), p2);
        phimRepo.save(p3.getMaPhim(), p3);

        PhongChieu pc1 = new PhongChieu("PC01", "Phòng 1", TrangThaiPhongChieu.HOAT_DONG);
        PhongChieu pc2 = new PhongChieu("PC02", "Phòng 2", TrangThaiPhongChieu.NGUNG_HOAT_DONG);

        phongRepo.save(pc1.getMaPhongChieu(), pc1);
        phongRepo.save(pc2.getMaPhongChieu(), pc2);

        LocalDateTime moc = LocalDateTime.now().withSecond(0).withNano(0);

        SuatChieu sc001 = taoSuat("SC001", p1, pc1, moc.plusDays(2), "80000");
        SuatChieu sc002 = taoSuat("SC002", p1, pc1, moc.plusDays(3), "60000");
        SuatChieu sc003 = taoSuat("SC003", p2, pc1, moc.plusDays(1), "70000");
        SuatChieu sc004 = taoSuat("SC004", p1, pc1, moc.minusDays(2), "50000");
        SuatChieu sc005 = taoSuat("SC005", p3, pc1, moc.plusDays(4), "90000");
        SuatChieu sc006 = taoSuat("SC006", p1, pc2, moc.plusDays(5), "75000");

        suatRepo.save("SC001", sc001);
        suatRepo.save("SC002", sc002);
        suatRepo.save("SC003", sc003);
        suatRepo.save("SC004", sc004);
        suatRepo.save("SC005", sc005);
        suatRepo.save("SC006", sc006);
    }
}
