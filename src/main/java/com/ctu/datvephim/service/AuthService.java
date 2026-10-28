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

/**
 * Xử lý nghiệp vụ xác thực tài khoản người dùng.

 * Lớp cung cấp các chức năng đăng ký khách hàng, đăng nhập, đổi mật khẩu và kiểm tra email đã được đăng ký hay chưa.
 * 
 * Thông tin người dùng được truy xuất và lưu trữ thông qua IGenericRepository.
 * Mật khẩu được băm bằng PBKDF2-HMAC-SHA256 trước khi lưu vào thuộc tính matKhauHash.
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
	 * 1. Đăng ký tài khoản khách hàng mới
	 * 
	 * Tiền điều kiện:
	 * - Mã tài khoản, họ tên, email và số điện thoại hợp lệ
	 * - Mật khẩu có ít nhất 8 ký tự.
	 * - Email chưa được sử dụng.
	 * - Ngày sinh (nếu có) không được ở tương lai.
	 * 
	 * Hậu điều kiện:
	 * - Nếu thành công, khách hàng được lưu vào Repository.
	 * - Tài khoản mới có trạng thái HOAT_DONG.
	 * - Mật khẩu được lưu dưới dạng chuỗi băm.
	 * 
	 * @param maTaiKhoan mã định danh tài khoản
	 * @param matKhau mật khẩu ban đầu
	 * @param hoTen họ tên khách hàng
	 * @param email địa chỉ email
	 * @param soDienThoai số điện thoại
	 * @param ngaySinh ngày sinh khách hàng
	 * @param diaChi địa chỉ khách hàng
	 * @param gioiTinh giới tính khách hàng
	 * @return khách hàng vừa đăng ký
	 * @throws DuplicateKeyException nếu mã tài khoản hoặc email bị trùng
	 * @throws ValidationException nếu dữ liệu không hợp lệ
	 */
	public synchronized KhachHang dangKy(String maTaiKhoan, String matKhau, String hoTen, String email, String soDienThoai, 
			LocalDate ngaySinh, String diaChi, String gioiTinh) throws DuplicateKeyException, ValidationException {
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
		KhachHang khachHang = new KhachHang(maHopLe, matKhauHash, TrangThaiTaiKhoan.HOAT_DONG, tenHopLe, emailHopLe, 
				soDienThoaiHopLe, ngaySinh, diaChiHopLe, gioiTinhHopLe);
		nguoiDungRepository.save(maHopLe, khachHang);
		return khachHang;
	}
	
	/**
	 * 2. Xác thực thông tin đăng nhập của người dùng.
	 * 
	 * Tiền điều kiện:
	 * - Email phải có định dạng hợp lệ.
	 * - Mật khẩu không được null hoặc để trống.
	 * 
	 * Hậu điều kiện:
	 * - Nếu xác thực thành công, trả về đối tượng NguoiDung tương ứng.
	 * - Phương thức không thay đổi thông tin tài khoản.
	 * 
	 * @param email email dùng để đăng nhập
	 * @param matKhau mật khẩu người dùng cung cấp
	 * @return người dùng đã xác thực thành công
	 * @throws ValidationException nếu email hoặc mật khẩu không hợp lệ 
	 * @throws AuthenticationException nếu thông tin đăng nhập không đúng hoặc tài khoản không hoạt động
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
	 * 3. Đổi mật khẩu cho tài khoản hiện có.
	 * 
	 * Tiền điều kiện:
	 * - Email phải có định dạng hợp lệ và thuộc tài khoản cần đổi mật khẩu.
	 * - Mật khẩu hiện tại phải chính xác.
	 * - Tài khoản phải đang hoạt động.
	 * - Mật khẩu mới phải có ít nhất 8 ký tự và khác mật khẩu hiện tại.
	 * 
	 * Hậu điều kiện:
	 * - Nếu thành công, thuộc tính matKhauHash của người dùng được cập nhật bằng chuỗi băm của mật khẩu mới.
	 * 
	 * @param email email của tài khoản cần đổi mật khẩu
	 * @param matKhauCu mật khẩu hiện tại
	 * @param matKhauMoi mật khẩu mới
	 * @throws ValidationException nếu dữ liệu đầu vào không hợp lệ hoặc mật khẩu mới trùng mật khẩu hiện tại
	 * @throws AuthenticationException nếu không xác thực được tài khoản hoặc tài khoản không hoạt động
	 */
	public void doiMatKhau(String email, String matKhauCu, String matKhauMoi) throws ValidationException, AuthenticationException {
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
	
	/**
	 * 4. Kiểm tra email đã được đăng ký hay chưa.
	 * 
	 * Tiền điều kiện:
	 * - Email phải khác null, không để trống và có định dạng hợp lệ.
	 * 
	 * Hậu điều kiện:
	 * - Trả về true nếu tìm thấy người dùng có email tương ứng; ngược lại trả về false.
	 * 
	 * @param email email cần kiểm tra
	 * @return true nếu email đã được sử dụng, false nếu chưa
	 * @throws ValidationException nếu email không đúng định dạng
	 * @throws IllegalArgumentException nếu email null hoặc để trống
	 */
	public boolean emailDaTonTai(String email) throws ValidationException {
		String emailHopLe = kiemTraEmail(email);
		return timNguoiDungTheoEmail(emailHopLe) != null;
	}
	
	// ==================== CÁC PHƯƠNG THỨC HỖ TRỢ ====================

	/**
	 * Tìm người dùng theo email, không phân biệt chữ hoa và chữ thường.
	 * Nếu không có người dùng phù hợp, phương thức trả về null.
	 * 
	 * @param email email đã được chuẩn hóa
	 * @return người dùng tìm thấy hoặc null nếu không tìm thấy
	 */
	private NguoiDung timNguoiDungTheoEmail(String email) {
		List<? extends NguoiDung> ketQua = nguoiDungRepository.findAllBy(
				nguoiDung -> nguoiDung.getEmail() != null && email.equalsIgnoreCase(nguoiDung.getEmail().trim()));
		if(ketQua.isEmpty())
			return null;
		return ketQua.get(0);
	}
	
	/**
	 * Kiểm tra định dạng và chuẩn hóa email thành chữ thường.
	 * 
	 * @param email email đầu vào
	 * @return email đã loại bỏ khoảng trắng và chuyển thành chữ thường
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
	 * Kiểm tra mật khẩu mới theo chính sách hiện tại.
	 * Mật khẩu phải có ít nhất 8 ký tự.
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
	 * Chuỗi trả về chứa thuật toán, số vòng lặp, salt và kết quả băm được mã hóa Base64.
	 * 
	 * @param matKhau mật khẩu gốc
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
