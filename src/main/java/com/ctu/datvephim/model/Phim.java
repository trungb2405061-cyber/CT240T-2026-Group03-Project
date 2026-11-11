package com.ctu.datvephim.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public class Phim {
	// Thuộc tính
	private final String maPhim;
	private String tenPhim;
	private LocalDate ngayPhatHanh;
	private int thoiLuong;
	private String tenDaoDien;
	private String quocGia;
	private String moTa;
	private byte[] hinhAnh;
	private double xepHang;
	private int soLuongDanhGia;
	private List<TheLoai> theLoai;
	private List<String> dienVien;
	private boolean dangKinhDoanh;
	
	// Constructor
	/**
	 * Khởi tạo một phim mới trong hệ thống.
	 *
	 * Tiền điều kiện:
	 * - Mã phim, tên phim, tên đạo diễn và quốc gia hợp lệ.
	 * - Ngày phát hành không được null.
	 * - Thời lượng phim phải lớn hơn 0.
	 *
	 * Hậu điều kiện:
	 * - Phim mới chưa có đánh giá.
	 * - Xếp hạng ban đầu bằng 0.0.
	 * - Số lượng đánh giá ban đầu bằng 0.
	 * - Trạng thái kinh doanh được xác định bởi tham số dangKinhDoanh.
	 *
	 * @param maPhim mã phim
	 * @param tenPhim tên phim
	 * @param ngayPhatHanh ngày phát hành
	 * @param thoiLuong thời lượng phim (phút)
	 * @param tenDaoDien tên đạo diễn
	 * @param quocGia quốc gia sản xuất
	 * @param moTa mô tả phim
	 * @param hinhAnh hình ảnh phim
	 * @param theLoai danh sách thể loại
	 * @param dienVien danh sách diễn viên
	 * @param dangKinhDoanh trạng thái kinh doanh ban đầu của phim
	 * @throws IllegalArgumentException nếu thông tin không hợp lệ
	 */
	public Phim(String maPhim, String tenPhim,
	        LocalDate ngayPhatHanh, int thoiLuong,
	        String tenDaoDien, String quocGia,
	        String moTa, byte[] hinhAnh,
	        List<TheLoai> theLoai, List<String> dienVien, boolean dangkinhdoanh) {
	    this.maPhim = kiemTraChuoiBatBuoc(maPhim, "Ma phim");
	    this.tenPhim = kiemTraChuoiBatBuoc(tenPhim, "Ten phim");
	    this.ngayPhatHanh = kiemTraNgayPhatHanh(ngayPhatHanh);
	    kiemTraThoiLuong(thoiLuong);
	    this.thoiLuong = thoiLuong;
	    this.tenDaoDien = kiemTraChuoiBatBuoc(tenDaoDien, "Ten dao dien");
	    this.quocGia = kiemTraChuoiBatBuoc( quocGia, "Quoc gia");
	    this.moTa = (moTa == null) ? "" : moTa.trim();
	    this.hinhAnh = saoChepHinhAnh(hinhAnh);
	    this.theLoai = (theLoai == null)? new ArrayList<>(): new ArrayList<>(theLoai);
	    this.dienVien = (dienVien == null)? new ArrayList<>(): new ArrayList<>(dienVien);
	    // Giá trị mặc định của phim mới
	    this.xepHang = 0.0;
	    this.soLuongDanhGia = 0;
	    this.dangKinhDoanh = dangkinhdoanh;
	}

	
	// Các hàm kiểm tra
	private static String kiemTraChuoiBatBuoc(String giaTri, String tenThuocTinh) {
		if(giaTri == null || giaTri.isBlank()) 
			throw new IllegalArgumentException(tenThuocTinh + " khong duoc de trong!");
		return giaTri.trim();
	}
	
	private static LocalDate kiemTraNgayPhatHanh(LocalDate ngayPhatHanh) {
		if(ngayPhatHanh == null) 
			throw new IllegalArgumentException("Ngay phat hanh khong duoc null!");
		return ngayPhatHanh;
	}
	
	private static void kiemTraThoiLuong(int thoiLuong) {
		if(thoiLuong <= 0)
			throw new IllegalArgumentException("Thoi luong phim phai lon hon 0!");
	}
	
	private static byte[] saoChepHinhAnh(byte[] hinhAnh) {
		return hinhAnh == null ? null : Arrays.copyOf(hinhAnh, hinhAnh.length);
	}
	
	// Getters
	public String getMaPhim() {
        return maPhim;
    }

    public String getTenPhim() {
        return tenPhim;
    }

    public LocalDate getNgayPhatHanh() {
        return ngayPhatHanh;
    }

    public int getThoiLuong() {
        return thoiLuong;
    }

    public String getTenDaoDien() {
        return tenDaoDien;
    }

    public String getQuocGia() {
        return quocGia;
    }

    public String getMoTa() {
        return moTa;
    }

    public byte[] getHinhAnh() {
        return saoChepHinhAnh(hinhAnh);
    }

    public double getXepHang() {
        return xepHang;
    }

    public int getSoLuongDanhGia() {
        return soLuongDanhGia;
    }

    public List<TheLoai> getTheLoai() {
        return List.copyOf(theLoai);
    }

    public List<String> getDienVien() {
        return List.copyOf(dienVien);
    }

    public boolean isDangKinhDoanh() {
        return dangKinhDoanh;
    }
    
    // Cập nhật thông tin phim
    public void capNhatThongTin(String tenPhim, LocalDate ngayPhatHanh, int thoiLuong, String tenDaoDien, String quocGia, String moTa, byte[] hinhAnh, List<TheLoai> theLoai, List<String> dienVien) {
    		// Kiểm tra dữ liệu trước khi cập nhật
    		String tenMoi = kiemTraChuoiBatBuoc(tenPhim, "Ten phim");
    		LocalDate ngayMoi = kiemTraNgayPhatHanh(ngayPhatHanh);
    		kiemTraThoiLuong(thoiLuong);
    		String daoDienMoi = kiemTraChuoiBatBuoc(tenDaoDien, "Ten dao dien");
    		String quocGiaMoi = kiemTraChuoiBatBuoc(quocGia, "Quoc gia");
    		List<TheLoai> theLoaiMoi = ((theLoai == null) ? new ArrayList<>() : new ArrayList<>(theLoai));
    		List<String> dienVienMoi = ((dienVien == null) ? new ArrayList<>() : new ArrayList<>(dienVien));
    		// Chỉ cập nhật sua khi dữ liệu đã hợp lệ
    		this.tenPhim = tenMoi;
        this.ngayPhatHanh = ngayMoi;
        this.thoiLuong = thoiLuong;
        this.tenDaoDien = daoDienMoi;
        this.quocGia = quocGiaMoi;
        this.moTa = ((moTa == null) ? "" : moTa.trim());
        this.hinhAnh = saoChepHinhAnh(hinhAnh);
        this.theLoai = theLoaiMoi;
        this.dienVien = dienVienMoi;
    }
    
    public void ngungKinhDoanh() {
    		this.dangKinhDoanh = false;
    }

	/**
	 * Mở lại kinh doanh phim.
	 *
	 * Hậu điều kiện:
	 * - Phim được chuyển sang trạng thái đang kinh doanh.
	 * - Các thông tin và thống kê đánh giá được giữ nguyên.
	 */
	public void moKinhDoanh() {
	    this.dangKinhDoanh = true;
	}
    
    // Cập nhật thống kê đánh giá
    public void capNhatThongKeDanhGia(double xepHang, int soLuongDanhGia) {
    		if(!Double.isFinite(xepHang) || xepHang < 0 || xepHang > 5)
    			throw new IllegalArgumentException("Xep hang phai nam trong khoang tu 0 den 5!");
    		if(soLuongDanhGia < 0)
    			throw new IllegalArgumentException("So luong danh gia khong duoc am!");
    		if(soLuongDanhGia == 0 && xepHang != 0) 
    			throw new IllegalArgumentException("Phim chua co danh gia thi xep hang phai bang 0!");
    		this.xepHang = xepHang;
    		this.soLuongDanhGia = soLuongDanhGia;
    }
    
    @Override
    public boolean equals(Object obj) {
    		if(this == obj)
    			return true;
    		if(!(obj instanceof Phim)) 
    			return false;
    		Phim phim = (Phim)obj;
    		return maPhim.equals(phim.maPhim);
    }
    
    @Override
    public int hashCode() {
    		return Objects.hash(maPhim);
    }
    
    @Override
    public String toString() {
    		return "Phim{" + "maPhim='" + maPhim + '\'' + ", tenPhim='" + tenPhim + '\'' + ", thoiLuong=" + thoiLuong + ", xepHang=" + xepHang + ", soLuongDanhGia=" + soLuongDanhGia + ", dangKinhDoanh=" + dangKinhDoanh + '}';
    }
}
