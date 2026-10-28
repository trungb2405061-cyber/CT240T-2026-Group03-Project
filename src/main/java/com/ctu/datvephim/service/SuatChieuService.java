package com.ctu.datvephim.service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import com.ctu.datvephim.exception.DuplicateKeyException;
import com.ctu.datvephim.exception.EntityNotFoundException;
import com.ctu.datvephim.exception.ScheduleConflictException;
import com.ctu.datvephim.exception.ValidationException;
import com.ctu.datvephim.model.PhongChieu;
import com.ctu.datvephim.model.SuatChieu;
import com.ctu.datvephim.model.TrangThaiSuatChieu;
import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.util.ValidationUtils;

public class SuatChieuService {
	private final IGenericRepository<SuatChieu, String> suatChieuRepository;

	public SuatChieuService(IGenericRepository<SuatChieu, String> suatChieuRepository) {
		this.suatChieuRepository = Objects.requireNonNull(suatChieuRepository, "Repository suất chiếu không được null!");
	}

	// 1. Thêm suất chiếu mới
	public void themSuatChieu(SuatChieu suatChieu) throws ValidationException, DuplicateKeyException, ScheduleConflictException {
		if(suatChieu == null)
			throw new ValidationException("Thông tin suất chiếu không được null!");
		String maSuat = ValidationUtils.kiemTraChuoiBatBuoc(suatChieu.getMaSuatChieu(), "Mã suất chiếu");
		if(suatChieuRepository.existsById(maSuat))
			throw new DuplicateKeyException("Mã suất chiếu " + maSuat + " đã tồn tại!");
		if(!suatChieu.getPhongChieu().kiemTraPhongHoatDong())
			throw new ValidationException("Phòng chiếu " + suatChieu.getPhongChieu().getMaPhongChieu() + " hiện không hoạt động!");
		if(!suatChieu.getPhim().isDangKinhDoanh())
			throw new ValidationException("Phim " + suatChieu.getPhim().getMaPhim() + " đã ngừng kinh doanh!");
		kiemTraThoiLuongPhim(suatChieu, suatChieu.getThoiGianBatDau(), suatChieu.getThoiGianKetThuc());
		kiemTraTrungLich(suatChieu.getPhongChieu(), suatChieu.getThoiGianBatDau(), suatChieu.getThoiGianKetThuc(), maSuat);
		suatChieuRepository.save(maSuat, suatChieu);
	}

	// 2. Tìm suất chiếu theo mã
	public SuatChieu timSuatChieuTheoMa(String maSuatChieu) throws EntityNotFoundException {
		String maHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maSuatChieu, "Mã suất chiếu");
		return suatChieuRepository.findById(maHopLe).orElseThrow(() -> 
			new EntityNotFoundException("Không tìm thấy suất chiếu có mã: " + maHopLe));
	}

	// 3. Lấy tất cả suất chiếu
	public List<SuatChieu> layTatCaSuatChieu() {
		return Collections.unmodifiableList(new ArrayList<>(suatChieuRepository.findAll()));
	}

	// 4. Lấy các suất chiếu sắp chiếu
	public List<SuatChieu> laySuatChieuSapChieu() {
		List<SuatChieu> ketQua = new ArrayList<>();
		for(SuatChieu suat : suatChieuRepository.findAll())
			if(suat.getTrangThai() == TrangThaiSuatChieu.SAP_CHIEU)
				ketQua.add(suat);
		return Collections.unmodifiableList(ketQua);
	}

	// 5. Lấy các suất chiếu của một phim
	public List<SuatChieu> laySuatChieuTheoPhim(String maPhim) {
		String maHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maPhim, "Mã phim");
		List<SuatChieu> ketQua = new ArrayList<>();
		for(SuatChieu suat : suatChieuRepository.findAll())
			if(suat.getPhim().getMaPhim().equals(maHopLe))
				ketQua.add(suat);
		return Collections.unmodifiableList(ketQua);
	}

	// 6. Lấy các suất chiếu của một phòng chiếu
	public List<SuatChieu> laySuatChieuTheoPhong(String maPhongChieu) {
		String maHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maPhongChieu, "Mã phòng chiếu");
		List<SuatChieu> ketQua = new ArrayList<>();
		for(SuatChieu suat : suatChieuRepository.findAll())
			if(suat.getPhongChieu().getMaPhongChieu().equals(maHopLe))
				ketQua.add(suat);
		return Collections.unmodifiableList(ketQua);
	}

	// 7. Cập nhật thời gian suất chiếu (kiểm tra trùng lịch, bỏ qua chính nó)
	public void capNhatThoiGian(String maSuatChieu, LocalDateTime batDau, LocalDateTime ketThuc) throws EntityNotFoundException, ValidationException, ScheduleConflictException {
		SuatChieu suat = timSuatChieuTheoMa(maSuatChieu);
		kiemTraChoPhepSua(suat);
		if(batDau == null || ketThuc == null)
			throw new ValidationException("Thời gian bắt đầu và kết thúc không được null!");
		if(!ketThuc.isAfter(batDau))
			throw new ValidationException("Thời gian kết thúc phải sau thời gian bắt đầu!");
		kiemTraThoiLuongPhim(suat, batDau, ketThuc);
		kiemTraTrungLich(suat.getPhongChieu(), batDau, ketThuc, suat.getMaSuatChieu());
		suat.capNhatThoiGian(batDau, ketThuc);
		suatChieuRepository.update(suat.getMaSuatChieu(), suat);
	}

	// 8. Cập nhật giá vé cơ bản
	public void capNhatGiaVeCoBan(String maSuatChieu, BigDecimal giaMoi) throws EntityNotFoundException, ValidationException {
		SuatChieu suat = timSuatChieuTheoMa(maSuatChieu);
		kiemTraChoPhepSua(suat);
		try {
			suat.capNhatGiaVeCoBan(giaMoi);
		} catch(IllegalArgumentException | NullPointerException e) {
			throw new ValidationException(e.getMessage());
		}
		suatChieuRepository.update(suat.getMaSuatChieu(), suat);
	}

	// 9. Đổi phòng chiếu (phòng mới phải hoạt động và không trùng lịch)
	public void doiPhongChieu(String maSuatChieu, PhongChieu phongMoi) throws EntityNotFoundException, ValidationException, ScheduleConflictException {
		if(phongMoi == null)
			throw new ValidationException("Phòng chiếu không được null!");
		SuatChieu suat = timSuatChieuTheoMa(maSuatChieu);
		kiemTraChoPhepSua(suat);
		if(!phongMoi.kiemTraPhongHoatDong())
			throw new ValidationException("Phòng chiếu " + phongMoi.getMaPhongChieu() + " hiện không hoạt động!");
		kiemTraTrungLich(phongMoi, suat.getThoiGianBatDau(), suat.getThoiGianKetThuc(), suat.getMaSuatChieu());
		suat.capNhatPhongChieu(phongMoi);
		suatChieuRepository.update(suat.getMaSuatChieu(), suat);
	}

	// 10. Hủy suất chiếu nhưng không xóa dữ liệu
	public void huySuatChieu(String maSuatChieu) throws EntityNotFoundException, ValidationException {
		SuatChieu suat = timSuatChieuTheoMa(maSuatChieu);
		kiemTraChoPhepSua(suat);
		suat.capNhatTrangThai(TrangThaiSuatChieu.DA_HUY);
		suatChieuRepository.update(suat.getMaSuatChieu(), suat);
	}

	// 11. Cập nhật trạng thái (sắp chiếu -> đang chiếu -> đã kết thúc)
	public void capNhatTrangThai(String maSuatChieu, TrangThaiSuatChieu trangThai) throws ValidationException, EntityNotFoundException {
		if(trangThai == null)
			throw new ValidationException("Trạng thái suất chiếu không được null!");
		SuatChieu suat = timSuatChieuTheoMa(maSuatChieu);
		if(suat.getTrangThai() == TrangThaiSuatChieu.DA_HUY || suat.getTrangThai() == TrangThaiSuatChieu.DA_KET_THUC)
			throw new ValidationException("Suất chiếu đã " + (suat.getTrangThai() == TrangThaiSuatChieu.DA_HUY ? "hủy" : "kết thúc") + ", không thể đổi trạng thái!");
		suat.capNhatTrangThai(trangThai);
		suatChieuRepository.update(suat.getMaSuatChieu(), suat);
	}

	// 12. Đếm tổng số suất chiếu
	public long demSoLuongSuatChieu() {
		return suatChieuRepository.count();
	}

	// ===== Hàm hỗ trợ =====

	// Chỉ cho sửa/hủy khi suất chiếu còn ở trạng thái sắp chiếu
	private void kiemTraChoPhepSua(SuatChieu suat) throws ValidationException {
		if(suat.getTrangThai() != TrangThaiSuatChieu.SAP_CHIEU)
			throw new ValidationException("Chỉ được thay đổi suất chiếu ở trạng thái sắp chiếu!");
	}

	// Thời gian suất chiếu phải đủ dài để chiếu hết phim
	private void kiemTraThoiLuongPhim(SuatChieu suat, LocalDateTime batDau, LocalDateTime ketThuc) throws ValidationException {
		long phutSuat = Duration.between(batDau, ketThuc).toMinutes();
		int thoiLuongPhim = suat.getPhim().getThoiLuong();
		if(phutSuat < thoiLuongPhim)
			throw new ValidationException("Thời gian suất chiếu (" + phutSuat + " phút) ngắn hơn thời lượng phim (" + thoiLuongPhim + " phút)!");
	}

	// Hai khoảng thời gian giao nhau khi: batDau1 < ketThuc2 và batDau2 < ketThuc1
	// Bỏ qua suất đã hủy và chính suất đang kiểm tra
	private void kiemTraTrungLich(PhongChieu phong, LocalDateTime batDau, LocalDateTime ketThuc, String boQuaMaSuat) throws ScheduleConflictException {
		for(SuatChieu khac : suatChieuRepository.findAll()) {
			if(khac.getMaSuatChieu().equals(boQuaMaSuat))
				continue;
			if(khac.getTrangThai() == TrangThaiSuatChieu.DA_HUY)
				continue;
			if(!khac.getPhongChieu().equals(phong))
				continue;
			if(batDau.isBefore(khac.getThoiGianKetThuc()) && khac.getThoiGianBatDau().isBefore(ketThuc))
				throw new ScheduleConflictException("Phòng " + phong.getMaPhongChieu() + " đã có suất chiếu " + khac.getMaSuatChieu() + " trùng khung giờ " + khac.getThoiGianBatDau() + " - " + khac.getThoiGianKetThuc());
		}
	}
}
