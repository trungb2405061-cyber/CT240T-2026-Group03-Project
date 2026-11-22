package com.ctu.datvephim.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.ctu.datvephim.exception.DuplicateKeyException;
import com.ctu.datvephim.exception.EntityNotFoundException;
import com.ctu.datvephim.exception.ScheduleConflictException;
import com.ctu.datvephim.exception.ValidationException;
import com.ctu.datvephim.model.Phim;
import com.ctu.datvephim.model.PhongChieu;
import com.ctu.datvephim.model.SuatChieu;
import com.ctu.datvephim.model.TrangThaiPhongChieu;
import com.ctu.datvephim.model.TrangThaiSuatChieu;
import com.ctu.datvephim.model.VeXemPhim;
import com.ctu.datvephim.pattern.strategy.SapXepSuatChieuStrategy;
import com.ctu.datvephim.pattern.strategy.SapXepTheoGiaVe;
import com.ctu.datvephim.pattern.strategy.SapXepTheoThoiGian;
import com.ctu.datvephim.repository.IGenericRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("SuatChieuService Unit Test")
class SuatChieuServiceTest {

    @Mock
    private IGenericRepository<SuatChieu, String> suatChieuRepository;
    @Mock
    private IGenericRepository<VeXemPhim, String> veRepository;
    @Mock
    private IGenericRepository<PhongChieu, String> phongChieuRepository;
    @Mock
    private IGenericRepository<Phim, String> phimRepository;

    // Không dùng @InjectMocks: service có 2 Repository cùng kiểu IGenericRepository (khác tham số generic),
    // Mockito tiêm theo kiểu nên có thể tiêm nhầm. Vì vậy khởi tạo thủ công trong setUp().
    private SuatChieuService service;

    private LocalDateTime batDau;   // ngày mai
    private LocalDateTime ketThuc;  // batDau + 150 phút

    @BeforeEach
    void setUp() {
        service = new SuatChieuService(suatChieuRepository, veRepository, phongChieuRepository, phimRepository);
        batDau = LocalDateTime.now().plusDays(1);
        ketThuc = batDau.plusMinutes(150);
    }

    // ===================== HÀM HỖ TRỢ =====================

    private Phim taoPhim(String ma, int thoiLuong, boolean dangKinhDoanh) {
        Phim phim = mock(Phim.class);
        when(phim.getMaPhim()).thenReturn(ma);
        when(phim.getThoiLuong()).thenReturn(thoiLuong);
        when(phim.isDangKinhDoanh()).thenReturn(dangKinhDoanh);
        when(phimRepository.findById(ma)).thenReturn(Optional.of(phim));
        return phim;
    }

    private PhongChieu taoPhong(String ma, TrangThaiPhongChieu trangThai) {
        PhongChieu phong = mock(PhongChieu.class);
        when(phong.getMaPhongChieu()).thenReturn(ma);
        when(phong.getTrangThai()).thenReturn(trangThai);
        when(phongChieuRepository.findById(ma)).thenReturn(Optional.of(phong));
        return phong;
    }

    private SuatChieu taoSuat(String ma, TrangThaiSuatChieu tt, PhongChieu phong, Phim phim,
            LocalDateTime bd, LocalDateTime kt) {
        SuatChieu s = mock(SuatChieu.class);
        when(s.getMaSuatChieu()).thenReturn(ma);
        when(s.getTrangThai()).thenReturn(tt);
        when(s.getPhongChieu()).thenReturn(phong);
        when(s.getPhim()).thenReturn(phim);
        when(s.getThoiGianBatDau()).thenReturn(bd);
        when(s.getThoiGianKetThuc()).thenReturn(kt);
        return s;
    }

    /** Suất SAP_CHIEU, phòng P01 hoạt động, phim P001 120 phút, bắt đầu ngày mai, dài 150 phút. */
    private SuatChieu suatHopLe(String ma) {
        return taoSuat(ma, TrangThaiSuatChieu.SAP_CHIEU,
                taoPhong("P01", TrangThaiPhongChieu.HOAT_DONG), taoPhim("P001", 120, true), batDau, ketThuc);
    }

    private VeXemPhim taoVe(SuatChieu suat, boolean daDat) {
        VeXemPhim ve = mock(VeXemPhim.class);
        when(ve.getSuatChieu()).thenReturn(suat);
        when(ve.kiemTraVeDaDat()).thenReturn(daDat);
        return ve;
    }

    private void giaLapSuatTimThay(String ma, SuatChieu suat) {
        doReturn(Optional.of(suat)).when(suatChieuRepository).findById(ma);
    }

    private void giaLapSuatKhongTimThay(String ma) {
        doReturn(Optional.empty()).when(suatChieuRepository).findById(ma);
    }

    /** findAllBy của suất chiếu thực thi Predicate trên danh sách nguồn. */
    private void giaLapSuatFindAllBy(List<SuatChieu> nguon) {
        doAnswer(inv -> {
            Predicate<SuatChieu> p = inv.getArgument(0);
            return nguon.stream().filter(p).collect(Collectors.toList());
        }).when(suatChieuRepository).findAllBy(ArgumentMatchers.<Predicate<? super SuatChieu>>any());
    }

    /** findAllBy của vé thực thi Predicate trên danh sách nguồn. */
    private void giaLapVeFindAllBy(List<VeXemPhim> nguon) {
        doAnswer(inv -> {
            Predicate<VeXemPhim> p = inv.getArgument(0);
            return nguon.stream().filter(p).collect(Collectors.toList());
        }).when(veRepository).findAllBy(ArgumentMatchers.<Predicate<? super VeXemPhim>>any());
    }

    private void khongCoVe() {
        giaLapVeFindAllBy(new ArrayList<>());
    }

    private void khongCoSuatKhac() {
        giaLapSuatFindAllBy(new ArrayList<>());
    }

    // ===================== 0. CONSTRUCTOR =====================

    @Test
    @DisplayName("Khởi tạo với bốn Repository hợp lệ")
    void testConstructor_HopLe_KhoiTaoThanhCong() {
        assertNotNull(new SuatChieuService(suatChieuRepository, veRepository, phongChieuRepository, phimRepository));
    }

    @Test
    @DisplayName("Repository suất chiếu null")
    void testConstructor_SuatRepoNull_NemNullPointerException() {
        assertThrows(NullPointerException.class,
            () -> new SuatChieuService(null, veRepository, phongChieuRepository, phimRepository)
        );
    }

    @Test
    @DisplayName("Repository vé null")
    void testConstructor_VeRepoNull_NemNullPointerException() {
        assertThrows(NullPointerException.class,
            () -> new SuatChieuService(suatChieuRepository, null, phongChieuRepository, phimRepository)
        );
    }
    
    @Test
    @DisplayName("Constructor từ chối Repository phim hoặc phòng null")
    void testConstructor_RepositoryMoiNull() {

        assertThrows(NullPointerException.class,
            () -> new SuatChieuService(suatChieuRepository, veRepository, null, phimRepository)
        );

        assertThrows(NullPointerException.class,
            () -> new SuatChieuService(
                suatChieuRepository, veRepository, phongChieuRepository, null)
        );
    }

    // ===================== 1. themSuatChieu() =====================

    @Test
    @DisplayName("1.1 Thêm suất chiếu hợp lệ")
    void testThemSuatChieu_HopLe_GoiSaveMotLan() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        PhongChieu phong = suat.getPhongChieu();
        Phim phim = suat.getPhim();
        when(suatChieuRepository.existsById("SC01")).thenReturn(false);
        khongCoSuatKhac();

        // Act & Assert
        assertDoesNotThrow(() -> service.themSuatChieu(suat));

        verify(suat).capNhatPhongChieu(phong);
        verify(suat).capNhatPhim(phim);
        verify(suatChieuRepository, times(1)).save("SC01", suat);
    }

    @Test
    @DisplayName("1.2 Suất chiếu null")
    void testThemSuatChieu_Null_NemValidationException() throws Exception {
        // Arrange: không cần chuẩn bị thêm dữ liệu

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.themSuatChieu(null));

        verify(suatChieuRepository, never()).existsById(anyString());
        verify(suatChieuRepository, never()).save(any(), any());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = { "   " })
    @DisplayName("1.3 Mã suất chiếu null/rỗng/khoảng trắng")
    void testThemSuatChieu_MaKhongHopLe_NemValidationException(String ma) throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe(ma);

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.themSuatChieu(suat));

        verify(suatChieuRepository, never()).existsById(anyString());
        verify(suatChieuRepository, never()).save(any(), any());
    }

    @Test
    @DisplayName("1.4 Mã suất chiếu đã tồn tại")
    void testThemSuatChieu_MaDaTonTai_NemDuplicateKeyException() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        when(suatChieuRepository.existsById("SC01")).thenReturn(true);

        // Act & Assert
        assertThrows(DuplicateKeyException.class, () -> service.themSuatChieu(suat));

        verify(suatChieuRepository, never()).save(any(), any());
    }

    @Test
    @DisplayName("1.5 Chưa gán phòng chiếu")
    void testThemSuatChieu_PhongNull_NemValidationException() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        when(suat.getPhongChieu()).thenReturn(null);

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.themSuatChieu(suat));

        verify(suatChieuRepository, never()).save(any(), any());
    }

    @Test
    @DisplayName("1.6 Chưa có phim")
    void testThemSuatChieu_PhimNull_NemValidationException() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        when(suat.getPhim()).thenReturn(null);

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.themSuatChieu(suat));

        verify(suatChieuRepository, never()).save(any(), any());
    }

    @Test
    @DisplayName("1.7 Phòng chiếu không hoạt động")
    void testThemSuatChieu_PhongKhongHoatDong_NemValidationException() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        PhongChieu phongMoi = taoPhong("P01", TrangThaiPhongChieu.NGUNG_HOAT_DONG);
        when(suat.getPhongChieu()).thenReturn(phongMoi);

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.themSuatChieu(suat));

        verify(suatChieuRepository, never()).save(any(), any());
    }

    @Test
    @DisplayName("1.8 Phim đã ngừng kinh doanh")
    void testThemSuatChieu_PhimNgungKinhDoanh_NemValidationException() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        Phim phimMoi = taoPhim("P001", 120, false);
        when(suat.getPhim()).thenReturn(phimMoi);

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.themSuatChieu(suat));

        verify(suatChieuRepository, never()).save(any(), any());
    }

    @ParameterizedTest
    @EnumSource(value = TrangThaiSuatChieu.class, names = { "DANG_CHIEU", "DA_KET_THUC", "DA_HUY" })
    @DisplayName("1.9 Trạng thái mới không phải SAP_CHIEU")
    void testThemSuatChieu_TrangThaiKhongPhaiSapChieu_NemValidationException(TrangThaiSuatChieu tt) throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        when(suat.getTrangThai()).thenReturn(tt);

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.themSuatChieu(suat));

        verify(suatChieuRepository, never()).save(any(), any());
    }

    @Test
    @DisplayName("1.10 Thời gian bắt đầu null")
    void testThemSuatChieu_BatDauNull_NemValidationException() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        when(suat.getThoiGianBatDau()).thenReturn(null);

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.themSuatChieu(suat));

        verify(suatChieuRepository, never()).save(any(), any());
    }

    @Test
    @DisplayName("1.11 Thời gian bắt đầu không ở tương lai (biên)")
    void testThemSuatChieu_BatDauQuaKhu_NemValidationException() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        when(suat.getThoiGianBatDau()).thenReturn(LocalDateTime.now().minusSeconds(1));

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.themSuatChieu(suat));

        verify(suatChieuRepository, never()).save(any(), any());
    }

    @Test
    @DisplayName("1.12 Thời gian kết thúc null")
    void testThemSuatChieu_KetThucNull_NemValidationException() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        when(suat.getThoiGianKetThuc()).thenReturn(null);

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.themSuatChieu(suat));

        verify(suatChieuRepository, never()).save(any(), any());
    }

    @Test
    @DisplayName("1.13 Thời gian kết thúc không sau bắt đầu (biên: bằng và trước)")
    void testThemSuatChieu_KetThucKhongSauBatDau_NemValidationException() throws Exception {
        // Arrange
        SuatChieu bang = suatHopLe("SC01");
        when(bang.getThoiGianKetThuc()).thenReturn(batDau);
        SuatChieu truoc = suatHopLe("SC02");
        when(truoc.getThoiGianKetThuc()).thenReturn(batDau.minusMinutes(1));

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.themSuatChieu(bang));
        assertThrows(ValidationException.class, () -> service.themSuatChieu(truoc));

        verify(suatChieuRepository, never()).save(any(), any());
    }

    @Test
    @DisplayName("1.14 Thời lượng phim không hợp lệ")
    void testThemSuatChieu_ThoiLuongPhimKhongHopLe_NemValidationException() throws Exception {
        // Arrange
        SuatChieu khong = suatHopLe("SC01");
        Phim phimKhong = taoPhim("P001", 0, true);
        when(khong.getPhim()).thenReturn(phimKhong);
        SuatChieu am = suatHopLe("SC02");
        Phim phimAm = taoPhim("P001", -10, true);
        when(am.getPhim()).thenReturn(phimAm);

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.themSuatChieu(khong));
        assertThrows(ValidationException.class, () -> service.themSuatChieu(am));

        verify(suatChieuRepository, never()).save(any(), any());
    }

    @Test
    @DisplayName("1.15 Thời gian suất ngắn hơn thời lượng phim 1 phút (biên)")
    void testThemSuatChieu_NganHonThoiLuongPhim_NemValidationException() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        when(suat.getThoiGianKetThuc()).thenReturn(batDau.plusMinutes(119));

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.themSuatChieu(suat));

        verify(suatChieuRepository, never()).save(any(), any());
    }

    @Test
    @DisplayName("1.16 Thời gian suất đúng bằng thời lượng phim (biên)")
    void testThemSuatChieu_DungBangThoiLuongPhim_ThanhCong() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        when(suat.getThoiGianKetThuc()).thenReturn(batDau.plusMinutes(120));
        khongCoSuatKhac();

        // Act & Assert
        assertDoesNotThrow(() -> service.themSuatChieu(suat));

        verify(suatChieuRepository, times(1)).save("SC01", suat);
    }

    @Test
    @DisplayName("1.17 Phòng bị trùng lịch")
    void testThemSuatChieu_TrungLich_NemScheduleConflictException() throws Exception {
        // Arrange
        SuatChieu moi = suatHopLe("SC01");
        PhongChieu phong = moi.getPhongChieu();
        SuatChieu cu = taoSuat("SC02", TrangThaiSuatChieu.SAP_CHIEU, phong, taoPhim("P002", 90, true),
                batDau.plusMinutes(30), batDau.plusMinutes(200));
        giaLapSuatFindAllBy(List.of(cu));

        // Act & Assert
        assertThrows(ScheduleConflictException.class, () -> service.themSuatChieu(moi));

        verify(suatChieuRepository, never()).save(any(), any());
    }

    @Test
    @DisplayName("1.18 Suất khác sát giờ, không giao nhau (biên)")
    void testThemSuatChieu_SuatSatGio_KhongTrungLich() throws Exception {
        // Arrange
        SuatChieu moi = suatHopLe("SC01");
        PhongChieu phong = moi.getPhongChieu();
        SuatChieu cu = taoSuat("SC02", TrangThaiSuatChieu.SAP_CHIEU, phong, taoPhim("P002", 90, true),
                batDau.minusMinutes(120), batDau);
        giaLapSuatFindAllBy(List.of(cu));

        // Act & Assert
        assertDoesNotThrow(() -> service.themSuatChieu(moi));

        verify(suatChieuRepository, times(1)).save("SC01", moi);
    }

    @Test
    @DisplayName("1.19 Suất trùng giờ nhưng đã hủy")
    void testThemSuatChieu_SuatTrungDaHuy_BoQua() throws Exception {
        // Arrange
        SuatChieu moi = suatHopLe("SC01");
        PhongChieu phong = moi.getPhongChieu();
        SuatChieu cu = taoSuat("SC02", TrangThaiSuatChieu.DA_HUY, phong, taoPhim("P002", 90, true),
                batDau.plusMinutes(30), batDau.plusMinutes(200));
        giaLapSuatFindAllBy(List.of(cu));

        // Act & Assert
        assertDoesNotThrow(() -> service.themSuatChieu(moi));

        verify(suatChieuRepository, times(1)).save("SC01", moi);
    }

    @Test
    @DisplayName("1.20 Suất trùng giờ nhưng ở phòng khác")
    void testThemSuatChieu_TrungGioPhongKhac_KhongTrungLich() throws Exception {
        // Arrange
        SuatChieu moi = suatHopLe("SC01");
        PhongChieu phongKhac = taoPhong("P02", TrangThaiPhongChieu.HOAT_DONG);
        SuatChieu cu = taoSuat("SC02", TrangThaiSuatChieu.SAP_CHIEU, phongKhac, taoPhim("P002", 90, true),
                batDau.plusMinutes(30), batDau.plusMinutes(200));
        giaLapSuatFindAllBy(List.of(cu));

        // Act & Assert
        assertDoesNotThrow(() -> service.themSuatChieu(moi));

        verify(suatChieuRepository, times(1)).save("SC01", moi);
    }

    @Test
    @DisplayName("1.21 Phòng chiếu không tồn tại trong Repository")
    void testThemSuatChieu_PhongKhongTonTai() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        when(phongChieuRepository.findById("P01")).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.themSuatChieu(suat));

        verify(suatChieuRepository, never()).save(any(), any());
    }

    @Test
    @DisplayName("1.22 Phim không tồn tại trong Repository")
    void testThemSuatChieu_PhimKhongTonTai() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        when(phimRepository.findById("P001")).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.themSuatChieu(suat));

        verify(suatChieuRepository, never()).save(any(), any());
    }

    @Test
    @DisplayName("1.23 Dùng đúng đối tượng phòng chiếu lấy từ Repository thay vì đối tượng truyền vào")
    void testThemSuatChieu_DungPhongTuRepository() throws Exception {
        // Arrange
        PhongChieu phongTruyenVao = mock(PhongChieu.class);
        when(phongTruyenVao.getMaPhongChieu()).thenReturn("P01");
        when(phongTruyenVao.getTrangThai()).thenReturn(TrangThaiPhongChieu.HOAT_DONG);

        PhongChieu phongTrongRepo = taoPhong("P01", TrangThaiPhongChieu.HOAT_DONG);
        Phim phimTrongRepo = taoPhim("P001", 120, true);
        SuatChieu suat = taoSuat("SC01", TrangThaiSuatChieu.SAP_CHIEU, phongTruyenVao, phimTrongRepo, batDau, ketThuc);
        khongCoSuatKhac();

        // Act
        assertDoesNotThrow(() -> service.themSuatChieu(suat));

        // Assert: liên kết phải cập nhật bằng bản lưu trong Repository, không phải đối tượng ngoài
        verify(suat).capNhatPhongChieu(same(phongTrongRepo));
        verify(suat, never()).capNhatPhongChieu(same(phongTruyenVao));
        verify(suatChieuRepository, times(1)).save("SC01", suat);

        // Trường hợp đối tượng ngoài giả mạo HOAT_DONG nhưng bản trong Repository đang BAO_TRI -> phải từ chối
        PhongChieu phongBaoTriTrongRepo = taoPhong("P02", TrangThaiPhongChieu.BAO_TRI);
        PhongChieu phongGiaHoatDong = mock(PhongChieu.class);
        when(phongGiaHoatDong.getMaPhongChieu()).thenReturn("P02");
        when(phongGiaHoatDong.getTrangThai()).thenReturn(TrangThaiPhongChieu.HOAT_DONG);
        SuatChieu suatGia = taoSuat("SC02", TrangThaiSuatChieu.SAP_CHIEU, phongGiaHoatDong, phimTrongRepo, batDau, ketThuc);

        assertThrows(ValidationException.class, () -> service.themSuatChieu(suatGia));
        assertSame(phongBaoTriTrongRepo, phongChieuRepository.findById("P02").orElseThrow());
        verify(suatChieuRepository, never()).save(eq("SC02"), any());
    }

    @Test
    @DisplayName("1.24 Dùng đúng đối tượng phim lấy từ Repository thay vì đối tượng truyền vào")
    void testThemSuatChieu_DungPhimTuRepository() throws Exception {
        // Arrange
        Phim phimTruyenVao = mock(Phim.class);
        when(phimTruyenVao.getMaPhim()).thenReturn("P001");
        when(phimTruyenVao.getThoiLuong()).thenReturn(120);
        when(phimTruyenVao.isDangKinhDoanh()).thenReturn(true);

        PhongChieu phongTrongRepo = taoPhong("P01", TrangThaiPhongChieu.HOAT_DONG);
        Phim phimTrongRepo = taoPhim("P001", 120, true);
        SuatChieu suat = taoSuat("SC01", TrangThaiSuatChieu.SAP_CHIEU, phongTrongRepo, phimTruyenVao, batDau, ketThuc);
        khongCoSuatKhac();

        // Act
        assertDoesNotThrow(() -> service.themSuatChieu(suat));

        // Assert: liên kết phải cập nhật bằng bản lưu trong Repository, không phải đối tượng ngoài
        verify(suat).capNhatPhim(same(phimTrongRepo));
        verify(suat, never()).capNhatPhim(same(phimTruyenVao));
        verify(suatChieuRepository, times(1)).save("SC01", suat);

        // Trường hợp đối tượng ngoài giả mạo đang kinh doanh nhưng bản trong Repository đã ngừng -> phải từ chối
        Phim phimNgungTrongRepo = taoPhim("P003", 120, false);
        Phim phimGiaDangChieu = mock(Phim.class);
        when(phimGiaDangChieu.getMaPhim()).thenReturn("P003");
        when(phimGiaDangChieu.getThoiLuong()).thenReturn(120);
        when(phimGiaDangChieu.isDangKinhDoanh()).thenReturn(true);
        SuatChieu suatGia = taoSuat("SC02", TrangThaiSuatChieu.SAP_CHIEU, phongTrongRepo, phimGiaDangChieu, batDau, ketThuc);

        assertThrows(ValidationException.class, () -> service.themSuatChieu(suatGia));
        assertSame(phimNgungTrongRepo, phimRepository.findById("P003").orElseThrow());
        verify(suatChieuRepository, never()).save(eq("SC02"), any());
    }

    // ===================== 2. timSuatChieuTheoMa() =====================

    @Test
    @DisplayName("2.1 Tìm suất có mã tồn tại")
    void testTimSuatChieuTheoMa_TonTai_TraVeSuat() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        giaLapSuatTimThay("SC01", suat);

        // Act & Assert
        assertSame(suat, service.timSuatChieuTheoMa("SC01"));

        verify(suatChieuRepository, never()).save(any(), any());
        verify(suatChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("2.2 Tìm suất không tồn tại")
    void testTimSuatChieuTheoMa_KhongTonTai_NemEntityNotFoundException() {
        // Arrange
        giaLapSuatKhongTimThay("SC99");

        // Act & Assert
        EntityNotFoundException ex = assertThrows(EntityNotFoundException.class,
                () -> service.timSuatChieuTheoMa("SC99"));

        assertTrue(ex.getMessage().contains("SC99"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = { "   " })
    @DisplayName("2.3 Mã null/rỗng/khoảng trắng")
    void testTimSuatChieuTheoMa_MaKhongHopLe_NemValidationException(String ma) {
        // Arrange: không cần chuẩn bị thêm dữ liệu

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.timSuatChieuTheoMa(ma));

        verify(suatChieuRepository, never()).findById(any());
    }

    // ===================== 3. layTatCaSuatChieu() =====================

    @Test
    @DisplayName("3.1 Repository có nhiều suất")
    void testLayTatCaSuatChieu_CoNhieuSuat_TraDuSuat() {
        // Arrange
        SuatChieu s1 = suatHopLe("SC01");
        SuatChieu s2 = suatHopLe("SC02");
        doReturn(List.of(s1, s2)).when(suatChieuRepository).findAll();

        // Act
        List<SuatChieu> ketQua = service.layTatCaSuatChieu();

        // Assert
        assertEquals(2, ketQua.size());
        assertTrue(ketQua.contains(s1) && ketQua.contains(s2));
    }

    @Test
    @DisplayName("3.2 Repository không có suất")
    void testLayTatCaSuatChieu_KhongCoSuat_TraDanhSachRong() {
        // Arrange
        doReturn(new ArrayList<SuatChieu>()).when(suatChieuRepository).findAll();

        // Act & Assert
        assertTrue(service.layTatCaSuatChieu().isEmpty());
    }

    @Test
    @DisplayName("3.3 Danh sách kết quả không thể sửa")
    void testLayTatCaSuatChieu_ThayDoiKetQua_NemUnsupportedOperationException() {
        // Arrange
        doReturn(List.of(suatHopLe("SC01"))).when(suatChieuRepository).findAll();

        // Act
        List<SuatChieu> ketQua = service.layTatCaSuatChieu();

        // Assert
        assertThrows(UnsupportedOperationException.class, () -> ketQua.add(suatHopLe("SC02")));
        assertThrows(UnsupportedOperationException.class, ketQua::clear);
    }

    @Test
    @DisplayName("3.4 Kết quả là bản sao độc lập với danh sách nguồn")
    void testLayTatCaSuatChieu_NguonThayDoiSauKhiGoi_KetQuaKhongDoi() {
        // Arrange
        List<SuatChieu> nguon = new ArrayList<>(List.of(suatHopLe("SC01")));
        doReturn(nguon).when(suatChieuRepository).findAll();

        // Act
        List<SuatChieu> ketQua = service.layTatCaSuatChieu();
        nguon.add(suatHopLe("SC02"));

        // Assert
        assertEquals(1, ketQua.size());
    }

    // ===================== 4. laySuatChieuSapChieu() =====================

    @Test
    @DisplayName("4.1 Chỉ lấy suất SAP_CHIEU có bắt đầu ở tương lai")
    void testLaySuatChieuSapChieu_HonHop_ChiTraSuatSapChieu() {
        // Arrange
        PhongChieu phong = taoPhong("P01", TrangThaiPhongChieu.HOAT_DONG);
        Phim phim = taoPhim("P001", 120, true);
        SuatChieu sap = taoSuat("SC01", TrangThaiSuatChieu.SAP_CHIEU, phong, phim, batDau, ketThuc);
        SuatChieu dang = taoSuat("SC02", TrangThaiSuatChieu.DANG_CHIEU, phong, phim, batDau, ketThuc);
        SuatChieu xong = taoSuat("SC03", TrangThaiSuatChieu.DA_KET_THUC, phong, phim, batDau, ketThuc);
        SuatChieu huy = taoSuat("SC04", TrangThaiSuatChieu.DA_HUY, phong, phim, batDau, ketThuc);
        giaLapSuatFindAllBy(List.of(sap, dang, xong, huy));

        // Act
        List<SuatChieu> ketQua = service.laySuatChieuSapChieu();

        // Assert
        assertEquals(1, ketQua.size());
        assertSame(sap, ketQua.get(0));
    }

    @Test
    @DisplayName("4.2 Suất SAP_CHIEU đã qua giờ bắt đầu (biên)")
    void testLaySuatChieuSapChieu_DaQuaGio_BiLoai() {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        when(suat.getThoiGianBatDau()).thenReturn(LocalDateTime.now().minusMinutes(1));
        giaLapSuatFindAllBy(List.of(suat));

        // Act & Assert
        assertTrue(service.laySuatChieuSapChieu().isEmpty());
    }

    @Test
    @DisplayName("4.3 Suất có thời gian bắt đầu null")
    void testLaySuatChieuSapChieu_BatDauNull_KhongLoiVaBiLoai() {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        when(suat.getThoiGianBatDau()).thenReturn(null);
        giaLapSuatFindAllBy(List.of(suat));

        // Act
        List<SuatChieu> ketQua = assertDoesNotThrow(() -> service.laySuatChieuSapChieu());

        // Assert
        assertTrue(ketQua.isEmpty());
    }

    @Test
    @DisplayName("4.4 Repository không có suất")
    void testLaySuatChieuSapChieu_KhongCoSuat_TraDanhSachRong() {
        // Arrange
        khongCoSuatKhac();

        // Act & Assert
        assertTrue(service.laySuatChieuSapChieu().isEmpty());
    }

    @Test
    @DisplayName("4.5 Danh sách kết quả không thể sửa")
    void testLaySuatChieuSapChieu_ThayDoiKetQua_NemUnsupportedOperationException() {
        // Arrange
        giaLapSuatFindAllBy(List.of(suatHopLe("SC01")));

        // Act
        List<SuatChieu> ketQua = service.laySuatChieuSapChieu();

        // Assert
        assertThrows(UnsupportedOperationException.class, () -> ketQua.add(suatHopLe("SC02")));
    }

    // ===================== 5. laySuatChieuTheoPhim() =====================

    @Test
    @DisplayName("5.1 Nhiều suất của cùng một phim")
    void testLaySuatChieuTheoPhim_NhieuSuat_ChiTraSuatCuaPhim() throws Exception {
        // Arrange
        PhongChieu phong = taoPhong("P01", TrangThaiPhongChieu.HOAT_DONG);
        Phim p1 = taoPhim("P001", 120, true);
        Phim p2 = taoPhim("P002", 100, true);
        SuatChieu s1 = taoSuat("SC01", TrangThaiSuatChieu.SAP_CHIEU, phong, p1, batDau, ketThuc);
        SuatChieu s2 = taoSuat("SC02", TrangThaiSuatChieu.SAP_CHIEU, phong, p1, batDau, ketThuc);
        SuatChieu s3 = taoSuat("SC03", TrangThaiSuatChieu.SAP_CHIEU, phong, p2, batDau, ketThuc);
        giaLapSuatFindAllBy(List.of(s1, s2, s3));

        // Act
        List<SuatChieu> ketQua = service.laySuatChieuTheoPhim("P001");

        // Assert
        assertEquals(2, ketQua.size());
        assertTrue(ketQua.contains(s1) && ketQua.contains(s2));
    }

    @Test
    @DisplayName("5.2 Phim không có suất")
    void testLaySuatChieuTheoPhim_KhongCoSuat_TraDanhSachRong() throws Exception {
        // Arrange
        giaLapSuatFindAllBy(List.of(suatHopLe("SC01")));

        // Act & Assert
        assertTrue(service.laySuatChieuTheoPhim("P999").isEmpty());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = { "   " })
    @DisplayName("5.3 Mã phim null/rỗng/khoảng trắng")
    void testLaySuatChieuTheoPhim_MaKhongHopLe_NemValidationException(String ma) {
        // Arrange: không cần chuẩn bị thêm dữ liệu

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.laySuatChieuTheoPhim(ma));

        verify(suatChieuRepository, never()).findAllBy(ArgumentMatchers.<Predicate<? super SuatChieu>>any());
    }

    @Test
    @DisplayName("5.4 Suất có phim null trong dữ liệu")
    void testLaySuatChieuTheoPhim_PhimNull_KhongLoiVaBiLoai() throws Exception {
        // Arrange
        SuatChieu khongPhim = suatHopLe("SC01");
        when(khongPhim.getPhim()).thenReturn(null);
        SuatChieu coPhim = suatHopLe("SC02");
        giaLapSuatFindAllBy(List.of(khongPhim, coPhim));

        // Act
        List<SuatChieu> ketQua = service.laySuatChieuTheoPhim("P001");

        // Assert
        assertEquals(1, ketQua.size());
        assertSame(coPhim, ketQua.get(0));
    }

    @Test
    @DisplayName("5.5 Khác chữ hoa/thường (biên)")
    void testLaySuatChieuTheoPhim_KhacHoaThuong_TraRong() throws Exception {
        // Arrange
        giaLapSuatFindAllBy(List.of(suatHopLe("SC01")));

        // Act & Assert
        assertTrue(service.laySuatChieuTheoPhim("p001").isEmpty());
    }

    @Test
    @DisplayName("5.6 Mã có khoảng trắng hai đầu")
    void testLaySuatChieuTheoPhim_KhoangTrangHaiDau_TraSuatCuaPhim() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        giaLapSuatFindAllBy(List.of(suat));

        // Act
        List<SuatChieu> ketQua = service.laySuatChieuTheoPhim("  P001  ");

        // Assert
        assertEquals(1, ketQua.size());
    }

    @Test
    @DisplayName("5.7 Danh sách kết quả không thể sửa")
    void testLaySuatChieuTheoPhim_ThayDoiKetQua_NemUnsupportedOperationException() throws Exception {
        // Arrange
        giaLapSuatFindAllBy(List.of(suatHopLe("SC01")));

        // Act
        List<SuatChieu> ketQua = service.laySuatChieuTheoPhim("P001");

        // Assert
        assertThrows(UnsupportedOperationException.class, () -> ketQua.add(suatHopLe("SC02")));
    }

    // ===================== 6. laySuatChieuTheoPhong() =====================

    @Test
    @DisplayName("6.1 Nhiều suất của cùng một phòng")
    void testLaySuatChieuTheoPhong_NhieuSuat_ChiTraSuatCuaPhong() throws Exception {
        // Arrange
        PhongChieu p1 = taoPhong("P01", TrangThaiPhongChieu.HOAT_DONG);
        PhongChieu p2 = taoPhong("P02", TrangThaiPhongChieu.HOAT_DONG);
        Phim phim = taoPhim("P001", 120, true);
        SuatChieu s1 = taoSuat("SC01", TrangThaiSuatChieu.SAP_CHIEU, p1, phim, batDau, ketThuc);
        SuatChieu s2 = taoSuat("SC02", TrangThaiSuatChieu.SAP_CHIEU, p1, phim, batDau, ketThuc);
        SuatChieu s3 = taoSuat("SC03", TrangThaiSuatChieu.SAP_CHIEU, p2, phim, batDau, ketThuc);
        giaLapSuatFindAllBy(List.of(s1, s2, s3));

        // Act
        List<SuatChieu> ketQua = service.laySuatChieuTheoPhong("P01");

        // Assert
        assertEquals(2, ketQua.size());
        assertTrue(ketQua.contains(s1) && ketQua.contains(s2));
    }

    @Test
    @DisplayName("6.2 Phòng không có suất")
    void testLaySuatChieuTheoPhong_KhongCoSuat_TraDanhSachRong() throws Exception {
        // Arrange
        giaLapSuatFindAllBy(List.of(suatHopLe("SC01")));

        // Act & Assert
        assertTrue(service.laySuatChieuTheoPhong("P999").isEmpty());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = { "   " })
    @DisplayName("6.3 Mã phòng null/rỗng/khoảng trắng")
    void testLaySuatChieuTheoPhong_MaKhongHopLe_NemValidationException(String ma) {
        // Arrange: không cần chuẩn bị thêm dữ liệu

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.laySuatChieuTheoPhong(ma));

        verify(suatChieuRepository, never()).findAllBy(ArgumentMatchers.<Predicate<? super SuatChieu>>any());
    }

    @Test
    @DisplayName("6.4 Suất có phòng null trong dữ liệu")
    void testLaySuatChieuTheoPhong_PhongNull_KhongLoiVaBiLoai() throws Exception {
        // Arrange
        SuatChieu khongPhong = suatHopLe("SC01");
        when(khongPhong.getPhongChieu()).thenReturn(null);
        SuatChieu coPhong = suatHopLe("SC02");
        giaLapSuatFindAllBy(List.of(khongPhong, coPhong));

        // Act
        List<SuatChieu> ketQua = service.laySuatChieuTheoPhong("P01");

        // Assert
        assertEquals(1, ketQua.size());
        assertSame(coPhong, ketQua.get(0));
    }

    @Test
    @DisplayName("6.5 Khác chữ hoa/thường (biên)")
    void testLaySuatChieuTheoPhong_KhacHoaThuong_TraRong() throws Exception {
        // Arrange
        giaLapSuatFindAllBy(List.of(suatHopLe("SC01")));

        // Act & Assert
        assertTrue(service.laySuatChieuTheoPhong("p01").isEmpty());
    }

    @Test
    @DisplayName("6.6 Mã có khoảng trắng hai đầu")
    void testLaySuatChieuTheoPhong_KhoangTrangHaiDau_TraSuatCuaPhong() throws Exception {
        // Arrange
        giaLapSuatFindAllBy(List.of(suatHopLe("SC01")));

        // Act & Assert
        assertEquals(1, service.laySuatChieuTheoPhong("  P01  ").size());
    }

    @Test
    @DisplayName("6.7 Danh sách kết quả không thể sửa")
    void testLaySuatChieuTheoPhong_ThayDoiKetQua_NemUnsupportedOperationException() throws Exception {
        // Arrange
        giaLapSuatFindAllBy(List.of(suatHopLe("SC01")));

        // Act
        List<SuatChieu> ketQua = service.laySuatChieuTheoPhong("P01");

        // Assert
        assertThrows(UnsupportedOperationException.class, () -> ketQua.add(suatHopLe("SC02")));
    }

    // ===================== 7. capNhatThoiGian() =====================

    @Test
    @DisplayName("7.1 Cập nhật thời gian hợp lệ")
    void testCapNhatThoiGian_HopLe_CapNhatVaUpdate() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        giaLapSuatTimThay("SC01", suat);
        khongCoVe();
        khongCoSuatKhac();
        LocalDateTime bd = batDau.plusDays(1);
        LocalDateTime kt = bd.plusMinutes(150);

        // Act & Assert
        assertDoesNotThrow(() -> service.capNhatThoiGian("SC01", bd, kt));

        verify(suat).capNhatThoiGian(bd, kt);
        verify(suatChieuRepository, times(1)).update("SC01", suat);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = { "   " })
    @DisplayName("7.2 Mã suất null/rỗng/khoảng trắng")
    void testCapNhatThoiGian_MaKhongHopLe_NemValidationException(String ma) throws Exception {
        // Arrange: không cần chuẩn bị thêm dữ liệu

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.capNhatThoiGian(ma, batDau, ketThuc));

        verify(suatChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("7.3 Suất không tồn tại")
    void testCapNhatThoiGian_KhongTonTai_NemEntityNotFoundException() throws Exception {
        // Arrange
        giaLapSuatKhongTimThay("SC99");

        // Act & Assert
        assertThrows(EntityNotFoundException.class, () -> service.capNhatThoiGian("SC99", batDau, ketThuc));

        verify(suatChieuRepository, never()).update(any(), any());
    }

    @ParameterizedTest
    @EnumSource(value = TrangThaiSuatChieu.class, names = { "DANG_CHIEU", "DA_KET_THUC", "DA_HUY" })
    @DisplayName("7.4 Suất không còn SAP_CHIEU")
    void testCapNhatThoiGian_KhongSapChieu_NemValidationException(TrangThaiSuatChieu tt) throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        when(suat.getTrangThai()).thenReturn(tt);
        giaLapSuatTimThay("SC01", suat);

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.capNhatThoiGian("SC01", batDau, ketThuc));

        verify(veRepository, never()).findAllBy(ArgumentMatchers.<Predicate<? super VeXemPhim>>any());
        verify(suatChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("7.5 Suất đã có vé được đặt")
    void testCapNhatThoiGian_DaCoVe_NemValidationException() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        giaLapSuatTimThay("SC01", suat);
        giaLapVeFindAllBy(List.of(taoVe(suat, true)));

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.capNhatThoiGian("SC01", batDau, ketThuc));

        verify(suatChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("7.6 Chỉ có vé đã hủy hoặc vé của suất khác")
    void testCapNhatThoiGian_VeDaHuyHoacSuatKhac_KhongBiChan() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        SuatChieu suatKhac = suatHopLe("SC02");
        giaLapSuatTimThay("SC01", suat);
        giaLapVeFindAllBy(List.of(taoVe(suat, false), taoVe(suatKhac, true)));
        khongCoSuatKhac();

        // Act & Assert
        assertDoesNotThrow(() -> service.capNhatThoiGian("SC01", batDau, ketThuc));

        verify(suatChieuRepository, times(1)).update("SC01", suat);
    }

    @Test
    @DisplayName("7.7 Thời gian bắt đầu null")
    void testCapNhatThoiGian_BatDauNull_NemValidationException() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        giaLapSuatTimThay("SC01", suat);
        khongCoVe();

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.capNhatThoiGian("SC01", null, ketThuc));

        verify(suatChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("7.8 Thời gian bắt đầu không ở tương lai")
    void testCapNhatThoiGian_BatDauQuaKhu_NemValidationException() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        giaLapSuatTimThay("SC01", suat);
        khongCoVe();
        LocalDateTime quaKhu = LocalDateTime.now().minusSeconds(1);

        // Act & Assert
        assertThrows(ValidationException.class,
                () -> service.capNhatThoiGian("SC01", quaKhu, quaKhu.plusMinutes(150)));

        verify(suatChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("7.9 Suất chưa có phim")
    void testCapNhatThoiGian_PhimNull_NemValidationException() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        when(suat.getPhim()).thenReturn(null);
        giaLapSuatTimThay("SC01", suat);
        khongCoVe();

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.capNhatThoiGian("SC01", batDau, ketThuc));

        verify(suatChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("7.10 Thời gian kết thúc null")
    void testCapNhatThoiGian_KetThucNull_NemValidationException() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        giaLapSuatTimThay("SC01", suat);
        khongCoVe();

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.capNhatThoiGian("SC01", batDau, null));

        verify(suatChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("7.11 Kết thúc không sau bắt đầu (biên: bằng và trước)")
    void testCapNhatThoiGian_KetThucKhongSauBatDau_NemValidationException() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        giaLapSuatTimThay("SC01", suat);
        khongCoVe();

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.capNhatThoiGian("SC01", batDau, batDau));
        assertThrows(ValidationException.class,
                () -> service.capNhatThoiGian("SC01", batDau, batDau.minusMinutes(1)));

        verify(suatChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("7.12 Ngắn hơn thời lượng phim 1 phút (biên)")
    void testCapNhatThoiGian_NganHonThoiLuongPhim_NemValidationException() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        giaLapSuatTimThay("SC01", suat);
        khongCoVe();

        // Act & Assert
        assertThrows(ValidationException.class,
                () -> service.capNhatThoiGian("SC01", batDau, batDau.plusMinutes(119)));

        verify(suatChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("7.13 Đúng bằng thời lượng phim (biên)")
    void testCapNhatThoiGian_DungBangThoiLuongPhim_ThanhCong() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        giaLapSuatTimThay("SC01", suat);
        khongCoVe();
        khongCoSuatKhac();
        LocalDateTime kt = batDau.plusMinutes(120);

        // Act & Assert
        assertDoesNotThrow(() -> service.capNhatThoiGian("SC01", batDau, kt));

        verify(suatChieuRepository, times(1)).update("SC01", suat);
    }

    @Test
    @DisplayName("7.14 Khoảng thời gian mới trùng lịch")
    void testCapNhatThoiGian_TrungLich_NemScheduleConflictException() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        giaLapSuatTimThay("SC01", suat);
        khongCoVe();
        SuatChieu khac = taoSuat("SC02", TrangThaiSuatChieu.SAP_CHIEU, suat.getPhongChieu(),
                taoPhim("P002", 90, true), batDau.plusMinutes(30), batDau.plusMinutes(200));
        giaLapSuatFindAllBy(List.of(khac));

        // Act & Assert
        assertThrows(ScheduleConflictException.class, () -> service.capNhatThoiGian("SC01", batDau, ketThuc));

        verify(suatChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("7.15 Bỏ qua chính suất đang chỉnh sửa khi kiểm tra trùng lịch")
    void testCapNhatThoiGian_ChinhSuatDangSua_KhongTinhLaTrung() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        giaLapSuatTimThay("SC01", suat);
        khongCoVe();
        giaLapSuatFindAllBy(List.of(suat));

        // Act & Assert
        assertDoesNotThrow(() -> service.capNhatThoiGian("SC01", batDau, ketThuc));

        verify(suatChieuRepository, times(1)).update("SC01", suat);
    }

    @Test
    @DisplayName("7.16 Suất vẫn SAP_CHIEU nhưng đã qua giờ bắt đầu -> không cho sửa thời gian")
    void testCapNhatThoiGian_SuatDaQuaGioBatDau() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        when(suat.getThoiGianBatDau()).thenReturn(LocalDateTime.now().minusMinutes(5));
        giaLapSuatTimThay("SC01", suat);

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.capNhatThoiGian("SC01", batDau, ketThuc));

        verify(veRepository, never()).findAllBy(ArgumentMatchers.<Predicate<? super VeXemPhim>>any());
        verify(suatChieuRepository, never()).update(any(), any());
    }

    // ===================== 8. capNhatGiaVeCoBan() =====================

	@Test
	@DisplayName("8.1 Cập nhật giá hợp lệ")
	void testCapNhatGiaVeCoBan_HopLe_CapNhatVaUpdate()
	        throws Exception {
	
	    // Arrange
	    SuatChieu suat = suatHopLe("SC01");
	
	    giaLapSuatTimThay("SC01", suat);
	
	    // Suất chưa có vé đang đặt.
	    khongCoVe();
	
	    BigDecimal gia = new BigDecimal("100000");
	
	    // Act
	    assertDoesNotThrow(
	        () -> service.capNhatGiaVeCoBan("SC01", gia)
	    );
	
	    // Assert
	    verify(suat).capNhatGiaVeCoBan(gia);
	
	    verify(suatChieuRepository, times(1))
	        .update("SC01", suat);
	
	    // Service phải kiểm tra vé trước khi cho đổi giá.
	    verify(veRepository, times(1))
	        .findAllBy(
	            ArgumentMatchers.<Predicate<? super VeXemPhim>>any()
	        );
	}


    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = { "   " })
    @DisplayName("8.2 Mã suất null/rỗng/khoảng trắng")
    void testCapNhatGiaVeCoBan_MaKhongHopLe_NemValidationException(String ma) throws Exception {
        // Arrange: không cần chuẩn bị thêm dữ liệu

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.capNhatGiaVeCoBan(ma, BigDecimal.TEN));

        verify(suatChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("8.3 Suất không tồn tại")
    void testCapNhatGiaVeCoBan_KhongTonTai_NemEntityNotFoundException() throws Exception {
        // Arrange
        giaLapSuatKhongTimThay("SC99");

        // Act & Assert
        assertThrows(EntityNotFoundException.class, () -> service.capNhatGiaVeCoBan("SC99", BigDecimal.TEN));

        verify(suatChieuRepository, never()).update(any(), any());
    }

    @ParameterizedTest
    @EnumSource(value = TrangThaiSuatChieu.class, names = { "DANG_CHIEU", "DA_KET_THUC", "DA_HUY" })
    @DisplayName("8.4 Suất không còn SAP_CHIEU")
    void testCapNhatGiaVeCoBan_KhongSapChieu_NemValidationException(TrangThaiSuatChieu tt) throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        when(suat.getTrangThai()).thenReturn(tt);
        giaLapSuatTimThay("SC01", suat);

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.capNhatGiaVeCoBan("SC01", BigDecimal.TEN));

        verify(suatChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("8.5 Giá mới null (NPE từ model → ValidationException)")
    void testCapNhatGiaVeCoBan_GiaNull_NemValidationException() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        giaLapSuatTimThay("SC01", suat);
        khongCoVe();
        doThrow(new NullPointerException("Giá null")).when(suat).capNhatGiaVeCoBan(null);

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.capNhatGiaVeCoBan("SC01", null));

        verify(suatChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("8.6 Giá mới bằng 0 (biên)")
    void testCapNhatGiaVeCoBan_GiaBangKhong_NemValidationException() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        giaLapSuatTimThay("SC01", suat);
        khongCoVe();
        doThrow(new IllegalArgumentException("Giá phải > 0")).when(suat).capNhatGiaVeCoBan(BigDecimal.ZERO);

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.capNhatGiaVeCoBan("SC01", BigDecimal.ZERO));

        verify(suatChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("8.7 Giá mới là số âm")
    void testCapNhatGiaVeCoBan_GiaAm_NemValidationException() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        giaLapSuatTimThay("SC01", suat);
        khongCoVe();
        BigDecimal am = new BigDecimal("-1");
        doThrow(new IllegalArgumentException("Giá phải > 0")).when(suat).capNhatGiaVeCoBan(am);

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.capNhatGiaVeCoBan("SC01", am));

        verify(suatChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("8.8 Giá dương nhỏ nhất 0.01 (biên)")
    void testCapNhatGiaVeCoBan_GiaNhoNhatHopLe_ThanhCong() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        giaLapSuatTimThay("SC01", suat);
        khongCoVe();
        BigDecimal gia = new BigDecimal("0.01");

        // Act & Assert
        assertDoesNotThrow(() -> service.capNhatGiaVeCoBan("SC01", gia));

        verify(suatChieuRepository, times(1)).update("SC01", suat);
    }

    @Test
    @DisplayName("8.9 Suất vẫn SAP_CHIEU nhưng đã qua giờ bắt đầu -> không cho đổi giá")
    void testCapNhatGiaVeCoBan_SuatDaQuaGioBatDau() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        when(suat.getThoiGianBatDau()).thenReturn(LocalDateTime.now().minusMinutes(5));
        giaLapSuatTimThay("SC01", suat);

        // Act & Assert
        assertThrows(ValidationException.class,
                () -> service.capNhatGiaVeCoBan("SC01", new BigDecimal("95000")));

        verify(suat, never()).capNhatGiaVeCoBan(any());
        verify(suatChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("8.10 Suất đã có vé đang đặt -> từ chối thay đổi giá")
    void testCapNhatGiaVeCoBan_DaCoVeDangDat() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        giaLapSuatTimThay("SC01", suat);
        giaLapVeFindAllBy(List.of(taoVe(suat, true)));

        // Act & Assert
        assertThrows(ValidationException.class,
                () -> service.capNhatGiaVeCoBan("SC01", new BigDecimal("95000")));

        verify(suat, never()).capNhatGiaVeCoBan(any());
        verify(suatChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("8.11 Chỉ có vé đã hủy -> được phép thay đổi giá")
    void testCapNhatGiaVeCoBan_ChiCoVeDaHuy() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        giaLapSuatTimThay("SC01", suat);
        giaLapVeFindAllBy(List.of(taoVe(suat, false)));
        BigDecimal giaMoi = new BigDecimal("95000");

        // Act & Assert
        assertDoesNotThrow(() -> service.capNhatGiaVeCoBan("SC01", giaMoi));

        verify(suat).capNhatGiaVeCoBan(giaMoi);
        verify(suatChieuRepository, times(1)).update("SC01", suat);
    }

    @Test
    @DisplayName("8.12 Vé đang đặt thuộc suất chiếu khác -> không cản trở thay đổi giá")
    void testCapNhatGiaVeCoBan_VeThuocSuatKhac() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        SuatChieu suatKhac = suatHopLe("SC02");
        giaLapSuatTimThay("SC01", suat);
        giaLapVeFindAllBy(List.of(taoVe(suatKhac, true)));
        BigDecimal giaMoi = new BigDecimal("95000");

        // Act & Assert
        assertDoesNotThrow(() -> service.capNhatGiaVeCoBan("SC01", giaMoi));

        verify(suat).capNhatGiaVeCoBan(giaMoi);
        verify(suatChieuRepository, times(1)).update("SC01", suat);
    }

    // ===================== 9. doiPhongChieu() =====================

    @Test
    @DisplayName("9.1 Đổi sang phòng hợp lệ")
    void testDoiPhongChieu_HopLe_DoiVaUpdate() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        giaLapSuatTimThay("SC01", suat);
        khongCoVe();
        khongCoSuatKhac();
        PhongChieu phongMoi = taoPhong("P02", TrangThaiPhongChieu.HOAT_DONG);

        // Act & Assert
        assertDoesNotThrow(() -> service.doiPhongChieu("SC01", phongMoi));

        verify(suat).capNhatPhongChieu(phongMoi);
        verify(suatChieuRepository, times(1)).update("SC01", suat);
    }

    @Test
    @DisplayName("9.2 Phòng mới null")
    void testDoiPhongChieu_PhongNull_NemValidationException() throws Exception {
        // Arrange: không cần chuẩn bị thêm dữ liệu

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.doiPhongChieu("SC01", null));

        verify(suatChieuRepository, never()).findById(any());
        verify(suatChieuRepository, never()).update(any(), any());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = { "   " })
    @DisplayName("9.3 Mã suất null/rỗng/khoảng trắng")
    void testDoiPhongChieu_MaKhongHopLe_NemValidationException(String ma) throws Exception {
        // Arrange
        PhongChieu phongMoi = taoPhong("P02", TrangThaiPhongChieu.HOAT_DONG);

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.doiPhongChieu(ma, phongMoi));

        verify(suatChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("9.4 Suất không tồn tại")
    void testDoiPhongChieu_KhongTonTai_NemEntityNotFoundException() throws Exception {
        // Arrange
        giaLapSuatKhongTimThay("SC99");
        PhongChieu phongMoi = taoPhong("P02", TrangThaiPhongChieu.HOAT_DONG);

        // Act & Assert
        assertThrows(EntityNotFoundException.class, () -> service.doiPhongChieu("SC99", phongMoi));

        verify(suatChieuRepository, never()).update(any(), any());
    }

    @ParameterizedTest
    @EnumSource(value = TrangThaiSuatChieu.class, names = { "DANG_CHIEU", "DA_KET_THUC", "DA_HUY" })
    @DisplayName("9.5 Suất không còn SAP_CHIEU")
    void testDoiPhongChieu_KhongSapChieu_NemValidationException(TrangThaiSuatChieu tt) throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        when(suat.getTrangThai()).thenReturn(tt);
        giaLapSuatTimThay("SC01", suat);
        PhongChieu phongMoi = taoPhong("P02", TrangThaiPhongChieu.HOAT_DONG);

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.doiPhongChieu("SC01", phongMoi));

        verify(suatChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("9.6 Suất đã có vé được đặt")
    void testDoiPhongChieu_DaCoVe_NemValidationException() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        giaLapSuatTimThay("SC01", suat);
        giaLapVeFindAllBy(List.of(taoVe(suat, true)));
        PhongChieu phongMoi = taoPhong("P02", TrangThaiPhongChieu.HOAT_DONG);

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.doiPhongChieu("SC01", phongMoi));

        verify(suatChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("9.7 Phòng mới không hoạt động")
    void testDoiPhongChieu_PhongMoiKhongHoatDong_NemValidationException() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        giaLapSuatTimThay("SC01", suat);
        khongCoVe();
        PhongChieu phongMoi = taoPhong("P02", TrangThaiPhongChieu.NGUNG_HOAT_DONG);

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.doiPhongChieu("SC01", phongMoi));

        verify(suatChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("9.8 Phòng mới bị trùng lịch")
    void testDoiPhongChieu_PhongMoiTrungLich_NemScheduleConflictException() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        giaLapSuatTimThay("SC01", suat);
        khongCoVe();
        PhongChieu phongMoi = taoPhong("P02", TrangThaiPhongChieu.HOAT_DONG);
        SuatChieu khac = taoSuat("SC02", TrangThaiSuatChieu.SAP_CHIEU, phongMoi, taoPhim("P002", 90, true),
                batDau.plusMinutes(30), batDau.plusMinutes(200));
        giaLapSuatFindAllBy(List.of(khac));

        // Act & Assert
        assertThrows(ScheduleConflictException.class, () -> service.doiPhongChieu("SC01", phongMoi));

        verify(suatChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("9.9 Phòng mới có suất sát giờ, không giao nhau (biên)")
    void testDoiPhongChieu_SuatSatGio_DoiThanhCong() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        giaLapSuatTimThay("SC01", suat);
        khongCoVe();
        PhongChieu phongMoi = taoPhong("P02", TrangThaiPhongChieu.HOAT_DONG);
        SuatChieu khac = taoSuat("SC02", TrangThaiSuatChieu.SAP_CHIEU, phongMoi, taoPhim("P002", 90, true),
                batDau.minusMinutes(120), batDau);
        giaLapSuatFindAllBy(List.of(khac));

        // Act & Assert
        assertDoesNotThrow(() -> service.doiPhongChieu("SC01", phongMoi));

        verify(suatChieuRepository, times(1)).update("SC01", suat);
    }

    @Test
    @DisplayName("9.10 Phòng mới có suất trùng giờ nhưng đã hủy")
    void testDoiPhongChieu_SuatTrungDaHuy_BoQua() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        giaLapSuatTimThay("SC01", suat);
        khongCoVe();
        PhongChieu phongMoi = taoPhong("P02", TrangThaiPhongChieu.HOAT_DONG);
        SuatChieu khac = taoSuat("SC02", TrangThaiSuatChieu.DA_HUY, phongMoi, taoPhim("P002", 90, true),
                batDau.plusMinutes(30), batDau.plusMinutes(200));
        giaLapSuatFindAllBy(List.of(khac));

        // Act & Assert
        assertDoesNotThrow(() -> service.doiPhongChieu("SC01", phongMoi));

        verify(suatChieuRepository, times(1)).update("SC01", suat);
    }

    @Test
    @DisplayName("9.11 Suất vẫn SAP_CHIEU nhưng đã qua giờ bắt đầu -> không cho đổi phòng")
    void testDoiPhongChieu_SuatDaQuaGioBatDau() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        when(suat.getThoiGianBatDau()).thenReturn(LocalDateTime.now().minusMinutes(5));
        giaLapSuatTimThay("SC01", suat);
        PhongChieu phongMoi = taoPhong("P02", TrangThaiPhongChieu.HOAT_DONG);

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.doiPhongChieu("SC01", phongMoi));

        verify(suat, never()).capNhatPhongChieu(any());
        verify(suatChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("9.12 Phòng mới không tồn tại trong Repository")
    void testDoiPhongChieu_PhongMoiKhongTonTai() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        giaLapSuatTimThay("SC01", suat);
        khongCoVe();
        PhongChieu phongKhongTonTai = mock(PhongChieu.class);
        when(phongKhongTonTai.getMaPhongChieu()).thenReturn("P99");
        when(phongKhongTonTai.getTrangThai()).thenReturn(TrangThaiPhongChieu.HOAT_DONG);
        when(phongChieuRepository.findById("P99")).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.doiPhongChieu("SC01", phongKhongTonTai));

        verify(suat, never()).capNhatPhongChieu(any());
        verify(suatChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("9.13 Suất chiếu liên kết với đúng đối tượng phòng lấy từ Repository")
    void testDoiPhongChieu_DungDoiTuongPhongTuRepository() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        giaLapSuatTimThay("SC01", suat);
        khongCoVe();
        khongCoSuatKhac();

        PhongChieu phongTruyenVao = mock(PhongChieu.class);
        when(phongTruyenVao.getMaPhongChieu()).thenReturn("P02");
        when(phongTruyenVao.getTrangThai()).thenReturn(TrangThaiPhongChieu.HOAT_DONG);

        PhongChieu phongTrongRepo = taoPhong("P02", TrangThaiPhongChieu.HOAT_DONG);

        // Act
        assertDoesNotThrow(() -> service.doiPhongChieu("SC01", phongTruyenVao));

        // Assert
        verify(suat).capNhatPhongChieu(same(phongTrongRepo));
        verify(suat, never()).capNhatPhongChieu(same(phongTruyenVao));
        verify(suatChieuRepository, times(1)).update("SC01", suat);
    }

    @Test
    @DisplayName("9.14 Không tin trạng thái của đối tượng phòng truyền vào nếu khác bản trong Repository")
    void testDoiPhongChieu_PhongTruyenVaoKhongPhaiDoiTuongRepository() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        giaLapSuatTimThay("SC01", suat);
        khongCoVe();

        PhongChieu phongTruyenVaoGiaHoatDong = mock(PhongChieu.class);
        when(phongTruyenVaoGiaHoatDong.getMaPhongChieu()).thenReturn("P02");
        when(phongTruyenVaoGiaHoatDong.getTrangThai()).thenReturn(TrangThaiPhongChieu.HOAT_DONG);

        // Bản thực trong Repository đang bảo trì
        taoPhong("P02", TrangThaiPhongChieu.BAO_TRI);

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.doiPhongChieu("SC01", phongTruyenVaoGiaHoatDong));

        verify(suat, never()).capNhatPhongChieu(any());
        verify(suatChieuRepository, never()).update(any(), any());
    }

    // ===================== 10. huySuatChieu() =====================

    @Test
    @DisplayName("10.1 Hủy suất hợp lệ")
    void testHuySuatChieu_HopLe_DoiTrangThaiVaKhongXoa() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        giaLapSuatTimThay("SC01", suat);
        khongCoVe();

        // Act & Assert
        assertDoesNotThrow(() -> service.huySuatChieu("SC01"));

        verify(suat).capNhatTrangThai(TrangThaiSuatChieu.DA_HUY);
        verify(suatChieuRepository, times(1)).update("SC01", suat);
        verify(suatChieuRepository, never()).deleteById(any());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = { "   " })
    @DisplayName("10.2 Mã suất null/rỗng/khoảng trắng")
    void testHuySuatChieu_MaKhongHopLe_NemValidationException(String ma) throws Exception {
        // Arrange: không cần chuẩn bị thêm dữ liệu

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.huySuatChieu(ma));

        verify(suatChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("10.3 Suất không tồn tại")
    void testHuySuatChieu_KhongTonTai_NemEntityNotFoundException() throws Exception {
        // Arrange
        giaLapSuatKhongTimThay("SC99");

        // Act & Assert
        assertThrows(EntityNotFoundException.class, () -> service.huySuatChieu("SC99"));

        verify(suatChieuRepository, never()).update(any(), any());
    }

    @ParameterizedTest
    @EnumSource(value = TrangThaiSuatChieu.class, names = { "DANG_CHIEU", "DA_KET_THUC", "DA_HUY" })
    @DisplayName("10.4 Suất không còn SAP_CHIEU")
    void testHuySuatChieu_KhongSapChieu_NemValidationException(TrangThaiSuatChieu tt) throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        when(suat.getTrangThai()).thenReturn(tt);
        giaLapSuatTimThay("SC01", suat);

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.huySuatChieu("SC01"));

        verify(suatChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("10.5 Suất đã có vé được đặt")
    void testHuySuatChieu_DaCoVe_NemValidationException() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        giaLapSuatTimThay("SC01", suat);
        giaLapVeFindAllBy(List.of(taoVe(suat, true)));

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.huySuatChieu("SC01"));

        verify(suatChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("10.6 Chỉ có vé đã hủy hoặc vé của suất khác")
    void testHuySuatChieu_VeDaHuyHoacSuatKhac_HuyThanhCong() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        SuatChieu suatKhac = suatHopLe("SC02");
        giaLapSuatTimThay("SC01", suat);
        giaLapVeFindAllBy(List.of(taoVe(suat, false), taoVe(suatKhac, true)));

        // Act & Assert
        assertDoesNotThrow(() -> service.huySuatChieu("SC01"));

        verify(suatChieuRepository, times(1)).update("SC01", suat);
    }

    @Test
    @DisplayName("10.7 Suất vẫn SAP_CHIEU nhưng đã qua giờ bắt đầu -> không cho hủy")
    void testHuySuatChieu_SuatDaQuaGioBatDau() throws Exception {
        // Arrange
        SuatChieu suat = suatHopLe("SC01");
        when(suat.getThoiGianBatDau()).thenReturn(LocalDateTime.now().minusMinutes(5));
        giaLapSuatTimThay("SC01", suat);

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.huySuatChieu("SC01"));

        verify(suat, never()).capNhatTrangThai(any());
        verify(suatChieuRepository, never()).update(any(), any());
    }

    // ===================== 11. capNhatTrangThai() =====================

    private SuatChieu suatCoTrangThai(TrangThaiSuatChieu tt) {
        SuatChieu suat = suatHopLe("SC01");
        when(suat.getTrangThai()).thenReturn(tt);
        giaLapSuatTimThay("SC01", suat);
        return suat;
    }

	@Test
	@DisplayName("11.1 SAP_CHIEU sang DANG_CHIEU khi đã đến giờ")
	void testCapNhatTrangThai_SapChieuSangDangChieu_ThanhCong()
	        throws Exception {
	
	    // Arrange
	    SuatChieu suat = suatCoTrangThai(
	        TrangThaiSuatChieu.SAP_CHIEU
	    );
	
	    // Suất chiếu đã bắt đầu cách đây một phút.
	    when(suat.getThoiGianBatDau())
	        .thenReturn(LocalDateTime.now().minusMinutes(1));
	
	    // Act
	    assertDoesNotThrow(
	        () -> service.capNhatTrangThai(
	            "SC01", TrangThaiSuatChieu.DANG_CHIEU
	        )
	    );
	
	    // Assert
	    verify(suat)
	        .capNhatTrangThai(
	            TrangThaiSuatChieu.DANG_CHIEU
	        );
	
	    verify(suatChieuRepository, times(1))
	        .update("SC01", suat);
	}

	@Test
	@DisplayName("11.2 DANG_CHIEU sang DA_KET_THUC khi hết giờ")
	void testCapNhatTrangThai_DangChieuSangDaKetThuc_ThanhCong()
	        throws Exception {
	
	    // Arrange
	    SuatChieu suat = suatCoTrangThai(
	        TrangThaiSuatChieu.DANG_CHIEU
	    );
	
	    // Suất chiếu đã kết thúc một phút trước.
	    when(suat.getThoiGianKetThuc())
	        .thenReturn(LocalDateTime.now().minusMinutes(1));
	
	    // Act
	    assertDoesNotThrow(
	        () -> service.capNhatTrangThai(
	            "SC01", TrangThaiSuatChieu.DA_KET_THUC
	        )
	    );
	
	    // Assert
	    verify(suat)
	        .capNhatTrangThai(
	            TrangThaiSuatChieu.DA_KET_THUC
	        );
	
	    verify(suatChieuRepository, times(1))
	        .update("SC01", suat);
	}


    @Test
    @DisplayName("11.3 Trạng thái mới null")
    void testCapNhatTrangThai_TrangThaiNull_NemValidationException() throws Exception {
        // Arrange: không cần chuẩn bị thêm dữ liệu

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.capNhatTrangThai("SC01", null));

        verify(suatChieuRepository, never()).findById(any());
        verify(suatChieuRepository, never()).update(any(), any());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = { "   " })
    @DisplayName("11.4 Mã suất null/rỗng/khoảng trắng")
    void testCapNhatTrangThai_MaKhongHopLe_NemValidationException(String ma) throws Exception {
        // Arrange: không cần chuẩn bị thêm dữ liệu

        // Act & Assert
        assertThrows(ValidationException.class,
                () -> service.capNhatTrangThai(ma, TrangThaiSuatChieu.DANG_CHIEU));

        verify(suatChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("11.5 Suất không tồn tại")
    void testCapNhatTrangThai_KhongTonTai_NemEntityNotFoundException() throws Exception {
        // Arrange
        giaLapSuatKhongTimThay("SC99");

        // Act & Assert
        assertThrows(EntityNotFoundException.class,
                () -> service.capNhatTrangThai("SC99", TrangThaiSuatChieu.DANG_CHIEU));

        verify(suatChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("11.6 Nhảy bước SAP_CHIEU → DA_KET_THUC")
    void testCapNhatTrangThai_NhayBuoc_NemValidationException() throws Exception {
        // Arrange
        suatCoTrangThai(TrangThaiSuatChieu.SAP_CHIEU);

        // Act & Assert
        assertThrows(ValidationException.class,
                () -> service.capNhatTrangThai("SC01", TrangThaiSuatChieu.DA_KET_THUC));

        verify(suatChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("11.7 Lùi trạng thái DANG_CHIEU → SAP_CHIEU")
    void testCapNhatTrangThai_Lui_NemValidationException() throws Exception {
        // Arrange
        suatCoTrangThai(TrangThaiSuatChieu.DANG_CHIEU);

        // Act & Assert
        assertThrows(ValidationException.class,
                () -> service.capNhatTrangThai("SC01", TrangThaiSuatChieu.SAP_CHIEU));

        verify(suatChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("11.8 Chuyển sang DA_HUY bằng capNhatTrangThai()")
    void testCapNhatTrangThai_SangDaHuy_NemValidationException() throws Exception {
        // Arrange
        suatCoTrangThai(TrangThaiSuatChieu.SAP_CHIEU);

        // Act & Assert
        assertThrows(ValidationException.class,
                () -> service.capNhatTrangThai("SC01", TrangThaiSuatChieu.DA_HUY));

        verify(suatChieuRepository, never()).update(any(), any());
    }

    @ParameterizedTest
    @EnumSource(value = TrangThaiSuatChieu.class, names = { "DA_KET_THUC", "DA_HUY" })
    @DisplayName("11.9 Từ DA_KET_THUC/DA_HUY sang trạng thái bất kỳ")
    void testCapNhatTrangThai_TuTrangThaiKetThuc_NemValidationException(TrangThaiSuatChieu hienTai) throws Exception {
        // Arrange
        suatCoTrangThai(hienTai);

        // Act & Assert
        for (TrangThaiSuatChieu moi : TrangThaiSuatChieu.values()) {
            assertThrows(ValidationException.class, () -> service.capNhatTrangThai("SC01", moi));
        }

        verify(suatChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("11.10 Chuyển sang đúng trạng thái hiện tại (biên)")
    void testCapNhatTrangThai_CungTrangThai_NemValidationException() throws Exception {
        // Arrange
        suatCoTrangThai(TrangThaiSuatChieu.SAP_CHIEU);

        // Act & Assert
        assertThrows(ValidationException.class,
                () -> service.capNhatTrangThai("SC01", TrangThaiSuatChieu.SAP_CHIEU));

        verify(suatChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("11.11 SAP_CHIEU -> DANG_CHIEU trước giờ bắt đầu (hoặc giờ bắt đầu null) bị từ chối")
    void testCapNhatTrangThai_SangDangChieu_TruocGioBatDau() throws Exception {
        // Arrange: suất bắt đầu ở tương lai (ngày mai)
        SuatChieu suatTuongLai = suatCoTrangThai(TrangThaiSuatChieu.SAP_CHIEU);
        when(suatTuongLai.getThoiGianBatDau()).thenReturn(LocalDateTime.now().plusMinutes(10));

        // Act & Assert
        assertThrows(ValidationException.class,
                () -> service.capNhatTrangThai("SC01", TrangThaiSuatChieu.DANG_CHIEU));

        when(suatTuongLai.getThoiGianBatDau()).thenReturn(null);
        assertThrows(ValidationException.class,
                () -> service.capNhatTrangThai("SC01", TrangThaiSuatChieu.DANG_CHIEU));

        verify(suatTuongLai, never()).capNhatTrangThai(any());
        verify(suatChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("11.12 DANG_CHIEU -> DA_KET_THUC trước giờ kết thúc (hoặc giờ kết thúc null) bị từ chối")
    void testCapNhatTrangThai_SangDaKetThuc_TruocGioKetThuc() throws Exception {
        // Arrange: suất kết thúc ở tương lai
        SuatChieu suatDangChieu = suatCoTrangThai(TrangThaiSuatChieu.DANG_CHIEU);
        when(suatDangChieu.getThoiGianKetThuc()).thenReturn(LocalDateTime.now().plusMinutes(10));

        // Act & Assert
        assertThrows(ValidationException.class,
                () -> service.capNhatTrangThai("SC01", TrangThaiSuatChieu.DA_KET_THUC));

        when(suatDangChieu.getThoiGianKetThuc()).thenReturn(null);
        assertThrows(ValidationException.class,
                () -> service.capNhatTrangThai("SC01", TrangThaiSuatChieu.DA_KET_THUC));

        verify(suatDangChieu, never()).capNhatTrangThai(any());
        verify(suatChieuRepository, never()).update(any(), any());
    }

    // ===================== 12. demSoLuongSuatChieu() =====================

    @Test
    @DisplayName("12.1 Repository có 5 suất")
    void testDemSoLuongSuatChieu_CoNhieuSuat_TraVe5() {
        // Arrange
        when(suatChieuRepository.count()).thenReturn(5L);

        // Act & Assert
        assertEquals(5L, service.demSoLuongSuatChieu());
    }

    @Test
    @DisplayName("12.2 Repository không có suất")
    void testDemSoLuongSuatChieu_KhongCoSuat_TraVe0() {
        // Arrange
        when(suatChieuRepository.count()).thenReturn(0L);

        // Act & Assert
        assertEquals(0L, service.demSoLuongSuatChieu());
    }

    // ===================== 13. Tra cứu suất chiếu công khai (Bước II) =====================

    private SuatChieu taoSuatCoGia(String ma, TrangThaiSuatChieu tt, PhongChieu phong, Phim phim,
            LocalDateTime bd, LocalDateTime kt, String giaVe) {
        SuatChieu s = taoSuat(ma, tt, phong, phim, bd, kt);
        when(s.getGiaVe()).thenReturn(new BigDecimal(giaVe));
        return s;
    }

    private List<String> trichMaSuatChieu(List<SuatChieu> danhSach) {
        return danhSach.stream().map(SuatChieu::getMaSuatChieu).collect(Collectors.toList());
    }

    @Test
    @DisplayName("S01: Chỉ lấy suất chiếu có thể đặt vé trong dữ liệu hỗn hợp")
    void testLaySuatChieuCoTheDatVe_HonHop() throws Exception {
        PhongChieu phongHoatDong = taoPhong("PC01", TrangThaiPhongChieu.HOAT_DONG);
        PhongChieu phongNgung = taoPhong("PC02", TrangThaiPhongChieu.NGUNG_HOAT_DONG);
        Phim p1 = taoPhim("P001", 120, true);
        Phim p2 = taoPhim("P002", 120, true);
        Phim p3Ngung = taoPhim("P003", 120, false);
        LocalDateTime hienTai = LocalDateTime.now();

        SuatChieu sc001 = taoSuatCoGia("SC001", TrangThaiSuatChieu.SAP_CHIEU, phongHoatDong, p1,
                hienTai.plusDays(2), hienTai.plusDays(2).plusMinutes(120), "80000");
        SuatChieu sc002 = taoSuatCoGia("SC002", TrangThaiSuatChieu.SAP_CHIEU, phongHoatDong, p1,
                hienTai.plusDays(3), hienTai.plusDays(3).plusMinutes(120), "60000");
        SuatChieu sc003 = taoSuatCoGia("SC003", TrangThaiSuatChieu.SAP_CHIEU, phongHoatDong, p2,
                hienTai.plusDays(1), hienTai.plusDays(1).plusMinutes(120), "70000");
        SuatChieu sc004DaQua = taoSuatCoGia("SC004", TrangThaiSuatChieu.SAP_CHIEU, phongHoatDong, p1,
                hienTai.minusHours(2), hienTai.minusMinutes(10), "50000");
        SuatChieu sc005PhimNgung = taoSuatCoGia("SC005", TrangThaiSuatChieu.SAP_CHIEU, phongHoatDong, p3Ngung,
                hienTai.plusDays(4), hienTai.plusDays(4).plusMinutes(120), "90000");
        SuatChieu sc006PhongNgung = taoSuatCoGia("SC006", TrangThaiSuatChieu.SAP_CHIEU, phongNgung, p1,
                hienTai.plusDays(5), hienTai.plusDays(5).plusMinutes(120), "45000");
        SuatChieu sc007DaHuy = taoSuatCoGia("SC007", TrangThaiSuatChieu.DA_HUY, phongHoatDong, p1,
                hienTai.plusDays(6), hienTai.plusDays(6).plusMinutes(120), "40000");

        giaLapSuatFindAllBy(List.of(sc001, sc002, sc003, sc004DaQua, sc005PhimNgung, sc006PhongNgung, sc007DaHuy));

        List<SuatChieu> ketQua = service.laySuatChieuCoTheDatVe();

        assertEquals(List.of("SC003", "SC001", "SC002"), trichMaSuatChieu(ketQua));
        verify(suatChieuRepository, never()).save(any(), any());
        verify(suatChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("S02a: Loại suất chiếu đã hủy")
    void testLaySuatChieuCoTheDatVe_SuatDaHuy() {
        PhongChieu phong = taoPhong("PC01", TrangThaiPhongChieu.HOAT_DONG);
        Phim p1 = taoPhim("P001", 120, true);
        LocalDateTime hienTai = LocalDateTime.now();

        SuatChieu hopLe = taoSuatCoGia("SC001", TrangThaiSuatChieu.SAP_CHIEU, phong, p1,
                hienTai.plusDays(1), hienTai.plusDays(1).plusMinutes(120), "80000");
        SuatChieu daHuy = taoSuatCoGia("SC002", TrangThaiSuatChieu.DA_HUY, phong, p1,
                hienTai.plusDays(2), hienTai.plusDays(2).plusMinutes(120), "60000");

        giaLapSuatFindAllBy(List.of(hopLe, daHuy));

        assertEquals(List.of("SC001"), trichMaSuatChieu(service.laySuatChieuCoTheDatVe()));
    }

    @Test
    @DisplayName("S02b: Loại suất chiếu đã bắt đầu, đang chiếu hoặc đã kết thúc")
    void testLaySuatChieuCoTheDatVe_SuatDaBatDau() {
        PhongChieu phong = taoPhong("PC01", TrangThaiPhongChieu.HOAT_DONG);
        Phim p1 = taoPhim("P001", 120, true);
        LocalDateTime hienTai = LocalDateTime.now();

        SuatChieu hopLe = taoSuatCoGia("SC001", TrangThaiSuatChieu.SAP_CHIEU, phong, p1,
                hienTai.plusDays(1), hienTai.plusDays(1).plusMinutes(120), "80000");
        SuatChieu dangChieu = taoSuatCoGia("SC003", TrangThaiSuatChieu.DANG_CHIEU, phong, p1,
                hienTai.plusDays(2), hienTai.plusDays(2).plusMinutes(120), "60000");
        SuatChieu daKetThuc = taoSuatCoGia("SC004", TrangThaiSuatChieu.DA_KET_THUC, phong, p1,
                hienTai.plusDays(2), hienTai.plusDays(2).plusMinutes(120), "60000");
        SuatChieu daQuaGio = taoSuatCoGia("SC005", TrangThaiSuatChieu.SAP_CHIEU, phong, p1,
                hienTai.minusMinutes(1), hienTai.plusMinutes(119), "50000");

        giaLapSuatFindAllBy(List.of(hopLe, dangChieu, daKetThuc, daQuaGio));

        assertEquals(List.of("SC001"), trichMaSuatChieu(service.laySuatChieuCoTheDatVe()));
    }

    @Test
    @DisplayName("S03: Không hiển thị suất có phim ngừng kinh doanh")
    void testLaySuatChieuCoTheDatVe_PhimNgungKinhDoanh() {
        PhongChieu phong = taoPhong("PC01", TrangThaiPhongChieu.HOAT_DONG);
        Phim p1 = taoPhim("P001", 120, true);
        Phim p3Ngung = taoPhim("P003", 120, false);
        LocalDateTime hienTai = LocalDateTime.now();

        SuatChieu hopLe = taoSuatCoGia("SC001", TrangThaiSuatChieu.SAP_CHIEU, phong, p1,
                hienTai.plusDays(2), hienTai.plusDays(2).plusMinutes(120), "80000");
        SuatChieu phimNgung = taoSuatCoGia("SC005", TrangThaiSuatChieu.SAP_CHIEU, phong, p3Ngung,
                hienTai.plusDays(4), hienTai.plusDays(4).plusMinutes(120), "90000");

        giaLapSuatFindAllBy(List.of(hopLe, phimNgung));

        assertEquals(List.of("SC001"), trichMaSuatChieu(service.laySuatChieuCoTheDatVe()));
    }

    @Test
    @DisplayName("S04: Không hiển thị suất có phòng ngừng hoạt động hoặc đang bảo trì")
    void testLaySuatChieuCoTheDatVe_PhongKhongHoatDong() {
        PhongChieu phongHoatDong = taoPhong("PC01", TrangThaiPhongChieu.HOAT_DONG);
        PhongChieu phongNgung = taoPhong("PC02", TrangThaiPhongChieu.NGUNG_HOAT_DONG);
        PhongChieu phongBaoTri = taoPhong("PC03", TrangThaiPhongChieu.BAO_TRI);
        Phim p1 = taoPhim("P001", 120, true);
        LocalDateTime hienTai = LocalDateTime.now();

        SuatChieu hopLe = taoSuatCoGia("SC001", TrangThaiSuatChieu.SAP_CHIEU, phongHoatDong, p1,
                hienTai.plusDays(2), hienTai.plusDays(2).plusMinutes(120), "80000");
        SuatChieu suatPhongNgung = taoSuatCoGia("SC002", TrangThaiSuatChieu.SAP_CHIEU, phongNgung, p1,
                hienTai.plusDays(1), hienTai.plusDays(1).plusMinutes(120), "60000");
        SuatChieu suatPhongBaoTri = taoSuatCoGia("SC003", TrangThaiSuatChieu.SAP_CHIEU, phongBaoTri, p1,
                hienTai.plusDays(3), hienTai.plusDays(3).plusMinutes(120), "70000");

        giaLapSuatFindAllBy(List.of(hopLe, suatPhongNgung, suatPhongBaoTri));

        assertEquals(List.of("SC001"), trichMaSuatChieu(service.laySuatChieuCoTheDatVe()));
    }

    @Test
    @DisplayName("13.0a Loại suất chiếu thiếu liên kết (phim null, phòng null, giờ bắt đầu null hoặc phần tử null)")
    void testLaySuatChieuCoTheDatVe_ThieuLienKet() {
        PhongChieu phong = taoPhong("PC01", TrangThaiPhongChieu.HOAT_DONG);
        Phim p1 = taoPhim("P001", 120, true);
        LocalDateTime hienTai = LocalDateTime.now();

        SuatChieu hopLe = taoSuatCoGia("SC001", TrangThaiSuatChieu.SAP_CHIEU, phong, p1,
                hienTai.plusDays(1), hienTai.plusDays(1).plusMinutes(120), "80000");
        SuatChieu thieuPhim = taoSuatCoGia("SC002", TrangThaiSuatChieu.SAP_CHIEU, phong, null,
                hienTai.plusDays(2), hienTai.plusDays(2).plusMinutes(120), "70000");
        SuatChieu thieuPhong = taoSuatCoGia("SC003", TrangThaiSuatChieu.SAP_CHIEU, null, p1,
                hienTai.plusDays(2), hienTai.plusDays(2).plusMinutes(120), "70000");
        SuatChieu thieuBatDau = taoSuatCoGia("SC004", TrangThaiSuatChieu.SAP_CHIEU, phong, p1,
                null, hienTai.plusDays(2).plusMinutes(120), "70000");

        List<SuatChieu> nguon = new ArrayList<>();
        nguon.add(null);
        nguon.add(hopLe);
        nguon.add(thieuPhim);
        nguon.add(thieuPhong);
        nguon.add(thieuBatDau);
        giaLapSuatFindAllBy(nguon);

        List<SuatChieu> ketQua = assertDoesNotThrow(() -> service.laySuatChieuCoTheDatVe());

        assertEquals(List.of("SC001"), trichMaSuatChieu(ketQua));
    }

    @Test
    @DisplayName("S05: Mặc định sắp xếp theo thời gian bắt đầu tăng dần (SC003 -> SC001 -> SC002)")
    void testLaySuatChieuCoTheDatVe_SapXepTangDan() {
        PhongChieu phong = taoPhong("PC01", TrangThaiPhongChieu.HOAT_DONG);
        Phim p1 = taoPhim("P001", 120, true);
        Phim p2 = taoPhim("P002", 120, true);
        LocalDateTime hienTai = LocalDateTime.now();

        SuatChieu sc001 = taoSuatCoGia("SC001", TrangThaiSuatChieu.SAP_CHIEU, phong, p1,
                hienTai.plusDays(2), hienTai.plusDays(2).plusMinutes(120), "80000");
        SuatChieu sc002 = taoSuatCoGia("SC002", TrangThaiSuatChieu.SAP_CHIEU, phong, p1,
                hienTai.plusDays(3), hienTai.plusDays(3).plusMinutes(120), "60000");
        SuatChieu sc003 = taoSuatCoGia("SC003", TrangThaiSuatChieu.SAP_CHIEU, phong, p2,
                hienTai.plusDays(1), hienTai.plusDays(1).plusMinutes(120), "70000");

        giaLapSuatFindAllBy(List.of(sc001, sc002, sc003));

        List<SuatChieu> ketQua = service.laySuatChieuCoTheDatVe();

        assertEquals(List.of("SC003", "SC001", "SC002"), trichMaSuatChieu(ketQua));
        assertEquals(List.of("SC003", "SC001", "SC002"),
                trichMaSuatChieu(service.laySuatChieuCoTheDatVe(new SapXepTheoThoiGian())));
    }

    @Test
    @DisplayName("S06: Sắp xếp theo giá vé cơ bản tăng dần sử dụng Strategy (SC002 -> SC003 -> SC001)")
    void testS06_LaySuatChieuCoTheDatVe_SapXepTheoGiaBangStrategy() {
        PhongChieu phong = taoPhong("PC01", TrangThaiPhongChieu.HOAT_DONG);
        Phim p1 = taoPhim("P001", 120, true);
        Phim p2 = taoPhim("P002", 120, true);
        LocalDateTime hienTai = LocalDateTime.now();

        SuatChieu sc001 = taoSuatCoGia("SC001", TrangThaiSuatChieu.SAP_CHIEU, phong, p1,
                hienTai.plusDays(2), hienTai.plusDays(2).plusMinutes(120), "80000");
        SuatChieu sc002 = taoSuatCoGia("SC002", TrangThaiSuatChieu.SAP_CHIEU, phong, p1,
                hienTai.plusDays(3), hienTai.plusDays(3).plusMinutes(120), "60000");
        SuatChieu sc003 = taoSuatCoGia("SC003", TrangThaiSuatChieu.SAP_CHIEU, phong, p2,
                hienTai.plusDays(1), hienTai.plusDays(1).plusMinutes(120), "70000");

        giaLapSuatFindAllBy(List.of(sc001, sc002, sc003));

        List<SuatChieu> ketQua = service.laySuatChieuCoTheDatVe(new SapXepTheoGiaVe());

        assertEquals(List.of("SC002", "SC003", "SC001"), trichMaSuatChieu(ketQua));
    }

    @Test
    @DisplayName("13.0b Danh sách suất chiếu có thể đặt vé là chỉ đọc")
    void testLaySuatChieuCoTheDatVe_DanhSachKhongTheChinhSua() {
        PhongChieu phong = taoPhong("PC01", TrangThaiPhongChieu.HOAT_DONG);
        Phim p1 = taoPhim("P001", 120, true);
        LocalDateTime hienTai = LocalDateTime.now();
        SuatChieu sc001 = taoSuatCoGia("SC001", TrangThaiSuatChieu.SAP_CHIEU, phong, p1,
                hienTai.plusDays(1), hienTai.plusDays(1).plusMinutes(120), "80000");
        giaLapSuatFindAllBy(List.of(sc001));

        List<SuatChieu> ketQua = service.laySuatChieuCoTheDatVe();

        assertThrows(UnsupportedOperationException.class, () -> ketQua.add(sc001));
        assertThrows(UnsupportedOperationException.class, ketQua::clear);
    }

    @Test
    @DisplayName("13.0c Repository không có dữ liệu -> trả danh sách rỗng")
    void testLaySuatChieuCoTheDatVe_KhongCoDuLieu() {
        khongCoSuatKhac();

        assertTrue(service.laySuatChieuCoTheDatVe().isEmpty());
        assertTrue(service.laySuatChieuCoTheDatVe(new SapXepTheoGiaVe()).isEmpty());
    }

    @Test
    @DisplayName("13.0d Truyền Strategy null hoặc Strategy trả về null bị từ chối")
    void testLaySuatChieuCoTheDatVe_StrategyKhongHopLe_NemNullPointerException() {
        assertThrows(NullPointerException.class, () -> service.laySuatChieuCoTheDatVe(null));

        khongCoSuatKhac();
        assertThrows(NullPointerException.class, () -> service.laySuatChieuCoTheDatVe(ds -> null));
    }

    @Test
    @DisplayName("S07: Lấy suất chiếu có thể đặt thuộc đúng một phim và hỗ trợ sắp xếp theo Strategy")
    void testS07_LaySuatChieuCoTheDatVeTheoPhim_DungPhimVaSapXepDung() throws Exception {
        PhongChieu phong = taoPhong("PC01", TrangThaiPhongChieu.HOAT_DONG);
        Phim p1 = taoPhim("P001", 120, true);
        Phim p2 = taoPhim("P002", 120, true);
        LocalDateTime hienTai = LocalDateTime.now();

        SuatChieu sc001 = taoSuatCoGia("SC001", TrangThaiSuatChieu.SAP_CHIEU, phong, p1,
                hienTai.plusDays(2), hienTai.plusDays(2).plusMinutes(120), "80000");
        SuatChieu sc002 = taoSuatCoGia("SC002", TrangThaiSuatChieu.SAP_CHIEU, phong, p1,
                hienTai.plusDays(3), hienTai.plusDays(3).plusMinutes(120), "60000");
        SuatChieu sc003 = taoSuatCoGia("SC003", TrangThaiSuatChieu.SAP_CHIEU, phong, p2,
                hienTai.plusDays(1), hienTai.plusDays(1).plusMinutes(120), "70000");
        SuatChieu sc004DaQua = taoSuatCoGia("SC004", TrangThaiSuatChieu.SAP_CHIEU, phong, p1,
                hienTai.minusHours(3), hienTai.minusHours(1), "50000");
        SuatChieu sc008DaHuy = taoSuatCoGia("SC008", TrangThaiSuatChieu.DA_HUY, phong, p1,
                hienTai.plusDays(1), hienTai.plusDays(1).plusMinutes(120), "40000");

        giaLapSuatFindAllBy(List.of(sc001, sc002, sc003, sc004DaQua, sc008DaHuy));

        List<SuatChieu> theoThoiGian = service.laySuatChieuCoTheDatVeTheoPhim("P001");
        List<SuatChieu> theoGia = service.laySuatChieuCoTheDatVeTheoPhim("P001", new SapXepTheoGiaVe());

        assertEquals(List.of("SC001", "SC002"), trichMaSuatChieu(theoThoiGian));
        assertEquals(List.of("SC002", "SC001"), trichMaSuatChieu(theoGia));
        assertThrows(UnsupportedOperationException.class, () -> theoGia.add(sc003));
        verify(suatChieuRepository, never()).save(any(), any());
        verify(suatChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("S08: Trả danh sách rỗng nếu phim hợp lệ nhưng không có suất chiếu có thể đặt")
    void testS08_LaySuatChieuCoTheDatVeTheoPhim_KhongCoSuatPhuHop_TraDanhSachRong() throws Exception {
        PhongChieu phong = taoPhong("PC01", TrangThaiPhongChieu.HOAT_DONG);
        Phim p1 = taoPhim("P001", 120, true);
        Phim p2 = taoPhim("P002", 120, true);
        LocalDateTime hienTai = LocalDateTime.now();

        SuatChieu scP1DaQua = taoSuatCoGia("SC004", TrangThaiSuatChieu.SAP_CHIEU, phong, p1,
                hienTai.minusHours(2), hienTai.minusMinutes(10), "50000");
        SuatChieu scP2HopLe = taoSuatCoGia("SC003", TrangThaiSuatChieu.SAP_CHIEU, phong, p2,
                hienTai.plusDays(1), hienTai.plusDays(1).plusMinutes(120), "70000");

        giaLapSuatFindAllBy(List.of(scP1DaQua, scP2HopLe));

        List<SuatChieu> ketQua = service.laySuatChieuCoTheDatVeTheoPhim("P001", new SapXepTheoThoiGian());

        assertTrue(ketQua.isEmpty());
    }

    @Test
    @DisplayName("13.1 Lấy suất chiếu công khai theo phim không tồn tại ném EntityNotFoundException")
    void testLaySuatChieuCoTheDatVeTheoPhim_PhimKhongTonTai_NemEntityNotFoundException() {
        when(phimRepository.findById("P999")).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> service.laySuatChieuCoTheDatVeTheoPhim("P999", new SapXepTheoThoiGian()));

        verify(suatChieuRepository, never()).findAllBy(ArgumentMatchers.<Predicate<? super SuatChieu>>any());
    }

    @Test
    @DisplayName("13.2 Lấy suất chiếu công khai theo phim ngừng kinh doanh ném EntityNotFoundException")
    void testLaySuatChieuCoTheDatVeTheoPhim_PhimNgungKinhDoanh_NemEntityNotFoundException() {
        taoPhim("P003", 120, false);

        assertThrows(EntityNotFoundException.class,
                () -> service.laySuatChieuCoTheDatVeTheoPhim("P003", new SapXepTheoThoiGian()));

        verify(suatChieuRepository, never()).findAllBy(ArgumentMatchers.<Predicate<? super SuatChieu>>any());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = { "   " })
    @DisplayName("13.3 Lấy suất chiếu công khai theo mã phim không hợp lệ ném ValidationException")
    void testLaySuatChieuCoTheDatVeTheoPhim_MaPhimKhongHopLe_NemValidationException(String maPhim) {
        assertThrows(ValidationException.class,
                () -> service.laySuatChieuCoTheDatVeTheoPhim(maPhim, new SapXepTheoThoiGian()));

        verify(phimRepository, never()).findById(any());
        verify(suatChieuRepository, never()).findAllBy(ArgumentMatchers.<Predicate<? super SuatChieu>>any());
    }

    @Test
    @DisplayName("13.4 Lấy suất chiếu công khai theo phim với strategy null ném NullPointerException")
    void testLaySuatChieuCoTheDatVeTheoPhim_StrategyNull_NemNullPointerException() {
        assertThrows(NullPointerException.class,
                () -> service.laySuatChieuCoTheDatVeTheoPhim("P001", (SapXepSuatChieuStrategy) null));

        verify(phimRepository, never()).findById(any());
        verify(suatChieuRepository, never()).findAllBy(ArgumentMatchers.<Predicate<? super SuatChieu>>any());
    }

    @Test
    @DisplayName("S09: Tra cứu chi tiết suất chiếu công khai hợp lệ thành công")
    void testS09_TimSuatChieuCoTheDatVeTheoMa_HopLe_TraVeSuatChieu() throws Exception {
        PhongChieu phong = taoPhong("PC01", TrangThaiPhongChieu.HOAT_DONG);
        Phim p1 = taoPhim("P001", 120, true);
        LocalDateTime hienTai = LocalDateTime.now();
        SuatChieu sc001 = taoSuatCoGia("SC001", TrangThaiSuatChieu.SAP_CHIEU, phong, p1,
                hienTai.plusDays(2), hienTai.plusDays(2).plusMinutes(120), "80000");
        giaLapSuatTimThay("SC001", sc001);

        SuatChieu ketQua = service.timSuatChieuCoTheDatVeTheoMa("SC001");

        assertSame(sc001, ketQua);
        verify(suatChieuRepository, never()).save(any(), any());
        verify(suatChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("S10: Không trả suất chiếu đã hết điều kiện đặt vé hoặc không tồn tại")
    void testS10_TimSuatChieuCoTheDatVeTheoMa_KhongDuDieuKienHoacKhongTonTai_NemEntityNotFoundException() {
        PhongChieu phongHoatDong = taoPhong("PC01", TrangThaiPhongChieu.HOAT_DONG);
        PhongChieu phongNgung = taoPhong("PC02", TrangThaiPhongChieu.NGUNG_HOAT_DONG);
        Phim p1 = taoPhim("P001", 120, true);
        Phim p3Ngung = taoPhim("P003", 120, false);
        LocalDateTime hienTai = LocalDateTime.now();

        giaLapSuatKhongTimThay("SC999");
        giaLapSuatTimThay("SC004", taoSuatCoGia("SC004", TrangThaiSuatChieu.SAP_CHIEU, phongHoatDong, p1,
                hienTai.minusHours(2), hienTai.minusMinutes(10), "50000"));
        giaLapSuatTimThay("SC005", taoSuatCoGia("SC005", TrangThaiSuatChieu.SAP_CHIEU, phongHoatDong, p3Ngung,
                hienTai.plusDays(4), hienTai.plusDays(4).plusMinutes(120), "90000"));
        giaLapSuatTimThay("SC006", taoSuatCoGia("SC006", TrangThaiSuatChieu.SAP_CHIEU, phongNgung, p1,
                hienTai.plusDays(2), hienTai.plusDays(2).plusMinutes(120), "70000"));
        giaLapSuatTimThay("SC007", taoSuatCoGia("SC007", TrangThaiSuatChieu.DA_HUY, phongHoatDong, p1,
                hienTai.plusDays(2), hienTai.plusDays(2).plusMinutes(120), "70000"));
        giaLapSuatTimThay("SC008", taoSuatCoGia("SC008", TrangThaiSuatChieu.DANG_CHIEU, phongHoatDong, p1,
                hienTai.plusDays(2), hienTai.plusDays(2).plusMinutes(120), "70000"));
        giaLapSuatTimThay("SC009", taoSuatCoGia("SC009", TrangThaiSuatChieu.DA_KET_THUC, phongHoatDong, p1,
                hienTai.plusDays(2), hienTai.plusDays(2).plusMinutes(120), "70000"));

        assertThrows(EntityNotFoundException.class, () -> service.timSuatChieuCoTheDatVeTheoMa("SC999"));
        assertThrows(EntityNotFoundException.class, () -> service.timSuatChieuCoTheDatVeTheoMa("SC004"));
        assertThrows(EntityNotFoundException.class, () -> service.timSuatChieuCoTheDatVeTheoMa("SC005"));
        assertThrows(EntityNotFoundException.class, () -> service.timSuatChieuCoTheDatVeTheoMa("SC006"));
        assertThrows(EntityNotFoundException.class, () -> service.timSuatChieuCoTheDatVeTheoMa("SC007"));
        assertThrows(EntityNotFoundException.class, () -> service.timSuatChieuCoTheDatVeTheoMa("SC008"));
        assertThrows(EntityNotFoundException.class, () -> service.timSuatChieuCoTheDatVeTheoMa("SC009"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = { "   " })
    @DisplayName("13.5 Tra cứu chi tiết suất chiếu công khai với mã không hợp lệ ném ValidationException")
    void testTimSuatChieuCoTheDatVeTheoMa_MaKhongHopLe_NemValidationException(String maSuat) {
        assertThrows(ValidationException.class, () -> service.timSuatChieuCoTheDatVeTheoMa(maSuat));

        verify(suatChieuRepository, never()).findById(any());
    }
}