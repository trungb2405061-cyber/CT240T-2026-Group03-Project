package com.ctu.datvephim.repository;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

import com.ctu.datvephim.exception.DuplicateKeyException;
import com.ctu.datvephim.exception.EntityNotFoundException;

public interface IGenericRepository<T, ID> {
	/** 
	 * 1. Lưu 1 đối tượng mới
	 * 
	 * @param id mã định danh của đối tượng
	 * @param entity đối tượng cần lưu
	 * @throws IllegalArgumentException nếu id hoặc entity là null
	 * @throws DuplicateKeyException nếu id đã tồn tại
	 */
	void save(ID id, T entity) throws DuplicateKeyException;
	
	/**
	 * 2. Cập nhật 1 đối tượng đã tồn tại
	 * 
	 * @param id mã định danh của đối tượng
	 * @param entity dữ liệu mới
	 * @throws IllegalArgumentException nếu id hoặc entity là null
	 * @throws EntityNotFoundException nếu không tìm thấy id
	 */
	void update(ID id, T entity) throws EntityNotFoundException;
	
	/**
	 * 3. Tìm đối tượng theo mã
	 * 
	 * @param id mã định danh cần tìm
	 * @return Optional chứa đối tượng nếu tìm thấy,
	 *         Optional.empty() nếu không tìm thấy
	 */
	Optional<T> findById(ID id);
	
	/**
	 * 4. Lấy tất cả đối tượng đã lưu
	 * 
	 * @return danh sách đối tượng
	 */
	List<T> findAll();
	
	/**
	 * 5. Kiểm tra mã định danh có tồn tại hay không
	 * 
	 * @param id mã định danh cần kiểm tra
	 * @return true nếu tồn tại, false nếu không tìm thấy
	 */
	boolean existsById(ID id);
	
	/**
	 * 6. Xóa đối tượng theo mã
	 * 
	 * @param id mã định danh cần xóa
	 * @return true nếu xóa thành công, false nếu không tìm thấy
	 */
	boolean deleteById(ID id);
	
	/**
	 * 7. Đếm số đối tượng đang được lưu
	 * 
	 * @return tổng số đối tượng
	 */
	long count();
	
	/**
	 * 8. Tìm tất cả đối tượng thỏa mãn điều kiện truy vấn
	 * 
	 * @param dieuKien điều kiện dùng để lọc đối tượng
	 * @return danh sách các đối tượng phù hợp, có thể rỗng
	 * @throws NullPointerException nếu điều kiện bị null
	 */
	List<? extends T>findAllBy(Predicate<? super T> dieuKien);
}
