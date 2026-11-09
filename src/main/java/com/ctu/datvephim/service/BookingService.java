package com.ctu.datvephim.service;

import java.util.logging.Logger;
import java.util.logging.Level;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import com.ctu.datvephim.concurrent.BackgroundNotificationService;
import com.ctu.datvephim.concurrent.NotificationTask;
import com.ctu.datvephim.concurrent.NotificationType;
import com.ctu.datvephim.exception.BookingNotAllowedException;
import com.ctu.datvephim.exception.DuplicateKeyException;
import com.ctu.datvephim.exception.EntityNotFoundException;
import com.ctu.datvephim.exception.SeatUnavailableException;
import com.ctu.datvephim.model.Ghe;
import com.ctu.datvephim.model.HoaDon;
import com.ctu.datvephim.model.KhachHang;
import com.ctu.datvephim.model.PhongChieu;
import com.ctu.datvephim.model.SuatChieu;
import com.ctu.datvephim.model.TrangThaiHoaDon;
import com.ctu.datvephim.model.TrangThaiPhongChieu;
import com.ctu.datvephim.model.TrangThaiSuatChieu;
import com.ctu.datvephim.model.VeXemPhim;
import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.util.ValidationUtils;

/**
 * Xử lý nghiệp vụ đặt vé, kiểm tra ghế, tra cứu lịch sử và hủy đơn đặt vé xem phim.
 *
 * Dữ liệu được quản lý thông qua các Repository của suất chiếu, vé xem phim và đơn đặt vé.
 * Sau khi đặt vé thành công, dịch vụ gửi một tác vụ thông báo đến hệ thống xử lý nền.
 */
public class BookingService {
	private static final Logger LOGGER = Logger.getLogger(BookingService.class.getName());
    private final IGenericRepository<HoaDon, String> hoaDonRepository;
    private final IGenericRepository<VeXemPhim, String> veRepository;
    private final IGenericRepository<SuatChieu, String> suatChieuRepository;
    private final BackgroundNotificationService notificationService;
    
    /**
     * Khởi tạo BookingService.
     *
     * Tiền điều kiện:
     * - Các Repository và dịch vụ thông báo được truyền vào không được null.
     *
     * Hậu điều kiện:
     * - BookingService được liên kết với ba Repository và dịch vụ thông báo nền.
     *
     * @param hoaDonRepository Repository đơn đặt vé
     * @param veRepository Repository vé xem phim
     * @param suatChieuRepository Repository suất chiếu
     * @param notificationService dịch vụ xử lý thông báo nền
     * @throws NullPointerException nếu một Repository là null
     */
    public BookingService(IGenericRepository<HoaDon, String> hoaDonRepository, IGenericRepository<VeXemPhim, String> veRepository, IGenericRepository<SuatChieu, String> suatChieuRepository, BackgroundNotificationService notificationService) {
        this.hoaDonRepository = Objects.requireNonNull(hoaDonRepository, "Repository đơn đặt vé không được null!");
        this.veRepository = Objects.requireNonNull(veRepository, "Repository vé không được null!");
        this.suatChieuRepository = Objects.requireNonNull(suatChieuRepository, "Repository suất chiếu không được null!");
        this.notificationService = Objects.requireNonNull(notificationService, "Dịch vụ thông báo không được null!");
    }

    /**
     * 1. Tạo đơn đặt vé cho một hoặc nhiều ghế của cùng suất chiếu.
     *
     * Tiền điều kiện:
     * - Khách hàng tồn tại và tài khoản đang hoạt động.
     * - Suất chiếu tồn tại, chưa bắt đầu và có trạng thái SAP_CHIEU.
     * - Phòng chiếu đang hoạt động và phim còn kinh doanh.
     * - Danh sách ghế không null, không rỗng và không chứa mã trùng.
     * - Tất cả ghế thuộc phòng của suất chiếu và còn trống.
     *
     * Hậu điều kiện:
     * - Nếu thành công, tạo một đơn và các vé tương ứng.
     * - Giá từng vé bằng giá suất chiếu cộng phụ phí ghế.
     * - Nếu lưu thất bại trong quá trình lưu vé hoặc đơn, các vé đã lưu trong lần đặt này được yêu cầu xóa khỏi Repository.
     * - Sau khi lưu thành công, gửi yêu cầu thông báo vào dịch vụ xử lý nền.
     * - Lỗi gửi thông báo không làm thay đổi kết quả nghiệp vụ đặt vé đã hoàn thành.
     *
     * @param khachHang khách hàng đặt vé
     * @param maSuatChieu mã suất chiếu
     * @param danhSachMaGhe danh sách mã ghế cần đặt
     * @return đơn đặt vé mới
     * @throws EntityNotFoundException nếu không tìm thấy suất chiếu hoặc ghế
     * @throws BookingNotAllowedException nếu không đủ điều kiện đặt vé
     * @throws SeatUnavailableException nếu có ghế đã được đặt
     * @throws DuplicateKeyException nếu khóa lưu dữ liệu bị trùng
     * @throws IllegalArgumentException nếu danh sách ghế rỗng, mã ghế không hợp lệ hoặc có ghế trùng
     */
    public synchronized HoaDon taoDonDatVe(KhachHang khachHang, String maSuatChieu, List<String> danhSachMaGhe)
            throws EntityNotFoundException, BookingNotAllowedException, SeatUnavailableException, DuplicateKeyException {
        Objects.requireNonNull(khachHang, "Khách hàng không được null!");
        if (!khachHang.isTaiKhoanHoatDong()) 
            throw new BookingNotAllowedException("Tài khoản khách hàng không hoạt động!");       
        if (danhSachMaGhe == null || danhSachMaGhe.isEmpty()) 
            throw new IllegalArgumentException("Danh sách ghế không được rỗng!");    
        
        String maSuatHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maSuatChieu, "Mã suất chiếu");
        SuatChieu suatChieu = suatChieuRepository.findById(maSuatHopLe).orElseThrow(() -> 
        		new EntityNotFoundException("Không tìm thấy suất chiếu: " + maSuatHopLe));
        LocalDateTime thoiDiemDat = LocalDateTime.now();
        if (suatChieu.getThoiGianBatDau() == null || !suatChieu.getThoiGianBatDau().isAfter(thoiDiemDat)) 
            throw new BookingNotAllowedException("Suất chiếu đã bắt đầu hoặc thời gian không hợp lệ!");        
        if (suatChieu.getTrangThai() != TrangThaiSuatChieu.SAP_CHIEU) 
            throw new BookingNotAllowedException("Chỉ được đặt vé cho suất chiếu sắp diễn ra!");
        
        PhongChieu phongChieu = suatChieu.getPhongChieu();
        if (phongChieu == null) 
            throw new BookingNotAllowedException("Suất chiếu chưa có phòng chiếu!");      
        if (phongChieu.getTrangThai() != TrangThaiPhongChieu.HOAT_DONG) 
            throw new BookingNotAllowedException("Phòng chiếu hiện không hoạt động!");       
        if (suatChieu.getPhim() == null || !suatChieu.getPhim().isDangKinhDoanh()) 
            throw new BookingNotAllowedException("Phim không còn được kinh doanh!");
        
        // Kiểm tra danh sách ghế và tránh chọn trùng.
		Set<String> maGheDaChon = new HashSet<>();
		List<Ghe> gheDaChon = new ArrayList<>();
		
		for (String maGhe : danhSachMaGhe) {
		    String maGheHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maGhe, "Mã ghế");
		    if (!maGheDaChon.add(maGheHopLe)) 
		        throw new IllegalArgumentException("Ghế bị chọn trùng: " + maGheHopLe);
		    Ghe ghe = timGheTrongPhong(suatChieu, maGheHopLe);
		    if (ghe == null) 
		        throw new EntityNotFoundException("Không tìm thấy ghế trong phòng chiếu: " + maGheHopLe);
		    if (!phongChieu.equals(ghe.getPhongChieu())) 
		        throw new BookingNotAllowedException("Ghế không thuộc phòng của suất chiếu!");
		    if (!gheConTrong(suatChieu, maGheHopLe)) 
		        throw new SeatUnavailableException("Ghế đã được đặt: " + maGheHopLe);
		    gheDaChon.add(ghe);
		}
		
		// Tạo đơn và các vé trong bộ nhớ trước khi lưu Repository.
		HoaDon hoaDon = new HoaDon(UUID.randomUUID().toString(), thoiDiemDat, khachHang, TrangThaiHoaDon.CHUA_THANH_TOAN);
		List<VeXemPhim> veMoi = new ArrayList<>();
		for (Ghe ghe : gheDaChon) {
		    BigDecimal giaVe = suatChieu.getGiaVe().add(ghe.getPhuPhi());
		    VeXemPhim ve = new VeXemPhim(UUID.randomUUID().toString(), suatChieu, ghe, thoiDiemDat, khachHang, giaVe);
		    hoaDon.themVe(ve);
		    veMoi.add(ve);
		}
		
		// Lưu vé trước, sau đó lưu đơn.
		List<String> maVeDaLuu = new ArrayList<>();
		try {
		    for (VeXemPhim ve : veMoi) {
		        veRepository.save(ve.getMaVe(), ve);
		        maVeDaLuu.add(ve.getMaVe());
		    }
		    hoaDonRepository.save(hoaDon.getMaHoaDon(), hoaDon);
		} catch (DuplicateKeyException e) {
		    xoaCacVeDaLuu(maVeDaLuu);
		    throw e;
		} catch (RuntimeException e) {
		    xoaCacVeDaLuu(maVeDaLuu);
		    throw e;
		}
		// Chỉ gửi thông báo sau khi toàn bộ vé và hóa đơn đã lưu thành công
		guiThongBaoDatVe(hoaDon, khachHang);
		return hoaDon;
    }
    
    /**
     * 
     */
    private void guiThongBaoDatVe(HoaDon hoaDon, KhachHang khachHang) {
	    	try {
	    		String maHoaDon = hoaDon.getMaHoaDon();
	        String noiDung = "Yêu cầu đặt vé của bạn đã được ghi nhận. " + "Mã hóa đơn: " + maHoaDon + ". Trạng thái hiện tại: Chưa thanh toán.";
	        NotificationTask task = new NotificationTask(UUID.randomUUID().toString(), NotificationType.DAT_VE_THANH_CONG, maHoaDon, khachHang.getEmail(), noiDung);
	        notificationService.guiThongBao(task);
	    }catch (InterruptedException e) {
	        // Khôi phục trạng thái interrupted của luồng hiện tại.
	        Thread.currentThread().interrupt();
	        LOGGER.log(Level.WARNING, "Đặt vé đã thành công nhưng luồng bị gián đoạn khi gửi thông báo cho hóa đơn {0}.", hoaDon.getMaHoaDon());
	    }catch (RuntimeException e) {
	        // Ghi nhận lỗi thông báo nhưng không làm đặt vé thất bại.
	        LOGGER.log(Level.WARNING, "Đặt vé đã thành công nhưng không thể tạo hoặc gửi thông báo cho hóa đơn: " + hoaDon.getMaHoaDon(), e);
	    }
    }
    
    /**
     * 2. Kiểm tra ghế còn trống trong một suất chiếu.
     *
     * Tiền điều kiện:
     * - Mã suất chiếu và mã ghế phải hợp lệ.
     * - Suất chiếu và ghế tương ứng phải tồn tại.
     *
     * Hậu điều kiện:
     * - Trả về true nếu chưa có vé đang được đặt cho ghế đó trong suất chiếu.
     * - Trả về false nếu đã có vé đang được đặt.
     *
     * @param maSuatChieu mã suất chiếu
     * @param maGhe mã ghế
     * @return true nếu ghế còn trống, false nếu đã được đặt
     * @throws EntityNotFoundException nếu không tìm thấy suất chiếu hoặc ghế
     * @throws IllegalArgumentException nếu mã đầu vào không hợp lệ
     */
    public boolean kiemTraGheTrong(String maSuatChieu, String maGhe) throws EntityNotFoundException {
        String maSuatHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maSuatChieu, "Mã suất chiếu");
        String maGheHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maGhe, "Mã ghế");
        SuatChieu suatChieu = suatChieuRepository.findById(maSuatHopLe).orElseThrow(() -> new EntityNotFoundException("Không tìm thấy suất chiếu: " + maSuatHopLe));
        if (timGheTrongPhong(suatChieu, maGheHopLe) == null) 
            throw new EntityNotFoundException("Không tìm thấy ghế trong phòng chiếu: " + maGheHopLe);       
        return gheConTrong(suatChieu, maGheHopLe);
    }

    /**
     * 3. Lấy lịch sử các đơn đặt vé của một khách hàng, sắp xếp từ mới nhất đến cũ nhất.
     *
     * Tiền điều kiện:
     * - Mã khách hàng không được null hoặc để trống.
     *
     * Hậu điều kiện:
     * - Trả về các đơn thuộc khách hàng được chỉ định.
     * - Danh sách được sắp xếp giảm dần theo thời điểm tạo đơn.
     *
     * @param maKhachHang mã khách hàng
     * @return danh sách lịch sử đặt vé, có thể rỗng
     * @throws IllegalArgumentException nếu mã khách hàng không hợp lệ
     */
    public List<HoaDon> layLichSuDatVe(String maKhachHang) {
        String maHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maKhachHang, "Mã khách hàng");
        List<? extends HoaDon> hoaDonTimDuoc = hoaDonRepository.findAllBy(
        		hoaDon -> hoaDon.getKhachHang() != null && maHopLe.equals(hoaDon.getKhachHang().getId()));
        List<HoaDon> ketQua = new ArrayList<>(hoaDonTimDuoc);
        ketQua.sort((a, b) -> b.getNgayTao().compareTo(a.getNgayTao()));
        return Collections.unmodifiableList(ketQua);
    }

    /**
     * 4. Lấy chi tiết đơn đặt vé theo mã đơn.
     *
     * Tiền điều kiện:
     * - Mã đơn không được null hoặc để trống.
     *
     * Hậu điều kiện:
     * - Trả về đơn tương ứng nếu tìm thấy.
     * - Không thay đổi dữ liệu đơn đặt vé.
     *
     * @param maDon mã đơn đặt vé
     * @return đơn đặt vé tương ứng
     * @throws EntityNotFoundException nếu không tìm thấy đơn
     * @throws IllegalArgumentException nếu mã đơn không hợp lệ
     */
    public HoaDon layChiTietDon(String maDon) throws EntityNotFoundException {
        String maHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maDon, "Mã đơn đặt vé");
        return hoaDonRepository.findById(maHopLe).orElseThrow(() -> new EntityNotFoundException("Không tìm thấy đơn đặt vé: " + maHopLe));
    }

    /**
     * 5. Hủy đơn chưa thanh toán thuộc về chính khách hàng đặt đơn.
     *
     * Tiền điều kiện:
     * - Khách hàng và đơn đặt vé phải tồn tại.
     * - Đơn phải thuộc khách hàng được yêu cầu hủy.
     * - Đơn đang ở trạng thái CHUA_THANH_TOAN.
     *
     * Hậu điều kiện:
     * - Các vé đang được đặt trong đơn được chuyển sang DA_HUY.
     * - Đơn được chuyển sang trạng thái DA_HUY.
     *
     * @param maDon mã đơn cần hủy
     * @param khachHang khách hàng yêu cầu hủy
     * @throws EntityNotFoundException nếu không tìm thấy đơn hoặc dữ liệu cập nhật không tồn tại
     * @throws BookingNotAllowedException nếu khách hàng không có quyền hoặc đơn không ở trạng thái được phép hủy
     * @throws NullPointerException nếu khách hàng là null
     */
    public synchronized void huyDonDatVe(String maDon, KhachHang khachHang) throws EntityNotFoundException, BookingNotAllowedException {
        Objects.requireNonNull(khachHang, "Khách hàng không được null!");
        HoaDon hoaDon = layChiTietDon(maDon);
        if (!hoaDon.getKhachHang().equals(khachHang)) 
            throw new BookingNotAllowedException("Khách hàng không có quyền hủy đơn này!");       
        if (hoaDon.getTrangThai() != TrangThaiHoaDon.CHUA_THANH_TOAN) 
            throw new BookingNotAllowedException("Chỉ được hủy đơn chưa thanh toán!");
        for (VeXemPhim ve : hoaDon.getDanhSachVe()) 
            if (ve.kiemTraVeDaDat()) {
                ve.huyVe();
                veRepository.update(ve.getMaVe(), ve);
            } 
        hoaDon.capNhatTrangThai(TrangThaiHoaDon.DA_HUY);
        hoaDonRepository.update(hoaDon.getMaHoaDon(), hoaDon);
    }

    // Tìm ghế trong danh sách ghế vật lý của phòng thuộc suất chiếu.
    private Ghe timGheTrongPhong(SuatChieu suatChieu, String maGhe) {
        if (suatChieu.getPhongChieu() == null)
            return null;
        for (Ghe ghe : suatChieu.getPhongChieu().getDanhSachGhe()) 
            if (maGhe.equals(ghe.getMaGhe())) 
                return ghe;
        return null;
    }

    // Kiểm tra ghế chưa có vé đang được đặt trong suất chiếu.
    private boolean gheConTrong(SuatChieu suatChieu, String maGhe) {
        String maSuatChieu = suatChieu.getMaSuatChieu();
        List<? extends VeXemPhim> veTrung = veRepository.findAllBy(
        		ve -> ve.kiemTraVeDaDat() && maSuatChieu.equals(ve.getSuatChieu().getMaSuatChieu()) && maGhe.equals(ve.getGhe().getMaGhe()));
        return veTrung.isEmpty();
    }

    // Xóa các vé đã lưu trong lần đặt vé đang bị thất bại.
    private void xoaCacVeDaLuu(List<String> danhSachMaVe) {
        for (String maVe : danhSachMaVe) 
            veRepository.deleteById(maVe);
    }
}
