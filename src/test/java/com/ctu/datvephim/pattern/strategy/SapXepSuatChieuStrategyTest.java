package com.ctu.datvephim.pattern.strategy;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.ctu.datvephim.model.Phim;
import com.ctu.datvephim.model.PhongChieu;
import com.ctu.datvephim.model.SuatChieu;
import com.ctu.datvephim.model.TrangThaiPhongChieu;
import com.ctu.datvephim.model.TrangThaiSuatChieu;
import com.ctu.datvephim.model.VeXemPhim;
import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.service.SuatChieuService;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("Strategy Pattern – Sắp xếp suất chiếu")
class SapXepSuatChieuStrategyTest {

    @Mock
    private IGenericRepository<SuatChieu, String> suatChieuRepository;
    @Mock
    private IGenericRepository<VeXemPhim, String> veRepository;
    @Mock
    private IGenericRepository<PhongChieu, String> phongChieuRepository;
    @Mock
    private IGenericRepository<Phim, String> phimRepository;

    private SuatChieuService service;
    private LocalDateTime goc; // mốc thời gian ở tương lai, các suất lệch nhau theo giờ

    @BeforeEach
    void setUp() {
        service = new SuatChieuService(suatChieuRepository, veRepository, phongChieuRepository, phimRepository);
        goc = LocalDateTime.now().plusDays(1);
    }

    // ===================== HÀM HỖ TRỢ =====================

    private Phim taoPhim(boolean dangKinhDoanh) {
        Phim phim = mock(Phim.class);
        when(phim.isDangKinhDoanh()).thenReturn(dangKinhDoanh);
        return phim;
    }

    private PhongChieu taoPhong(TrangThaiPhongChieu tt) {
        PhongChieu phong = mock(PhongChieu.class);
        when(phong.getTrangThai()).thenReturn(tt);
        return phong;
    }

    private SuatChieu taoSuat(String ma, TrangThaiSuatChieu tt, LocalDateTime batDau, String gia,
            boolean phimKinhDoanh, TrangThaiPhongChieu trangThaiPhong) {
        // Tạo sẵn phim và phòng trước, vì không được tạo mock lồng bên trong lệnh when(...).thenReturn(...)
        Phim phim = taoPhim(phimKinhDoanh);
        PhongChieu phong = taoPhong(trangThaiPhong);
        SuatChieu s = mock(SuatChieu.class);
        when(s.getMaSuatChieu()).thenReturn(ma);
        when(s.getTrangThai()).thenReturn(tt);
        when(s.getThoiGianBatDau()).thenReturn(batDau);
        when(s.getGiaVe()).thenReturn(new BigDecimal(gia));
        when(s.getPhim()).thenReturn(phim);
        when(s.getPhongChieu()).thenReturn(phong);
        return s;
    }

    /** Suất hợp lệ để đặt vé: SAP_CHIEU, phim đang kinh doanh, phòng hoạt động. */
    private SuatChieu suat(String ma, int gioLech, String gia) {
        return taoSuat(ma, TrangThaiSuatChieu.SAP_CHIEU, goc.plusHours(gioLech), gia, true, TrangThaiPhongChieu.HOAT_DONG);
    }

    private List<String> maCuaCacSuat(List<SuatChieu> ds) {
        return ds.stream().map(SuatChieu::getMaSuatChieu).collect(Collectors.toList());
    }

    private void repositoryTraVe(List<SuatChieu> nguon) {
        doAnswer(inv -> {
            Predicate<SuatChieu> dieuKien = inv.getArgument(0);
            return nguon.stream().filter(dieuKien).collect(Collectors.toList());
        }).when(suatChieuRepository).findAllBy(ArgumentMatchers.<Predicate<? super SuatChieu>>any());
    }

    // ===================== SapXepTheoThoiGian =====================

    @Nested
    @DisplayName("SapXepTheoThoiGian")
    class TheoThoiGian {

        private final SapXepSuatChieuStrategy strategy = new SapXepTheoThoiGian();

        @Test
        @DisplayName("1.1 Giờ bắt đầu tăng dần")
        void sapXep_NhieuSuat_TangDanTheoGio() {
            List<SuatChieu> dau = List.of(suat("SC3", 5, "50000"), suat("SC1", 1, "90000"), suat("SC2", 3, "70000"));

            assertEquals(List.of("SC1", "SC2", "SC3"), maCuaCacSuat(strategy.sapXep(dau)));
        }

        @Test
        @DisplayName("1.2 Cùng giờ bắt đầu thì xếp theo mã suất chiếu")
        void sapXep_CungGio_ThuTuPhuTheoMa() {
            List<SuatChieu> dau = List.of(suat("SC9", 2, "50000"), suat("SC1", 2, "50000"), suat("SC5", 2, "50000"));

            assertEquals(List.of("SC1", "SC5", "SC9"), maCuaCacSuat(strategy.sapXep(dau)));
        }

        @Test
        @DisplayName("1.3 Danh sách đầu vào không bị sắp xếp trực tiếp; kết quả là danh sách mới")
        void sapXep_KhongThayDoiDanhSachDauVao() {
            List<SuatChieu> dau = new ArrayList<>(List.of(suat("SC3", 5, "1"), suat("SC1", 1, "1"), suat("SC2", 3, "1")));
            List<SuatChieu> banSao = new ArrayList<>(dau);

            List<SuatChieu> ketQua = strategy.sapXep(dau);

            assertNotSame(dau, ketQua);
            assertEquals(banSao, dau);
        }

        @Test
        @DisplayName("1.4 Danh sách rỗng trả về danh sách rỗng")
        void sapXep_DanhSachRong_TraVeRong() {
            assertTrue(strategy.sapXep(new ArrayList<>()).isEmpty());
        }

        @Test
        @DisplayName("1.5 Danh sách null bị từ chối")
        void sapXep_Null_NemNullPointerException() {
            assertThrows(NullPointerException.class, () -> strategy.sapXep(null));
        }
    }

    // ===================== SapXepTheoGiaVe =====================

    @Nested
    @DisplayName("SapXepTheoGiaVe")
    class TheoGiaVe {

        private final SapXepSuatChieuStrategy strategy = new SapXepTheoGiaVe();

        @Test
        @DisplayName("2.1 Giá vé cơ bản tăng dần")
        void sapXep_NhieuSuat_TangDanTheoGia() {
            List<SuatChieu> dau = List.of(suat("SC1", 1, "120000"), suat("SC2", 2, "60000"), suat("SC3", 3, "90000"));

            assertEquals(List.of("SC2", "SC3", "SC1"), maCuaCacSuat(strategy.sapXep(dau)));
        }

        @Test
        @DisplayName("2.2 Cùng giá: xếp theo thời gian bắt đầu rồi mã suất chiếu")
        void sapXep_CungGia_ThuTuPhuOnDinh() {
            List<SuatChieu> dau = List.of(
                    suat("SC4", 5, "80000"),   // cùng giá, giờ muộn nhất
                    suat("SC3", 2, "80000"),   // cùng giá, cùng giờ với SC2, mã lớn hơn
                    suat("SC2", 2, "80000"),
                    suat("SC1", 9, "50000"));  // giá thấp nhất

            assertEquals(List.of("SC1", "SC2", "SC3", "SC4"), maCuaCacSuat(strategy.sapXep(dau)));
        }

        @Test
        @DisplayName("2.3 So sánh giá bằng compareTo: 80000 và 80000.00 là bằng nhau")
        void sapXep_GiaKhacScale_XemLaBangNhau() {
            // equals() coi hai giá này khác nhau, compareTo() coi là bằng nên phải xét tiếp giờ bắt đầu
            List<SuatChieu> dau = List.of(suat("SC1", 4, "80000.00"), suat("SC2", 1, "80000"));

            assertEquals(List.of("SC2", "SC1"), maCuaCacSuat(strategy.sapXep(dau)));
        }

        @Test
        @DisplayName("2.4 Danh sách đầu vào không bị sắp xếp trực tiếp; kết quả là danh sách mới")
        void sapXep_KhongThayDoiDanhSachDauVao() {
            List<SuatChieu> dau = new ArrayList<>(List.of(suat("SC1", 1, "120000"), suat("SC2", 2, "60000")));
            List<SuatChieu> banSao = new ArrayList<>(dau);

            List<SuatChieu> ketQua = strategy.sapXep(dau);

            assertNotSame(dau, ketQua);
            assertEquals(banSao, dau);
        }

        @Test
        @DisplayName("2.5 Danh sách rỗng trả về danh sách rỗng")
        void sapXep_DanhSachRong_TraVeRong() {
            assertTrue(strategy.sapXep(new ArrayList<>()).isEmpty());
        }

        @Test
        @DisplayName("2.6 Danh sách null bị từ chối")
        void sapXep_Null_NemNullPointerException() {
            assertThrows(NullPointerException.class, () -> strategy.sapXep(null));
        }
    }

    // ===================== Tích hợp vào SuatChieuService =====================

    @Nested
    @DisplayName("SuatChieuService.laySuatChieuCoTheDatVe")
    class TichHopService {

        @Test
        @DisplayName("3.1 Không truyền Strategy: mặc định sắp xếp theo thời gian (giữ hành vi cũ)")
        void khongThamSo_MacDinhTheoThoiGian() {
            // Thứ tự theo giờ khác thứ tự theo giá, để phân biệt hai cách sắp xếp
            repositoryTraVe(List.of(suat("SC1", 5, "50000"), suat("SC2", 1, "90000"), suat("SC3", 3, "70000")));

            assertEquals(List.of("SC2", "SC3", "SC1"), maCuaCacSuat(service.laySuatChieuCoTheDatVe()));
        }

        @Test
        @DisplayName("3.2 Truyền SapXepTheoThoiGian: cùng kết quả với bản không tham số")
        void theoThoiGian_GiongBanMacDinh() {
            repositoryTraVe(List.of(suat("SC1", 5, "50000"), suat("SC2", 1, "90000"), suat("SC3", 3, "70000")));

            assertEquals(maCuaCacSuat(service.laySuatChieuCoTheDatVe()),
                    maCuaCacSuat(service.laySuatChieuCoTheDatVe(new SapXepTheoThoiGian())));
        }

        @Test
        @DisplayName("3.3 Truyền SapXepTheoGiaVe: giá tăng dần")
        void theoGiaVe_TangDanTheoGia() {
            repositoryTraVe(List.of(suat("SC1", 5, "50000"), suat("SC2", 1, "90000"), suat("SC3", 3, "70000")));

            assertEquals(List.of("SC1", "SC3", "SC2"), maCuaCacSuat(service.laySuatChieuCoTheDatVe(new SapXepTheoGiaVe())));
        }

        @Test
        @DisplayName("3.4 Có suất bị hủy: không xuất hiện")
        void suatDaHuy_BiLoai() {
            repositoryTraVe(List.of(suat("SC1", 1, "50000"),
                    taoSuat("SC2", TrangThaiSuatChieu.DA_HUY, goc.plusHours(2), "40000", true, TrangThaiPhongChieu.HOAT_DONG)));

            assertEquals(List.of("SC1"), maCuaCacSuat(service.laySuatChieuCoTheDatVe(new SapXepTheoGiaVe())));
        }

        @Test
        @DisplayName("3.5 Phim ngừng kinh doanh: không xuất hiện")
        void phimNgungKinhDoanh_BiLoai() {
            repositoryTraVe(List.of(suat("SC1", 1, "50000"),
                    taoSuat("SC2", TrangThaiSuatChieu.SAP_CHIEU, goc.plusHours(2), "40000", false, TrangThaiPhongChieu.HOAT_DONG)));

            assertEquals(List.of("SC1"), maCuaCacSuat(service.laySuatChieuCoTheDatVe(new SapXepTheoGiaVe())));
        }

        @Test
        @DisplayName("3.6 Phòng bảo trì: không xuất hiện")
        void phongBaoTri_BiLoai() {
            repositoryTraVe(List.of(suat("SC1", 1, "50000"),
                    taoSuat("SC2", TrangThaiSuatChieu.SAP_CHIEU, goc.plusHours(2), "40000", true, TrangThaiPhongChieu.BAO_TRI)));

            assertEquals(List.of("SC1"), maCuaCacSuat(service.laySuatChieuCoTheDatVe(new SapXepTheoGiaVe())));
        }

        @Test
        @DisplayName("3.7 Suất đã qua giờ bắt đầu: không xuất hiện")
        void suatDaQuaGio_BiLoai() {
            repositoryTraVe(List.of(suat("SC1", 1, "50000"),
                    taoSuat("SC2", TrangThaiSuatChieu.SAP_CHIEU, LocalDateTime.now().minusMinutes(5), "40000", true,
                            TrangThaiPhongChieu.HOAT_DONG)));

            assertEquals(List.of("SC1"), maCuaCacSuat(service.laySuatChieuCoTheDatVe(new SapXepTheoGiaVe())));
        }

        @Test
        @DisplayName("3.8 Không truyền Strategy (null): bị từ chối, không truy vấn Repository")
        void strategyNull_NemNullPointerException() {
            assertThrows(NullPointerException.class, () -> service.laySuatChieuCoTheDatVe(null));
            verify(suatChieuRepository, never()).findAllBy(ArgumentMatchers.<Predicate<? super SuatChieu>>any());
        }

        @Test
        @DisplayName("3.9 Danh sách kết quả là chỉ đọc")
        void ketQua_ChiDoc() {
            repositoryTraVe(List.of(suat("SC1", 1, "50000"), suat("SC2", 2, "60000")));
            List<SuatChieu> ketQua = service.laySuatChieuCoTheDatVe(new SapXepTheoGiaVe());

            assertThrows(UnsupportedOperationException.class, () -> ketQua.add(suat("SC9", 9, "1")));
            assertThrows(UnsupportedOperationException.class, () -> ketQua.remove(0));
            assertThrows(UnsupportedOperationException.class, () -> ketQua.set(0, suat("SC9", 9, "1")));
            assertThrows(UnsupportedOperationException.class, ketQua::clear);
        }

        @Test
        @DisplayName("3.10 Kết quả của bản mặc định cũng là chỉ đọc")
        void ketQuaMacDinh_ChiDoc() {
            repositoryTraVe(List.of(suat("SC1", 1, "50000")));

            assertThrows(UnsupportedOperationException.class,
                    () -> service.laySuatChieuCoTheDatVe().add(suat("SC9", 9, "1")));
        }

        @Test
        @DisplayName("3.11 Không sắp xếp trực tiếp danh sách do Repository đang quản lý")
        void khongSapXepDanhSachCuaRepository() {
            List<SuatChieu> cuaRepository = new ArrayList<>(List.of(suat("SC3", 5, "30000"), suat("SC1", 1, "90000"),
                    suat("SC2", 3, "60000")));
            List<SuatChieu> banSao = new ArrayList<>(cuaRepository);
            // Repository trả về chính danh sách đang giữ (không tạo bản sao)
            doReturn(cuaRepository).when(suatChieuRepository)
                    .findAllBy(ArgumentMatchers.<Predicate<? super SuatChieu>>any());

            service.laySuatChieuCoTheDatVe(new SapXepTheoGiaVe());
            service.laySuatChieuCoTheDatVe();

            assertEquals(banSao, cuaRepository);
        }

        @Test
        @DisplayName("3.12 Repository không có suất nào: trả về danh sách rỗng")
        void repositoryRong_TraVeRong() {
            repositoryTraVe(Collections.emptyList());

            assertTrue(service.laySuatChieuCoTheDatVe(new SapXepTheoGiaVe()).isEmpty());
            assertTrue(service.laySuatChieuCoTheDatVe().isEmpty());
        }

        @Test
        @DisplayName("3.13 Strategy chỉ nhận các suất đã qua bộ lọc")
        void strategyChiNhanSuatHopLe() {
            repositoryTraVe(List.of(suat("SC1", 1, "50000"),
                    taoSuat("SC2", TrangThaiSuatChieu.DA_HUY, goc.plusHours(2), "40000", true, TrangThaiPhongChieu.HOAT_DONG),
                    taoSuat("SC3", TrangThaiSuatChieu.SAP_CHIEU, goc.plusHours(3), "40000", false, TrangThaiPhongChieu.HOAT_DONG)));
            List<List<String>> nhanDuoc = new ArrayList<>();

            service.laySuatChieuCoTheDatVe(danhSach -> {
                nhanDuoc.add(maCuaCacSuat(danhSach));
                return new ArrayList<>(danhSach);
            });

            assertEquals(List.of(List.of("SC1")), nhanDuoc);
        }

        @Test
        @DisplayName("3.14 Strategy tự viết (lambda) được áp dụng đúng")
        void strategyTuViet_DuocApDung() {
            repositoryTraVe(List.of(suat("SC1", 1, "50000"), suat("SC2", 2, "60000"), suat("SC3", 3, "70000")));
            SapXepSuatChieuStrategy nguocLai = danhSach -> {
                List<SuatChieu> ketQua = new ArrayList<>(danhSach);
                Collections.reverse(ketQua);
                return ketQua;
            };

            assertEquals(List.of("SC3", "SC2", "SC1"), maCuaCacSuat(service.laySuatChieuCoTheDatVe(nguocLai)));
        }

        @Test
        @DisplayName("3.15 Strategy sắp xếp tại chỗ danh sách đầu vào bị chặn (danh sách truyền vào là chỉ đọc)")
        void strategySapXepTaiCho_BiChan() {
            repositoryTraVe(List.of(suat("SC1", 1, "50000"), suat("SC2", 2, "60000")));

            assertThrows(UnsupportedOperationException.class,
                    () -> service.laySuatChieuCoTheDatVe(danhSach -> {
                        danhSach.sort(null);
                        return danhSach;
                    }));
        }

        @Test
        @DisplayName("3.16 Strategy trả về null bị từ chối")
        void strategyTraVeNull_NemNullPointerException() {
            repositoryTraVe(List.of(suat("SC1", 1, "50000")));

            assertThrows(NullPointerException.class, () -> service.laySuatChieuCoTheDatVe(danhSach -> null));
        }

        @Test
        @DisplayName("3.17 Kết quả không phụ thuộc danh sách mà Strategy trả về (sao chép phòng thủ)")
        void ketQua_KhongBiAnhHuongBoiDanhSachCuaStrategy() {
            repositoryTraVe(List.of(suat("SC1", 1, "50000"), suat("SC2", 2, "60000")));
            List<SuatChieu> giuLai = new ArrayList<>();

            List<SuatChieu> ketQua = service.laySuatChieuCoTheDatVe(danhSach -> {
                giuLai.addAll(danhSach);
                return giuLai;
            });
            giuLai.clear();

            assertEquals(2, ketQua.size());
        }
    }
}
