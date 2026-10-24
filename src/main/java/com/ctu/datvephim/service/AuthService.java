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
import com.ctu.datvephim.exception.ValidationException;
import com.ctu.datvephim.model.KhachHang;
import com.ctu.datvephim.model.NguoiDung;
import com.ctu.datvephim.model.TrangThaiTaiKhoan;
import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.util.ValidationUtils;

public class AuthService {
	private final IGenericRepository<NguoiDung, String> nguoiDungRepository;
	private static final SecureRandom SECURE_RANDOM = new SecureRandom();
	private static final int SO_VONG_BAM = 210_000;
	private static final int DO_DAI_SALT = 16;
	private static final int DO_DAI_KHOA = 256;
	
	public AuthService(IGenericRepository<NguoiDung, String> nguoiDungRepository) {
		this.nguoiDungRepository = Object.requireNonNull(nguoiDungRepository, "Repository người dùng không được null!");
	}
	
	// 1. Đăng ký tài khoản khách hàng
	public synchronized KhachHang dangKy(String maTaiKhoan, String matKhau, String hoTen, String email, String soDienThoai, LocalDate ngaySinh, String diaChi, String gioiTinh) {
		String maHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maTaiKhoan, "Mã tài khoản");
		String tenHopLe = ValidationUtils.kiemTraChuoiBatBuoc(hoTen, "Họ tên");
		String emailHopLe = kiemTraEmail(email);
		String soDienThoaiHopLe = ValidationUtils.kiemTraChuoiBatBuoc(soDienThoai, "Số điện thoại");
		String diaChiHopLe = ValidationUtils.chuanHoaChuoiTuyChon(diaChi);
		String gioiTinhHopLe = ValidationUtils.chuanHoaChuoiTuyChon(gioiTinh);
		kiemTraMatKhauMoi(matKhau);
		if(ngaySinh != null && ngaySinh.isAfter(LocalDate.now()))
			throw new ValidationException("Ngày sinh không được ở tương lai!");
		if(timNguoiDungTheoEmail(emailHopLe) != null)
			throw new DuplicateKeyException("Email đã được đăng ký!");
		String matKhauHash = taoMatKhauHash(matKhau);
		KhachHang khachHang = new KhachHang(maHopLe, matKhauHash, TrangThaiTaiKhoan.HOAT_DONG, tenHopLe, emailHopLe, soDienThoaiHopLe, ngaySinh, diaChiHopLe, gioiTinhHopLe);
		nguoiDungRepository.save(maHopLe, khachHang);
		return KhachHang;
	}
	
	// 2. Đăng nhập
	public NguoiDung dangNhap(String email, String matKhau) {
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
	
	// 3. Đổi mật khẩu
	public void doiMatKhau(String email, String matKhauCu, String matKhauMoi) {
		String emailHopLe = kiemTraEmail(email);
		if (matKhauCu == null || matKhauCu.isBlank())
			throw new ValidationException("Mật khẩu hiện tại không được để trống!");
		NguoiDung nguoiDung = timNguoiDungTheoEmail(emailHopLe);
		if(nguoiDung == null || !xacThucMatKhau(matKhauCu, nguoiDung.getMatKhauHash()))
			throw new AuthenticationException("Email hoặc mật khẩu hiện tại không đúng!");
		if(!nguoiDung.isTaiKhoanHoatDong())
			throw new AuthenticationException("Tài khoản hiện không thể đổi mật khẩu!");
		kiemTraMatKhauMoi(matKhauMoi);
		if(xacThucMatKhau(matKhauMoi, nguoiDung.getMatKhauHash()))
			throw new ValidationException("Mật khẩu mới phải khác mật khẩu hiện tại!");
		nguoiDung.capNhatMatKhauHash(taoMatKhauHash(matKhauMoi));
	}
	
	// 4. Kiểm tra email đã đăng ký
	public boolean emailDaTonTai(String email) {
		String emailHopLe = kiemTraEmail(email);
		return timNguoiDungTheoEmail(emailHopLe) != null;
	}
	
	// CÁC PHƯƠNG THỨC HỖ TRỢ
	// Tìm người dùng theo email (Dùng findAll vì generic repository chưa có findByEmail)
	private NguoiDung timNguoiDungTheoEmail(String email) {
		List<NguoiDung> danhSach = nguoiDungRepository.findAll();
		for (NguoiDung nguoiDung : danhSach)
			if (nguoiDung != null && nguoiDung.getEmail() != null  && email.equalsIgnoreCase(nguoiDung.getEmail().trim()))
				return nguoiDung;
		return null;
	}
	
	// Kiểm tra và chuẩn hóa email
	private static String kiemTraEmail(String email) {
		String emailHopLe = ValidationUtils.kiemTraChuoiBatBuoc(email, "Email").toLowerCase(Locale.ROOT);
		String mauEmail = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";
		if (!emailHopLe.matches(mauEmail))
			throw new ValidationException("Địa chỉ email không hợp lệ!");
		return emailHopLe;
	}
	
	// Kiểm tra mật khẩu mới
	private static void kiemTraMatKhauMoi(String matKhau) {
		if (matKhau == null || matKhau.isBlank())
			throw new ValidationException("Mật khẩu không được để trống!");
		if (matKhau.length() < 8)
			throw new ValidationException("Mật khẩu phải có ít nhất 8 ký tự!");
	}
	
	// Tạo chuỗi băm có salt riêng cho mỗi mật khẩu
	private static String taoMatKhauHash(String matKhau) {
		byte[] salt = new byte[DO_DAI_SALT];
		SECURE_RANDOM.nextBytes(salt);
		byte[] hash = taoHashPBKDF2(matKhau, salt, SO_VONG_BAM);
		Base64.Encoder encoder = Base64.getEncoder();
		return "pbkdf2-sha256$" + SO_VONG_BAM + "$" + encoder.encodeToString(salt) + "$" + encoder.encodeToString(hash); 
	}
	
	// Xác minh mật khẩu người dùng nhập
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
	
	// Dùng PBKDF2-HMAC-SHA256 để tạo mã băm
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
