package com.ctu.datvephim.service;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.ctu.datvephim.exception.*;
import com.ctu.datvephim.model.*;
import com.ctu.datvephim.repository.InMemoryRepository;

/** F31: fault injection trên kho thật, không chỉ verify số lần gọi mock. */
class DanhGiaRollbackIntegrationTest {
    private final RuntimeException original = new IllegalStateException("Lỗi thống kê chủ động");
    private boolean failStats, failCompensation;
    private final InMemoryRepository<Phim, String> films = new InMemoryRepository<>() {
        @Override public void update(String id, Phim p) throws EntityNotFoundException {
            if (failStats) throw original;
            super.update(id, p);
        }
    };
    private final InMemoryRepository<DanhGiaPhim, String> reviews = new InMemoryRepository<>() {
        @Override public boolean deleteById(String id) {
            if (failCompensation) throw original;
            return super.deleteById(id);
        }
        @Override public void save(String id, DanhGiaPhim review) throws DuplicateKeyException {
            if (failCompensation) throw original;
            super.save(id, review);
        }
    };
    private final InMemoryRepository<VeXemPhim, String> tickets = new InMemoryRepository<>();
    private final DanhGiaService service = new DanhGiaService(reviews, films, tickets);
    private Phim film;
    private KhachHang customer;

    @BeforeEach void fixture() throws Exception {
        film = new Phim("P01", "Phim", LocalDate.of(2025, 1, 1), 120, "Đạo diễn", "VN", "", null, List.of(), List.of(), true);
        films.save("P01", film);
        customer = new KhachHang("KH01", "hash-test", TrangThaiTaiKhoan.HOAT_DONG,
                "Khách", "a@example.com", "0901234567", LocalDate.of(2000, 1, 1), "CT", null);
        PhongChieu room = new PhongChieu("PC01", "Phòng", TrangThaiPhongChieu.HOAT_DONG);
        Ghe seat = new Ghe("G01", "A1", LoaiGhe.GHE_THUONG, room, BigDecimal.ZERO);
        room.themGhe(seat);
        LocalDateTime start = LocalDateTime.now().minusDays(2);
        BigDecimal price = BigDecimal.valueOf(80000);
        SuatChieu show = new SuatChieu("SC01", start, start.plusHours(2), price, room, TrangThaiSuatChieu.DA_KET_THUC, film);
        tickets.save("VE01", new VeXemPhim("VE01", show, seat, start.minusDays(1), customer, price));
    }
    private void assertStats(double score, int count) {
        assertEquals(score, film.getXepHang(), 1e-9);
        assertEquals(count, film.getSoLuongDanhGia());
        assertEquals(count, reviews.count());
    }
    @Test void createRollsBack() {
        failStats = true;
        assertSame(original, assertThrows(IllegalStateException.class, () -> service.guiDanhGia(customer, "P01", 5, "Hay")));
        assertStats(0, 0);
    }
    @Test void updateRollsBack() throws Exception {
        DanhGiaPhim r = service.guiDanhGia(customer, "P01", 5, "Cũ");
        failStats = true;
        assertSame(original, assertThrows(IllegalStateException.class, () -> service.capNhatDanhGia(r.getMaDanhGia(), customer, 1, "Mới")));
        DanhGiaPhim stored = reviews.findById(r.getMaDanhGia()).orElseThrow();
        assertEquals(5, stored.getDiem());
        assertEquals("Cũ", stored.getNoiDung());
        assertStats(5, 1);
    }
    @Test void deleteRollsBack() throws Exception {
        DanhGiaPhim r = service.guiDanhGia(customer, "P01", 5, "Cũ");
        failStats = true;
        assertSame(original, assertThrows(IllegalStateException.class, () -> service.xoaDanhGia(r.getMaDanhGia(), customer)));
        assertSame(r, reviews.findById(r.getMaDanhGia()).orElseThrow());
        assertStats(5, 1);
    }
    @Test void deleteSameExceptionDoesNotMaskOriginal() throws Exception {
        DanhGiaPhim r = service.guiDanhGia(customer, "P01", 5, "Cũ");
        failStats = true;
        // Chỉ làm save bù thất bại, không làm thao tác delete đầu tiên thất bại.
        // Dùng kho riêng để phân biệt 2 bước một cách rõ ràng.
        InMemoryRepository<DanhGiaPhim, String> failSave = new InMemoryRepository<>() {
            @Override public void save(String id, DanhGiaPhim value) throws DuplicateKeyException {
                if (failCompensation) throw original;
                super.save(id, value);
            }
        };
        failSave.save(r.getMaDanhGia(), r);
        DanhGiaService other = new DanhGiaService(failSave, films, tickets);
        failCompensation = true;
        assertSame(original, assertThrows(IllegalStateException.class, () -> other.xoaDanhGia(r.getMaDanhGia(), customer)));
        // Không khẳng định dữ liệu đã rollback khi chính rollback thất bại.
    }
    @Test void createSameExceptionDoesNotMaskOriginal() {
        InMemoryRepository<DanhGiaPhim, String> failDelete = new InMemoryRepository<>() {
            @Override public boolean deleteById(String id) { throw original; }
        };
        DanhGiaService other = new DanhGiaService(failDelete, films, tickets);
        failStats = true;
        assertSame(original, assertThrows(IllegalStateException.class, () -> other.guiDanhGia(customer, "P01", 5, "Hay")));
    }
}
