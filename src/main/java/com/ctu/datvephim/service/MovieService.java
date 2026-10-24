package com.ctu.datvephim.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import com.ctu.datvephim.exception.DuplicateKeyException;
import com.ctu.datvephim.exception.EntityNotFoundException;
import com.ctu.datvephim.exception.ValidationException;
import com.ctu.datvephim.model.Phim;
import com.ctu.datvephim.repository.IGenericRepository;
import com.ctu.datvephim.util.ValidationUtils;

public class MovieService {
	private final IGenericRepository<Phim, String> phimRepository;
	
	public MovieService(IGenericRepository<Phim, String> phimRepository) {
		this.phimRepository = Objects.requireNonNull(phimRepository, "Repository phim không được null!");
	}
	
	// 1. Thêm phim mới
	public void themPhim(Phim phim) {
		if(phim == null)
			throw new ValidationException("Thông tin phim không được null!");
		String maPhim = ValidationUtils.kiemTraChuoiBatBuoc(phim.getMaPhim(), "Mã phim");
		if(phimRepository.existsById(maPhim))
			throw new DuplicateKeyException("Mã phim " + maPhim + " đã tồn tại!");
		phimRepository.save(maPhim, phim);
	}
	
	// 2. Tìm phim theo mã
	public Phim timPhimTheoMa(String maPhim) {
		String maHopLe = ValidationUtils.kiemTraChuoiBatBuoc(maPhim, "Mã phim");
		return phimRepository.findById(maHopLe).orElseThrow(() -> new EntityNotFoundException("Không tìm thấy phim có mã: " + maHopLe));
	}
	
	// 3. Lấy tất cả phim
	public List<Phim> layTatCaPhim() {
		return Collections.unmodifiableList(new ArrayList<>(phimRepository.findAll()));
	}
	
	// 4. Lấy các phim đang kinh doanh
	public List<Phim> layPhimDangKinhDoanh() {
		List<Phim> ketQua = new ArrayList<>();
		for(Phim phim : phimRepository.findAll())
			if(phim.isDangKinhDoanh())
				ketQua.add(phim);
		return Collections.unmodifiableList(ketQua);
	}
	
	// 5. Tìm phim theo tên, không phân biệt chữ hoa/chữ thường
	public List<Phim> timPhimTheoTen(String tuKhoa) {
		String tuKhoaHopLe = ValidationUtils.kiemTraChuoiBatBuoc(tuKhoa, "Từ khóa tìm phim").toLowerCase(Locale.ROOT);
		List<Phim> ketQua = new ArrayList<>();
		for(Phim phim : phimRepository.findAll()) {
			String tenPhim = phim.getTenPhim();
			if(tenPhim != null && tenPhim.toLowerCase(Locale.ROOT).contains(tuKhoaHopLe))
				ketQua.add(phim);
		}
		return Collections.unmodifiableList(ketQua);
	}
	
	// 6. Cập nhật phim đã tồn tại
	public void capNhatPhim(Phim phim) {
		if(phim == null)
			throw new ValidationException("Thông tin phim không được null!");
		String maPhim = ValidationUtils.kiemTraChuoiBatBuoc(phim.getMaPhim(), "Mã phim");
		// Repository.update sẽ báo lõi nếu mã phim không tồn tại
		phimRepository.update(maPhim, phim);
	}
	
	// 7. Ngừng kinh doanh phim nhưng không xóa dữ liệu
	public void ngungKinhDoanh(String maPhim) {
		Phim phim = timPhimTheoMa(maPhim);
		phim.ngungKinhDoanh();
		phimRepository.update(phim.getMaPhim(), phim);
	}
	
	// 8. Đếm tổng số phim
	public long demSoLuongPhim() {
        return phimRepository.count();
    }
}
