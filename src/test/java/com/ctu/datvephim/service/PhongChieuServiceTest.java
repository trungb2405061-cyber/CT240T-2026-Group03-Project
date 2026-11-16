package com.ctu.datvephim.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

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
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.ctu.datvephim.exception.DuplicateKeyException;
import com.ctu.datvephim.exception.EntityNotFoundException;
import com.ctu.datvephim.exception.ValidationException;
import com.ctu.datvephim.model.Ghe;
import com.ctu.datvephim.model.PhongChieu;
import com.ctu.datvephim.model.SuatChieu;
import com.ctu.datvephim.model.TrangThaiPhongChieu;
import com.ctu.datvephim.model.VeXemPhim;
import com.ctu.datvephim.repository.IGenericRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("PhongChieuService Unit Test")
class PhongChieuServiceTest {
	@Mock
	private IGenericRepository<PhongChieu, String> phongChieuRepository;
	@Mock
	private IGenericRepository<SuatChieu, String> suatChieuRepository;
	@Mock
	private IGenericRepository<VeXemPhim, String> veRepository;
	private PhongChieuService service;
	
	@BeforeEach
	void setUp() {
	    service = new PhongChieuService(phongChieuRepository, suatChieuRepository, veRepository);
	    // Mặc định không có suất chiếu cản trở việc thay đổi phòng.
	    lenient().when(suatChieuRepository.findAllBy(
	        ArgumentMatchers.<Predicate<? super SuatChieu>>any()
	    )).thenReturn(List.of());
	}


    // ===================== HÀM HỖ TRỢ =====================

	private PhongChieu taoPhong(String ma) {
	    PhongChieu phong = mock(PhongChieu.class);
	    when(phong.getMaPhongChieu()).thenReturn(ma);
	    // Mặc định phòng đang hoạt động.
	    lenient().when(phong.kiemTraPhongHoatDong())
	             .thenReturn(true);

	    return phong;
	}

    private void giaLapTimThay(String ma, PhongChieu phong) {
        doReturn(Optional.of(phong)).when(phongChieuRepository).findById(ma);
    }

    private void giaLapKhongTimThay(String ma) {
        doReturn(Optional.empty()).when(phongChieuRepository).findById(ma);
    }

    /** findAllBy thực thi đúng Predicate trên danh sách nguồn. */
    private void giaLapFindAllBy(List<PhongChieu> nguon) {
        doAnswer(inv -> {
            Predicate<PhongChieu> p = inv.getArgument(0);
            return nguon.stream().filter(p).collect(Collectors.toList());
        }).when(phongChieuRepository).findAllBy(ArgumentMatchers.<Predicate<? super PhongChieu>>any());
    }

    // ===================== 0. CONSTRUCTOR =====================

    @Test
    @DisplayName("Khởi tạo với ba Repository hợp lệ")
    void testConstructor_RepositoryHopLe_KhoiTaoThanhCong() {

        PhongChieuService s = new PhongChieuService(
                phongChieuRepository,
                suatChieuRepository,
                veRepository
        );

        assertNotNull(s);
    }

    @Test
    @DisplayName("Constructor từ chối Repository null")
    void testConstructor_RepositoryNull_NemNullPointerException() {

        assertThrows(NullPointerException.class,
            () -> new PhongChieuService(
                null, suatChieuRepository, veRepository
            )
        );

        assertThrows(NullPointerException.class,
            () -> new PhongChieuService(
                phongChieuRepository, null, veRepository
            )
        );

        assertThrows(NullPointerException.class,
            () -> new PhongChieuService(
                phongChieuRepository, suatChieuRepository, null
            )
        );
    }

    // ===================== 1. themPhongChieu() =====================

    @Test
    @DisplayName("1.1 Thêm phòng hợp lệ, mã chưa tồn tại")
    void testThemPhongChieu_HopLe_GoiSaveMotLan() throws Exception {
        // Arrange
        PhongChieu phong = taoPhong("P01");
        when(phongChieuRepository.existsById("P01")).thenReturn(false);

        // Act & Assert
        assertDoesNotThrow(() -> service.themPhongChieu(phong));

        verify(phongChieuRepository, times(1)).save("P01", phong);
    }

    @Test
    @DisplayName("1.2 Thêm phòng null")
    void testThemPhongChieu_PhongNull_NemValidationException() throws Exception {
        // Arrange: không cần chuẩn bị thêm dữ liệu

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.themPhongChieu(null));

        verify(phongChieuRepository, never()).existsById(anyString());
        verify(phongChieuRepository, never()).save(any(), any());
    }

    @Test
    @DisplayName("1.3 Thêm phòng có mã null")
    void testThemPhongChieu_MaNull_NemIllegalArgumentException() throws Exception {
        // Arrange
        PhongChieu phong = taoPhong(null);

        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> service.themPhongChieu(phong));

        verify(phongChieuRepository, never()).existsById(anyString());
        verify(phongChieuRepository, never()).save(any(), any());
    }

    @Test
    @DisplayName("1.4 Thêm phòng có mã rỗng/khoảng trắng")
    void testThemPhongChieu_MaKhoangTrang_NemIllegalArgumentException() throws Exception {
        // Arrange
        PhongChieu phong = taoPhong("   ");

        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> service.themPhongChieu(phong));

        verify(phongChieuRepository, never()).existsById(anyString());
        verify(phongChieuRepository, never()).save(any(), any());
    }

    @Test
    @DisplayName("1.5 Thêm phòng có mã đã tồn tại")
    void testThemPhongChieu_MaDaTonTai_NemDuplicateKeyException() throws Exception {
        // Arrange
        PhongChieu phong = taoPhong("P01");
        when(phongChieuRepository.existsById("P01")).thenReturn(true);

        // Act & Assert
        assertThrows(DuplicateKeyException.class, () -> service.themPhongChieu(phong));

        verify(phongChieuRepository, never()).save(any(), any());
    }

    // ===================== 2. timPhongChieuTheoMa() =====================

    @Test
    @DisplayName("2.1 Tìm phòng có mã tồn tại")
    void testTimPhongChieuTheoMa_TonTai_TraVePhong() throws Exception {
        // Arrange
        PhongChieu phong = taoPhong("P01");
        giaLapTimThay("P01", phong);

        // Act
        PhongChieu ketQua = service.timPhongChieuTheoMa("P01");

        // Assert
        assertSame(phong, ketQua);
        verify(phongChieuRepository, never()).save(any(), any());
        verify(phongChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("2.2 Tìm phòng không tồn tại")
    void testTimPhongChieuTheoMa_KhongTonTai_NemEntityNotFoundException() {
        // Arrange
        giaLapKhongTimThay("P999");

        // Act & Assert
        EntityNotFoundException ex = assertThrows(EntityNotFoundException.class,
                () -> service.timPhongChieuTheoMa("P999"));

        assertTrue(ex.getMessage().contains("P999"));
    }

    @Test
    @DisplayName("2.3 Tìm phòng với mã null")
    void testTimPhongChieuTheoMa_MaNull_NemIllegalArgumentException() {
        // Arrange: không cần chuẩn bị thêm dữ liệu

        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> service.timPhongChieuTheoMa(null));

        verify(phongChieuRepository, never()).findById(any());
    }

    @Test
    @DisplayName("2.4 Tìm phòng với mã rỗng/khoảng trắng")
    void testTimPhongChieuTheoMa_MaKhoangTrang_NemIllegalArgumentException() {
        // Arrange: không cần chuẩn bị thêm dữ liệu

        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> service.timPhongChieuTheoMa("   "));

        verify(phongChieuRepository, never()).findById(any());
    }


    // ===================== 3. layTatCaPhongChieu() =====================

    @Test
    @DisplayName("3.1 Repository có nhiều phòng")
    void testLayTatCaPhongChieu_CoNhieuPhong_TraDuPhong() {
        // Arrange
        PhongChieu p1 = taoPhong("P01");
        PhongChieu p2 = taoPhong("P02");
        doReturn(List.of(p1, p2)).when(phongChieuRepository).findAll();

        // Act
        List<PhongChieu> ketQua = service.layTatCaPhongChieu();

        // Assert
        assertEquals(2, ketQua.size());
        assertTrue(ketQua.contains(p1) && ketQua.contains(p2));
    }

    @Test
    @DisplayName("3.2 Repository không có phòng")
    void testLayTatCaPhongChieu_KhongCoPhong_TraDanhSachRong() {
        // Arrange
        doReturn(new ArrayList<PhongChieu>()).when(phongChieuRepository).findAll();

        // Act & Assert
        assertTrue(service.layTatCaPhongChieu().isEmpty());
    }


    // ===================== 4. layPhongChieuHoatDong() =====================

    @Test
    @DisplayName("4.1 Có cả phòng hoạt động và không hoạt động")
    void testLayPhongChieuHoatDong_HonHop_ChiTraPhongHoatDong() {
        // Arrange
        PhongChieu hoatDong = taoPhong("P01");
        PhongChieu baoTri = taoPhong("P02");
        PhongChieu ngung = taoPhong("P03");
        when(hoatDong.kiemTraPhongHoatDong()).thenReturn(true);
        when(baoTri.kiemTraPhongHoatDong()).thenReturn(false);
        when(ngung.kiemTraPhongHoatDong()).thenReturn(false);
        giaLapFindAllBy(List.of(hoatDong, baoTri, ngung));

        // Act
        List<PhongChieu> ketQua = service.layPhongChieuHoatDong();

        // Assert
        assertEquals(1, ketQua.size());
        assertSame(hoatDong, ketQua.get(0));
        verify(phongChieuRepository, times(1)).findAllBy(ArgumentMatchers.<Predicate<? super PhongChieu>>any());
    }

    @Test
    @DisplayName("4.2 Không có phòng hoạt động")
    void testLayPhongChieuHoatDong_KhongCoPhongHoatDong_TraDanhSachRong() {
        // Arrange
        PhongChieu baoTri = taoPhong("P02");
        PhongChieu ngung = taoPhong("P03");
        when(baoTri.kiemTraPhongHoatDong()).thenReturn(false);
        when(ngung.kiemTraPhongHoatDong()).thenReturn(false);
        giaLapFindAllBy(List.of(baoTri, ngung));

        // Act & Assert
        assertTrue(service.layPhongChieuHoatDong().isEmpty());
    }


    // ===================== 5. capNhatTenPhongChieu() =====================

    @Test
    @DisplayName("5.1 Cập nhật tên hợp lệ")
    void testCapNhatTenPhongChieu_HopLe_CapNhatVaUpdate() throws Exception {
        // Arrange
        PhongChieu phong = taoPhong("P01");
        giaLapTimThay("P01", phong);

        // Act & Assert
        assertDoesNotThrow(() -> service.capNhatTenPhongChieu("P01", "Phòng VIP 1"));

        verify(phong).capNhatThongTin("Phòng VIP 1");
        verify(phongChieuRepository, times(1)).update("P01", phong);
    }

    @Test
    @DisplayName("5.2 Tên mới null")
    void testCapNhatTenPhongChieu_TenNull_NemValidationException() throws Exception {
        // Arrange: không cần chuẩn bị thêm dữ liệu

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.capNhatTenPhongChieu("P01", null));

        verify(phongChieuRepository, never()).findById(any());
        verify(phongChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("5.3 Tên mới rỗng/khoảng trắng")
    void testCapNhatTenPhongChieu_TenKhoangTrang_NemValidationException() throws Exception {
        // Arrange: không cần chuẩn bị thêm dữ liệu

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.capNhatTenPhongChieu("P01", "   "));

        verify(phongChieuRepository, never()).findById(any());
        verify(phongChieuRepository, never()).update(any(), any());
    }


    @Test
    @DisplayName("5.4 Phòng không tồn tại")
    void testCapNhatTenPhongChieu_KhongTonTai_NemEntityNotFoundException() throws Exception {
        // Arrange
        giaLapKhongTimThay("P999");

        // Act & Assert
        assertThrows(EntityNotFoundException.class, () -> service.capNhatTenPhongChieu("P999", "Phòng VIP 1"));

        verify(phongChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("5.5 Cả mã và tên đều không hợp lệ: tên được kiểm tra trước")
    void testCapNhatTenPhongChieu_CaHaiKhongHopLe_NemValidationException() {
        // Arrange: không cần chuẩn bị thêm dữ liệu

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.capNhatTenPhongChieu(null, null));

        verify(phongChieuRepository, never()).findById(any());
    }

    @Test
    @DisplayName("5.6 Tên có khoảng trắng hai đầu")
    void testCapNhatTenPhongChieu_TenCoKhoangTrangHaiDau_TruyenTenDaTrim() throws Exception {
        // Arrange
        PhongChieu phong = taoPhong("P01");
        giaLapTimThay("P01", phong);

        // Act
        service.capNhatTenPhongChieu("P01", "  Phòng VIP 1  ");

        // Assert
        verify(phong).capNhatThongTin("Phòng VIP 1");
    }


    // ===================== 6. capNhatTrangThai() =====================

    @ParameterizedTest
    @EnumSource(TrangThaiPhongChieu.class)
    @DisplayName("6.1 Cập nhật trạng thái hợp lệ (mọi giá trị enum)")
    void testCapNhatTrangThai_HopLe_CapNhatVaUpdate(TrangThaiPhongChieu trangThai) throws Exception {
        // Arrange
        PhongChieu phong = taoPhong("P01");
        giaLapTimThay("P01", phong);

        // Act & Assert
        assertDoesNotThrow(() -> service.capNhatTrangThai("P01", trangThai));

        verify(phong).capNhatTrangThai(trangThai);
        verify(phongChieuRepository, times(1)).update("P01", phong);
    }

    @Test
    @DisplayName("6.2 Trạng thái null")
    void testCapNhatTrangThai_TrangThaiNull_NemValidationException() throws Exception {
        // Arrange: không cần chuẩn bị thêm dữ liệu

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.capNhatTrangThai("P01", null));

        verify(phongChieuRepository, never()).findById(any());
        verify(phongChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("6.3 Mã phòng null")
    void testCapNhatTrangThai_MaNull_NemIllegalArgumentException() throws Exception {
        // Arrange: không cần chuẩn bị thêm dữ liệu

        // Act & Assert
        assertThrows(IllegalArgumentException.class,
                () -> service.capNhatTrangThai(null, TrangThaiPhongChieu.HOAT_DONG));

        verify(phongChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("6.4 Mã phòng rỗng/khoảng trắng")
    void testCapNhatTrangThai_MaKhoangTrang_NemIllegalArgumentException() throws Exception {
        // Arrange: không cần chuẩn bị thêm dữ liệu

        // Act & Assert
        assertThrows(IllegalArgumentException.class,
                () -> service.capNhatTrangThai("   ", TrangThaiPhongChieu.HOAT_DONG));

        verify(phongChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("6.5 Phòng không tồn tại")
    void testCapNhatTrangThai_KhongTonTai_NemEntityNotFoundException() throws Exception {
        // Arrange
        giaLapKhongTimThay("P999");

        // Act & Assert
        assertThrows(EntityNotFoundException.class,
                () -> service.capNhatTrangThai("P999", TrangThaiPhongChieu.HOAT_DONG));

        verify(phongChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("6.6 Cả mã và trạng thái đều không hợp lệ: trạng thái được kiểm tra trước")
    void testCapNhatTrangThai_CaHaiKhongHopLe_NemValidationException() {
        // Arrange: không cần chuẩn bị thêm dữ liệu

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.capNhatTrangThai(null, null));

        verify(phongChieuRepository, never()).findById(any());
    }

    // ===================== 7. ngungHoatDong() =====================

    @Test
    @DisplayName("7.1 Ngừng hoạt động phòng tồn tại")
    void testNgungHoatDong_HopLe_DoiTrangThaiVaKhongXoa() throws Exception {
        // Arrange
        PhongChieu phong = taoPhong("P01");
        giaLapTimThay("P01", phong);

        // Act & Assert
        assertDoesNotThrow(() -> service.ngungHoatDong("P01"));

        verify(phong).capNhatTrangThai(TrangThaiPhongChieu.NGUNG_HOAT_DONG);
        verify(phongChieuRepository, times(1)).update("P01", phong);
        verify(phongChieuRepository, never()).deleteById(any());
    }

    @Test
    @DisplayName("7.2 Mã phòng null")
    void testNgungHoatDong_MaNull_NemIllegalArgumentException() throws Exception {
        // Arrange: không cần chuẩn bị thêm dữ liệu

        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> service.ngungHoatDong(null));

        verify(phongChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("7.3 Mã phòng rỗng/khoảng trắng")
    void testNgungHoatDong_MaKhoangTrang_NemIllegalArgumentException() throws Exception {
        // Arrange: không cần chuẩn bị thêm dữ liệu

        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> service.ngungHoatDong("   "));

        verify(phongChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("7.4 Phòng không tồn tại")
    void testNgungHoatDong_KhongTonTai_NemEntityNotFoundException() throws Exception {
        // Arrange
        giaLapKhongTimThay("P999");

        // Act & Assert
        assertThrows(EntityNotFoundException.class, () -> service.ngungHoatDong("P999"));

        verify(phongChieuRepository, never()).update(any(), any());
    }

    // ===================== 8. themGhe() =====================

    private Ghe taoGhe(PhongChieu thuocPhong) {
        Ghe ghe = mock(Ghe.class);
        when(ghe.getPhongChieu()).thenReturn(thuocPhong);
        return ghe;
    }

    @Test
    @DisplayName("8.1 Thêm ghế hợp lệ")
    void testThemGhe_HopLe_ThemVaUpdate() throws Exception {
        // Arrange
        PhongChieu phong = taoPhong("P01");
        giaLapTimThay("P01", phong);
        Ghe ghe = taoGhe(phong);

        // Act & Assert
        assertDoesNotThrow(() -> service.themGhe("P01", ghe));

        verify(phong).themGhe(ghe);
        verify(phongChieuRepository, times(1)).update("P01", phong);
    }

    @Test
    @DisplayName("8.2 Ghế null")
    void testThemGhe_GheNull_NemValidationException() throws Exception {
        // Arrange: không cần chuẩn bị thêm dữ liệu

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.themGhe("P01", null));

        verify(phongChieuRepository, never()).findById(any());
        verify(phongChieuRepository, never()).update(any(), any());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = { "   " })
    @DisplayName("8.3 Mã phòng null/rỗng/khoảng trắng")
    void testThemGhe_MaPhongKhongHopLe_NemIllegalArgumentException(String ma) throws Exception {
        // Arrange
        Ghe ghe = taoGhe(taoPhong("P01"));

        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> service.themGhe(ma, ghe));

        verify(phongChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("8.4 Phòng không tồn tại")
    void testThemGhe_PhongKhongTonTai_NemEntityNotFoundException() throws Exception {
        // Arrange
        giaLapKhongTimThay("P999");
        Ghe ghe = taoGhe(taoPhong("P999"));

        // Act & Assert
        assertThrows(EntityNotFoundException.class, () -> service.themGhe("P999", ghe));

        verify(phongChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("8.5 Ghế chưa gán phòng")
    void testThemGhe_GheChuaGanPhong_NemValidationException() throws Exception {
        // Arrange
        PhongChieu phong = taoPhong("P01");
        giaLapTimThay("P01", phong);
        Ghe ghe = taoGhe(null);

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.themGhe("P01", ghe));

        verify(phong, never()).themGhe(any());
        verify(phongChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("8.6 Ghế thuộc phòng khác")
    void testThemGhe_GheThuocPhongKhac_NemValidationException() throws Exception {
        // Arrange
        PhongChieu phong = taoPhong("P01");
        PhongChieu phongKhac = taoPhong("P02");
        giaLapTimThay("P01", phong);
        Ghe ghe = taoGhe(phongKhac);

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.themGhe("P01", ghe));

        verify(phong, never()).themGhe(any());
        verify(phongChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("8.7 Mã ghế đã tồn tại trong phòng")
    void testThemGhe_MaGheTrung_NemValidationException() throws Exception {
        // Arrange
        PhongChieu phong = taoPhong("P01");
        giaLapTimThay("P01", phong);
        Ghe ghe = taoGhe(phong);
        doThrow(new IllegalArgumentException("Mã ghế A1 đã tồn tại")).when(phong).themGhe(ghe);

        // Act & Assert
        ValidationException ex = assertThrows(ValidationException.class, () -> service.themGhe("P01", ghe));

        assertEquals("Mã ghế A1 đã tồn tại", ex.getMessage());
        verify(phongChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("8.8 Cả ghế và mã phòng không hợp lệ: ghế được kiểm tra trước")
    void testThemGhe_CaHaiKhongHopLe_NemValidationException() {
        // Arrange: không cần chuẩn bị thêm dữ liệu

        // Act & Assert
        assertThrows(ValidationException.class, () -> service.themGhe(null, null));

        verify(phongChieuRepository, never()).findById(any());
    }

    // ===================== 9. layDanhSachGhe() =====================

    @Test
    @DisplayName("9.1 Phòng có nhiều ghế")
    void testLayDanhSachGhe_CoNhieuGhe_TraDuGhe() throws Exception {
        // Arrange
        PhongChieu phong = taoPhong("P01");
        giaLapTimThay("P01", phong);
        Ghe g1 = mock(Ghe.class);
        Ghe g2 = mock(Ghe.class);
        doReturn(List.of(g1, g2)).when(phong).getDanhSachGhe();

        // Act
        List<Ghe> ketQua = service.layDanhSachGhe("P01");

        // Assert
        assertEquals(2, ketQua.size());
        assertTrue(ketQua.contains(g1) && ketQua.contains(g2));
        verify(phongChieuRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("9.2 Phòng chưa có ghế")
    void testLayDanhSachGhe_ChuaCoGhe_TraDanhSachRong() throws Exception {
        // Arrange
        PhongChieu phong = taoPhong("P01");
        giaLapTimThay("P01", phong);
        doReturn(new ArrayList<Ghe>()).when(phong).getDanhSachGhe();

        // Act & Assert
        assertTrue(service.layDanhSachGhe("P01").isEmpty());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = { "   " })
    @DisplayName("9.3 Mã phòng null/rỗng/khoảng trắng")
    void testLayDanhSachGhe_MaKhongHopLe_NemIllegalArgumentException(String ma) {
        // Arrange: không cần chuẩn bị thêm dữ liệu

        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> service.layDanhSachGhe(ma));
    }

    @Test
    @DisplayName("9.4 Phòng không tồn tại")
    void testLayDanhSachGhe_PhongKhongTonTai_NemEntityNotFoundException() {
        // Arrange
        giaLapKhongTimThay("P999");

        // Act & Assert
        assertThrows(EntityNotFoundException.class, () -> service.layDanhSachGhe("P999"));
    }

    @Test
    @DisplayName("9.5 Danh sách kết quả không thể sửa")
    void testLayDanhSachGhe_ThayDoiKetQua_NemUnsupportedOperationException() throws Exception {
        // Arrange
        PhongChieu phong = taoPhong("P01");
        giaLapTimThay("P01", phong);
        doReturn(List.of(mock(Ghe.class))).when(phong).getDanhSachGhe();

        // Act
        List<Ghe> ketQua = service.layDanhSachGhe("P01");

        // Assert
        assertThrows(UnsupportedOperationException.class, () -> ketQua.add(mock(Ghe.class)));
        assertThrows(UnsupportedOperationException.class, ketQua::clear);
    }

    @Test
    @DisplayName("9.6 Kết quả là bản sao độc lập với danh sách nguồn")
    void testLayDanhSachGhe_NguonThayDoiSauKhiGoi_KetQuaKhongDoi() throws Exception {
        // Arrange
        PhongChieu phong = taoPhong("P01");
        giaLapTimThay("P01", phong);
        List<Ghe> nguon = new ArrayList<>(List.of(mock(Ghe.class)));
        doReturn(nguon).when(phong).getDanhSachGhe();

        // Act
        List<Ghe> ketQua = service.layDanhSachGhe("P01");
        nguon.add(mock(Ghe.class));

        // Assert
        assertEquals(1, ketQua.size());
    }

    // ===================== 10. demSoLuongPhongChieu() =====================

    @Test
    @DisplayName("10.1 Repository có 5 phòng")
    void testDemSoLuongPhongChieu_CoNhieuPhong_TraVe5() {
        // Arrange
        when(phongChieuRepository.count()).thenReturn(5L);

        // Act & Assert
        assertEquals(5L, service.demSoLuongPhongChieu());
    }

    @Test
    @DisplayName("10.2 Repository không có phòng")
    void testDemSoLuongPhongChieu_KhongCoPhong_TraVe0() {
        // Arrange
        when(phongChieuRepository.count()).thenReturn(0L);

        // Act & Assert
        assertEquals(0L, service.demSoLuongPhongChieu());
    }

}