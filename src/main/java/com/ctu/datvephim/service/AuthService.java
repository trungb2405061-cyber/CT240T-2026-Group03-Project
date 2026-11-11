package com.ctu.datvephim.service;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

import com.ctu.datvephim.exception.AuthenticationException;
import com.ctu.datvephim.exception.DuplicateKeyException;
import com.ctu.datvephim.exception.EntityNotFoundException;
import com.ctu.datvephim.exception.ValidationException;
import com.ctu.datvephim.model.KhachHang;
import com.ctu.datvephim.model.NguoiDung;
import com.ctu.datvephim.model.QuanLy;
import com.ctu.datvephim.model.TrangThaiTaiKhoan;
import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.util.ValidationUtils;

/**
 * Xử lý nghiệp vụ xác thực tài khoản người dùng.

 * Lớp cung cấp các chức năng đăng ký khách hàng, đăng nhập, đổi mật khẩu và kiểm tra email đã được đăng ký hay chưa.
 * 
 * Thông tin người dùng được truy xuất và lưu trữ thông qua IGenericRepository.
 * Mật khẩu được băm bằng PBKDF2-HMAC-SHA256 trước khi lưu vào thuộc tính matKhauHash; mật khẩu gốc không được lưu vào Repository.
 * 
 * Các phương thức đăng ký và cập nhật có sử dụng synchronized để phối hợp các lời gọi đi qua cùng một đối tượng AuthService. 
 */
public class AuthService {
	private final IGenericRepository<NguoiDung, String> nguoiDungRepository;
	private static final SecureRandom SECURE_RANDOM = new SecureRandom();
	private static final int SO_VONG_BAM = 210_000;
	private static final int DO_DAI_SALT = 16;
	private static final int DO_DAI_KHOA = 256;
	
	/**
	 * Khởi tạo dịch vụ xác thực.
	 * 
	 * Tiền điều kiện:
	 * - Repository người dùng phải khác null.
	 * 
	 * Hậu điều kiện:
	 * - Đối tượng AuthService được tạo và tham chiếu đến Repository người dùng được cung cấp.
	 * 
	 * @param nguoiDungRepository Repository quản lý người dùng
	 * @throws NullPointerException nếu Repository là null
	 */
	public AuthService(IGenericRepository<NguoiDung, String> nguoiDungRepository) {
		this.nguoiDungRepository = Objects.requireNonNull(nguoiDungRepository, "Repository người dùng không được null!");
	}
	
	/**
     * 1. Đăng ký tài khoản khách hàng mới.
     *
     * Tiền điều kiện:
     * - Mã tài khoản, họ tên, email và số điện thoại hợp lệ.
     * - Mật khẩu có ít nhất 8 ký tự.
     * - Mã tài khoản và email chưa được sử dụng.
     * - Số điện thoại là số Việt Nam gồm 10 chữ số, bắt đầu bằng 0, hoặc có mã quốc gia +84 theo quy tắc của hệ thống.
     * - Ngày sinh nếu có không được ở tương lai.
     *
     * Hậu điều kiện:
     * - Nếu thành công, khách hàng được lưu vào Repository.
     * - Tài khoản mới có trạng thái HOAT_DONG.
     * - Email được chuẩn hóa thành chữ thường.
     * - Số điện thoại được chuẩn hóa về dạng bắt đầu bằng 0.
     * - Mật khẩu chỉ được lưu dưới dạng chuỗi băm.
     *
     * @param maTaiKhoan mã định danh tài khoản
     * @param matKhau mật khẩu ban đầu
     * @param hoTen họ tên khách hàng
     * @param email địa chỉ email
     * @param soDienThoai số điện thoại Việt Nam
     * @param ngaySinh ngày sinh khách hàng, có thể null
     * @param diaChi địa chỉ khách hàng, có thể null
     * @param gioiTinh giới tính khách hàng, có thể null
     * @return khách hàng vừa đăng ký
     * @throws DuplicateKeyException nếu mã tài khoản hoặc email bị trùng
     * @throws ValidationException nếu email, số điện thoại, mật khẩu hoặc ngày sinh không hợp lệ
     * @throws IllegalArgumentException nếu dữ liệu chuỗi bắt buộc bị null hoặc để trống
     */
	public synchronized KhachHang dangKy(String maTaiKhoan, String matKhau, String hoTen, String email, String soDienThoai, 
			LocalDate ngaySinh, String diaChi, String gioiTinh) throws DuplicateKeyException, ValidationException {
		String maHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maTaiKhoan, "Mã tài khoản");
		String tenHopLe = ValidationUtils.kiemTraChuoiBatBuoc(hoTen, "Họ tên");
		String emailHopLe = kiemTraEmail(email);
		String soDienThoaiHopLe = kiemTraSoDienThoai(soDienThoai);
		String diaChiHopLe = ValidationUtils.chuanHoaChuoiTuyChon(diaChi);
		String gioiTinhHopLe = ValidationUtils.chuanHoaChuoiTuyChon(gioiTinh);
		kiemTraMatKhauMoi(matKhau);
        kiemTraNgaySinh(ngaySinh);
        kiemTraMaVaEmailChuaTonTai(maHopLe, emailHopLe);
		// Chỉ băm mật khẩu sau khi toàn bộ dữ liệu đã hợp lệ và không bị trùng.
		String matKhauHash = taoMatKhauHash(matKhau);
		KhachHang khachHang = new KhachHang(maHopLe, matKhauHash, TrangThaiTaiKhoan.HOAT_DONG, tenHopLe, emailHopLe, 
				soDienThoaiHopLe, ngaySinh, diaChiHopLe, gioiTinhHopLe);
		nguoiDungRepository.save(maHopLe, khachHang);
		return khachHang;
	}
	
	/**
     * 2. Tạo tài khoản người quản lý mới.
     *
     * Phương thức dùng để khởi tạo tài khoản quản lý bởi quy trình nội bộ hoặc bởi chức năng quản trị đã được bảo vệ ở tầng gọi.
     * Không được công khai phương thức này thành API đăng ký quản lý cho mọi người.
     *
     * Tiền điều kiện:
     * - Mã tài khoản, họ tên, email và số điện thoại hợp lệ.
     * - Mật khẩu có ít nhất 8 ký tự.
     * - Mã tài khoản và email chưa được sử dụng.
     * - Số điện thoại đúng định dạng Việt Nam được hệ thống chấp nhận.
     * - Ngày sinh nếu có không được ở tương lai.
     *
     * Hậu điều kiện:
     * - Nếu thành công, một đối tượng QuanLy được lưu vào Repository.
     * - Tài khoản quản lý mới có trạng thái HOAT_DONG.
     * - Email và số điện thoại được chuẩn hóa trước khi lưu.
     * - Mật khẩu chỉ được lưu dưới dạng chuỗi băm.
     *
     * @param maTaiKhoan mã định danh tài khoản quản lý
     * @param matKhau mật khẩu ban đầu
     * @param hoTen họ tên người quản lý
     * @param email địa chỉ email
     * @param soDienThoai số điện thoại Việt Nam
     * @param ngaySinh ngày sinh người quản lý, có thể null
     * @param diaChi địa chỉ người quản lý, có thể null
     * @param gioiTinh giới tính người quản lý, có thể null
     * @return người quản lý vừa được tạo
     * @throws DuplicateKeyException nếu mã tài khoản hoặc email bị trùng
     * @throws ValidationException nếu email, số điện thoại, mật khẩu hoặc ngày sinh không hợp lệ
     * @throws IllegalArgumentException nếu dữ liệu chuỗi bắt buộc bị null hoặc để trống
     */
    public synchronized QuanLy taoQuanLy(String maTaiKhoan, String matKhau, String hoTen, String email,
            String soDienThoai, LocalDate ngaySinh, String diaChi, String gioiTinh) throws DuplicateKeyException, ValidationException {
        String maHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maTaiKhoan, "Mã tài khoản");
        String tenHopLe = ValidationUtils.kiemTraChuoiBatBuoc(hoTen, "Họ tên");
        String emailHopLe = kiemTraEmail(email);
        String soDienThoaiHopLe = kiemTraSoDienThoai(soDienThoai);
        String diaChiHopLe = ValidationUtils.chuanHoaChuoiTuyChon(diaChi);
        String gioiTinhHopLe = ValidationUtils.chuanHoaChuoiTuyChon(gioiTinh);
        kiemTraMatKhauMoi(matKhau);
        kiemTraNgaySinh(ngaySinh);
        kiemTraMaVaEmailChuaTonTai(maHopLe, emailHopLe);

        // Tạo hash sau khi kiểm tra xong toàn bộ dữ liệu đầu vào.
        String matKhauHash = taoMatKhauHash(matKhau);
        QuanLy quanLy = new QuanLy(maHopLe, matKhauHash, TrangThaiTaiKhoan.HOAT_DONG, tenHopLe, emailHopLe, soDienThoaiHopLe, ngaySinh, diaChiHopLe, gioiTinhHopLe);

        nguoiDungRepository.save(maHopLe, quanLy);
        return quanLy;
    }
	
	/**
	 * 3. Xác thực thông tin đăng nhập của người dùng.
	 * 
	 * Tiền điều kiện:
	 * - Email phải có định dạng hợp lệ.
	 * - Mật khẩu không được null hoặc để trống.
	 * 
	 * Hậu điều kiện:
	 * - Nếu xác thực thành công, trả về đối tượng NguoiDung tương ứng.
	 * - Phương thức không thay đổi thông tin tài khoản.
	 * - Tài khoản TAM_KHOA hoặc NGUNG_HOAT_DONG không được đăng nhập.
	 * 
	 * @param email email dùng để đăng nhập
	 * @param matKhau mật khẩu người dùng cung cấp
	 * @return người dùng đã xác thực thành công
	 * @throws ValidationException nếu email hoặc mật khẩu không hợp lệ 
	 * @throws AuthenticationException nếu thông tin đăng nhập không đúng hoặc tài khoản không hoạt động
	 * @throws IllegalArgumentException nếu email null hoặc để trống
	 */
	public NguoiDung dangNhap(String email, String matKhau) throws ValidationException, AuthenticationException {
		String emailHopLe = kiemTraEmail(email);
		if (matKhau == null || matKhau.isBlank()) 
			throw new ValidationException("Mật khẩu không được để trống!");
		
		NguoiDung nguoiDung = timNguoiDungTheoEmail(emailHopLe);
		// Dùng cùng thông báo khi email hoặc mật khẩu không đúng
		if(nguoiDung == null || !xacThucMatKhau(matKhau, nguoiDung.getMatKhauHash()))
			throw new AuthenticationException("Email hoặc mật khẩu không đúng!");
		if(!nguoiDung.isTaiKhoanHoatDong())
			throw new AuthenticationException("Tài khoản hiện không thể đăng nhập!");
		return nguoiDung;
	}
	
	/**
     * 4. Đổi mật khẩu cho tài khoản hiện có.
     *
     * Tiền điều kiện:
     * - Email phải có định dạng hợp lệ và thuộc tài khoản cần đổi mật khẩu.
     * - Mật khẩu hiện tại phải chính xác.
     * - Tài khoản phải đang hoạt động.
     * - Mật khẩu mới có ít nhất 8 ký tự và khác mật khẩu hiện tại.
     *
     * Hậu điều kiện:
     * - Nếu thành công, mật khẩu mới được băm và cập nhật vào Repository theo mã người dùng.
     * - Mật khẩu gốc không được lưu vào đối tượng hoặc Repository.
     * - Nếu Repository không cập nhật được, giá trị hash cũ được khôi phục trên đối tượng trong phạm vi có thể và ngoại lệ được ném lại.
     *
     * @param email email của tài khoản cần đổi mật khẩu
     * @param matKhauCu mật khẩu hiện tại
     * @param matKhauMoi mật khẩu mới
     * @throws ValidationException nếu dữ liệu đầu vào không hợp lệ hoặc mật khẩu mới trùng mật khẩu hiện tại
     * @throws AuthenticationException nếu không xác thực được tài khoản hoặc tài khoản không hoạt động
     * @throws EntityNotFoundException nếu tài khoản không còn tồn tại khi cập nhật Repository
     * @throws IllegalArgumentException nếu email null hoặc để trống
     */
    public synchronized void doiMatKhau(String email, String matKhauCu, String matKhauMoi) throws ValidationException, AuthenticationException, EntityNotFoundException {
        String emailHopLe = kiemTraEmail(email);
        if (matKhauCu == null || matKhauCu.isBlank()) 
            throw new ValidationException("Mật khẩu hiện tại không được để trống!");        
        
        NguoiDung nguoiDung = timNguoiDungTheoEmail(emailHopLe);
        if (nguoiDung == null || !xacThucMatKhau(matKhauCu, nguoiDung.getMatKhauHash())) 
            throw new AuthenticationException("Email hoặc mật khẩu hiện tại không đúng!");       
        if (!nguoiDung.isTaiKhoanHoatDong()) 
            throw new AuthenticationException("Tài khoản hiện không thể đổi mật khẩu!");
        
        kiemTraMatKhauMoi(matKhauMoi);
        if (xacThucMatKhau(matKhauMoi, nguoiDung.getMatKhauHash())) 
            throw new ValidationException("Mật khẩu mới phải khác mật khẩu hiện tại!");
        
        String hashCu = nguoiDung.getMatKhauHash();
        String hashMoi = taoMatKhauHash(matKhauMoi);
        nguoiDung.capNhatMatKhauHash(hashMoi);
        try {
            nguoiDungRepository.update(nguoiDung.getId(), nguoiDung);
        } catch (EntityNotFoundException | RuntimeException loiGoc) {
            // Khôi phục hash cũ nếu thao tác lưu hash mới thất bại.
            try {
                nguoiDung.capNhatMatKhauHash(hashCu);
            } catch (RuntimeException loiHoanTac) {
                loiGoc.addSuppressed(loiHoanTac);
            }
            throw loiGoc;
        }
    }
    
    /**
     * 5. Cập nhật thông tin cá nhân của một tài khoản.
     *
     * Phương thức chỉ cập nhật thông tin hồ sơ; không cho phép thay đổi mã tài khoản, trạng thái tài khoản hoặc mật khẩu.
     *
     * Tiền điều kiện:
     * - Mã tài khoản phải tồn tại.
     * - Họ tên, email và số điện thoại phải hợp lệ.
     * - Email mới không được thuộc về tài khoản khác.
     * - Số điện thoại phải đúng định dạng Việt Nam được hệ thống chấp nhận.
     * - Ngày sinh nếu có không được ở tương lai.
     *
     * Hậu điều kiện:
     * - Nếu thành công, thông tin cá nhân được cập nhật trong Repository.
     * - Email được chuẩn hóa thành chữ thường.
     * - Số điện thoại được chuẩn hóa về dạng bắt đầu bằng 0.
     * - Mã tài khoản, trạng thái và hash mật khẩu không thay đổi.
     * - Nếu cập nhật Repository thất bại, các thông tin cũ được khôi phục trên đối tượng
     *   trong phạm vi có thể và ngoại lệ được ném lại.
     *
     * @param maTaiKhoan mã tài khoản cần cập nhật, thường lấy từ phiên đăng nhập đã xác thực
     * @param hoTen họ tên mới
     * @param email email mới
     * @param soDienThoai số điện thoại mới
     * @param ngaySinh ngày sinh mới, có thể null
     * @param diaChi địa chỉ mới, có thể null
     * @param gioiTinh giới tính mới, có thể null
     * @return người dùng sau khi cập nhật
     * @throws EntityNotFoundException nếu không tìm thấy tài khoản
     * @throws DuplicateKeyException nếu email mới đã thuộc về tài khoản khác
     * @throws ValidationException nếu email, số điện thoại hoặc ngày sinh không hợp lệ
     * @throws IllegalArgumentException nếu dữ liệu chuỗi bắt buộc bị null hoặc để trống
     */
    public synchronized NguoiDung capNhatThongTinCaNhan(String maTaiKhoan, String hoTen, String email,
            String soDienThoai, LocalDate ngaySinh, String diaChi, String gioiTinh) throws EntityNotFoundException, DuplicateKeyException, ValidationException {
        String maHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maTaiKhoan, "Mã tài khoản");
        NguoiDung nguoiDung = nguoiDungRepository.findById(maHopLe).orElseThrow(() -> new EntityNotFoundException("Không tìm thấy tài khoản: " + maHopLe));
        // Kiểm tra và chuẩn hóa toàn bộ dữ liệu trước khi thay đổi đối tượng.
        String tenHopLe = ValidationUtils.kiemTraChuoiBatBuoc(hoTen, "Họ tên");
        String emailHopLe = kiemTraEmail(email);
        String soDienThoaiHopLe = kiemTraSoDienThoai(soDienThoai);
        String diaChiHopLe = ValidationUtils.chuanHoaChuoiTuyChon(diaChi);
        String gioiTinhHopLe = ValidationUtils.chuanHoaChuoiTuyChon(gioiTinh);
        kiemTraNgaySinh(ngaySinh);
        NguoiDung nguoiDungTheoEmail = timNguoiDungTheoEmail(emailHopLe);
        if (nguoiDungTheoEmail != null && !maHopLe.equals(nguoiDungTheoEmail.getId())) 
            throw new DuplicateKeyException("Email đã được tài khoản khác sử dụng!");        
        // Lưu lại dữ liệu cũ để có thể hoàn tác nếu Repository cập nhật thất bại.
        String tenCu = nguoiDung.getHoTen();
        String emailCu = nguoiDung.getEmail();
        String soDienThoaiCu = nguoiDung.getSoDienThoai();
        LocalDate ngaySinhCu = nguoiDung.getNgaySinh();
        String diaChiCu = nguoiDung.getDiaChi();
        String gioiTinhCu = nguoiDung.getGioiTinh();
        
        nguoiDung.setHoTen(tenHopLe);
        nguoiDung.setEmail(emailHopLe);
        nguoiDung.setSoDienThoai(soDienThoaiHopLe);
        nguoiDung.setNgaySinh(ngaySinh);
        nguoiDung.setDiaChi(diaChiHopLe);
        nguoiDung.setGioiTinh(gioiTinhHopLe);
        try {
            nguoiDungRepository.update(maHopLe, nguoiDung);
        } catch (EntityNotFoundException | RuntimeException loiGoc) {
            try {
                nguoiDung.setHoTen(tenCu);
                nguoiDung.setEmail(emailCu);
                nguoiDung.setSoDienThoai(soDienThoaiCu);
                nguoiDung.setNgaySinh(ngaySinhCu);
                nguoiDung.setDiaChi(diaChiCu);
                nguoiDung.setGioiTinh(gioiTinhCu);
            } catch (RuntimeException loiHoanTac) {
                loiGoc.addSuppressed(loiHoanTac);
            }
            throw loiGoc;
        }
        return nguoiDung;
    }
	
    /**
     * 6. Kiểm tra email đã được đăng ký hay chưa.
     *
     * Tiền điều kiện:
     * - Email phải khác null, không để trống và có định dạng hợp lệ.
     *
     * Hậu điều kiện:
     * - Trả về true nếu tìm thấy người dùng có email tương ứng; ngược lại trả về false.
     * - Việc so sánh email không phân biệt chữ hoa và chữ thường.
     *
     * @param email email cần kiểm tra
     * @return true nếu email đã được sử dụng, false nếu chưa
     * @throws ValidationException nếu email sai định dạng
     * @throws IllegalArgumentException nếu email null hoặc để trống
     */
    public boolean emailDaTonTai(String email) throws ValidationException {
        String emailHopLe = kiemTraEmail(email);
        return timNguoiDungTheoEmail(emailHopLe) != null;
    }
	
	// ==================== CÁC PHƯƠNG THỨC HỖ TRỢ ====================

    /**
     * Kiểm tra mã tài khoản và email chưa được sử dụng.
     *
     * Tiền điều kiện:
     * - Mã tài khoản và email đã được chuẩn hóa, không null và không rỗng.
     *
     * Hậu điều kiện:
     * - Không thay đổi Repository nếu cả hai giá trị chưa tồn tại.
     *
     * @param maTaiKhoan mã tài khoản cần kiểm tra
     * @param email email đã chuẩn hóa cần kiểm tra
     * @throws DuplicateKeyException nếu mã tài khoản hoặc email đã tồn tại
     */
    private void kiemTraMaVaEmailChuaTonTai(String maTaiKhoan, String email) throws DuplicateKeyException {
        if (nguoiDungRepository.existsById(maTaiKhoan)) 
            throw new DuplicateKeyException("Mã tài khoản đã tồn tại: " + maTaiKhoan);
        if (timNguoiDungTheoEmail(email) != null) 
            throw new DuplicateKeyException("Email đã được đăng ký!");      
    }
    
    /**
     * Tìm người dùng theo email, không phân biệt chữ hoa và chữ thường.
     *
     * Tiền điều kiện:
     * - Email đầu vào đã được kiểm tra và chuẩn hóa.
     *
     * Hậu điều kiện:
     * - Trả về người dùng đầu tiên có email tương ứng hoặc null nếu không tìm thấy.
     *
     * @param email email đã được chuẩn hóa
     * @return người dùng tìm thấy hoặc null nếu không tìm thấy
     */
    private NguoiDung timNguoiDungTheoEmail(String email) {
        List<? extends NguoiDung> ketQua = nguoiDungRepository.findAllBy(nguoiDung -> nguoiDung.getEmail() != null && email.equalsIgnoreCase(nguoiDung.getEmail().trim()));
        if (ketQua.isEmpty()) 
            return null;
        return ketQua.get(0);
    }
	
    /**
     * Kiểm tra định dạng và chuẩn hóa email thành chữ thường.
     *
     * Tiền điều kiện:
     * - Email phải khác null và không được để trống.
     *
     * Hậu điều kiện:
     * - Trả về email đã loại bỏ khoảng trắng ở hai đầu và chuyển thành chữ thường.
     *
     * @param email email đầu vào
     * @return email đã được chuẩn hóa
     * @throws ValidationException nếu email sai định dạng
     * @throws IllegalArgumentException nếu email null hoặc để trống
     */
    private static String kiemTraEmail(String email) throws ValidationException {
        String emailHopLe = ValidationUtils.kiemTraChuoiBatBuoc(email, "Email").toLowerCase(Locale.ROOT);
        String mauEmail = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";
        if (!emailHopLe.matches(mauEmail)) 
            throw new ValidationException("Địa chỉ email không hợp lệ!");       
        return emailHopLe;
    }
    
    /**
     * Kiểm tra và chuẩn hóa số điện thoại Việt Nam.
     *
     * Quy ước của hệ thống:
     * - Chấp nhận số gồm 10 chữ số, bắt đầu bằng 0.
     * - Chấp nhận mã quốc gia +84 theo sau bởi 9 chữ số.
     * - Cho phép có khoảng trắng giữa các nhóm số; khoảng trắng sẽ được loại bỏ.
     * - Số có mã +84 được chuyển về dạng bắt đầu bằng 0 trước khi lưu.
     *
     * Tiền điều kiện:
     * - Số điện thoại phải khác null và không được để trống.
     *
     * Hậu điều kiện:
     * - Trả về số điện thoại chỉ gồm chữ số và bắt đầu bằng 0.
     *
     * @param soDienThoai số điện thoại đầu vào
     * @return số điện thoại đã chuẩn hóa
     * @throws ValidationException nếu số điện thoại không đúng định dạng được chấp nhận
     * @throws IllegalArgumentException nếu số điện thoại null hoặc để trống
     */
    private static String kiemTraSoDienThoai(String soDienThoai) throws ValidationException {
        String soHopLe = ValidationUtils.kiemTraChuoiBatBuoc(soDienThoai, "Số điện thoại").replaceAll("\\s+", "");
        if (soHopLe.startsWith("+84")) {
            String phanConLai = soHopLe.substring(3);
            if (!phanConLai.matches("[0-9]{9}")) 
                throw new ValidationException("Số điện thoại phải có mã +84 theo sau bởi 9 chữ số!");           
            return "0" + phanConLai;
        }
        if (!soHopLe.matches("0[0-9]{9}")) 
            throw new ValidationException("Số điện thoại phải gồm 10 chữ số và bắt đầu bằng 0, hoặc dùng mã +84!");        
        return soHopLe;
    }
    
    /**
     * Kiểm tra ngày sinh không nằm trong tương lai.
     *
     * @param ngaySinh ngày sinh cần kiểm tra, có thể null
     * @throws ValidationException nếu ngày sinh lớn hơn ngày hiện tại
     */
    private static void kiemTraNgaySinh(LocalDate ngaySinh) throws ValidationException {
        if (ngaySinh != null && ngaySinh.isAfter(LocalDate.now())) 
            throw new ValidationException("Ngày sinh không được ở tương lai!");       
    }

	
    /**
     * Kiểm tra mật khẩu theo chính sách hiện tại.
     *
     * Tiền điều kiện:
     * - Mật khẩu đầu vào có thể nhận mọi giá trị.
     *
     * Hậu điều kiện:
     * - Không thay đổi dữ liệu; kết thúc bình thường nếu mật khẩu có ít nhất 8 ký tự.
     *
     * @param matKhau mật khẩu cần kiểm tra
     * @throws ValidationException nếu mật khẩu null, để trống hoặc ngắn hơn 8 ký tự
     */
    private static void kiemTraMatKhauMoi(String matKhau) throws ValidationException {
        if (matKhau == null || matKhau.isBlank()) 
            throw new ValidationException("Mật khẩu không được để trống!");
        if (matKhau.length() < 8) 
            throw new ValidationException("Mật khẩu phải có ít nhất 8 ký tự!");
    }
	
    /**
     * Tạo chuỗi băm mật khẩu có salt ngẫu nhiên.
     *
     * Chuỗi trả về chứa thuật toán, số vòng lặp, salt và kết quả băm được mã hóa Base64.
     * Mỗi lần tạo hash sử dụng một salt mới.
     *
     * @param matKhau mật khẩu gốc đã được kiểm tra
     * @return chuỗi chứa thông tin cần thiết để xác thực mật khẩu
     */
    private static String taoMatKhauHash(String matKhau) {
        byte[] salt = new byte[DO_DAI_SALT];
        SECURE_RANDOM.nextBytes(salt);
        byte[] hash = taoHashPBKDF2(matKhau, salt, SO_VONG_BAM);
        Base64.Encoder encoder = Base64.getEncoder();
        return "pbkdf2-sha256$" + SO_VONG_BAM + "$" + encoder.encodeToString(salt) + "$" + encoder.encodeToString(hash);
    }
	
	/**
	 * Xác minh mật khẩu gốc với chuỗi băm đã lưu.
	 * 
	 * @param matKhau mật khẩu cần xác minh
	 * @param matKhauHash chuỗi băm được lưu trong tài khoản
	 * @return true nếu mật khẩu khớp, false nếu không khớp hoặc chuỗi băm không hợp lệ
	 */
	private static boolean xacThucMatKhau(String matKhau, String matKhauHash) {
		if (matKhau == null || matKhauHash == null)
			return false;
		try {
			String[] phan = matKhauHash.split("\\$", -1);
			if (phan.length != 4 || !"pbkdf2-sha256".equals(phan[0]))
				return false;
			int soVong = Integer.parseInt(phan[1]);
			if (soVong < 1 || soVong > 1_000_000)
				return false;
			Base64.Decoder decoder = Base64.getDecoder();
            byte[] salt = decoder.decode(phan[2]);
            byte[] hashDaLuu = decoder.decode(phan[3]);
            byte[] hashNhap = taoHashPBKDF2(matKhau, salt, soVong);
            return MessageDigest.isEqual(hashDaLuu, hashNhap);
		} catch(IllegalArgumentException e) {
			return false;
		}
	}
	
	/**
	 * Tạo mã băm bằng thuật toán PBKDF2-HMAC-SHA256.
	 * Sau khi xử lý, vùng nhớ chứa bản sao ký tự mật khẩu được xóa trong khối finally.
	 * 
	 * @param matKhau mật khẩu cần băm
	 * @param salt giá trị ngẫu nhiên dùng để tạo mã băm
	 * @param soVong số vòng lặp băm
	 * @return mảng byte chứa kết quả băm
	 * @throws IllegalStateException nếu thuật toán băm không khả dụng
	 */
	private static byte[] taoHashPBKDF2(String matKhau, byte[] salt, int soVong) {
		char[] matKhauChars = matKhau.toCharArray();
		PBEKeySpec keySpec = new PBEKeySpec(matKhauChars, salt, soVong, DO_DAI_KHOA);
		try {
			SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
			return factory.generateSecret(keySpec).getEncoded();
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException("Không thể xử lý mã băm mật khẩu!", e);
		} finally {
			keySpec.clearPassword();
            Arrays.fill(matKhauChars, '\0');
		}
	}
}
