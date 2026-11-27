/**
 * Tạo sơ đồ ghế từ danh sách SeatResponse.
 *
 * @param {HTMLElement} container Vùng hiển thị sơ đồ
 * @param {Array} seats Danh sách ghế từ backend
 * @param {Set<string>} selectedSeatIds Các mã ghế đang chọn
 * @param {Function} onToggle Callback khi chọn/bỏ chọn ghế
 */
export function renderSeatGrid(container,seats,selectedSeatIds, onToggle) {
    container.replaceChildren()
    // Màn hình chiếu phim.
    const screen = document.createElement('div')
    screen.className = 'seat-screen'
    screen.textContent = 'MÀN HÌNH'
    container.append(screen)
    const grid = document.createElement('div')
    grid.className = 'seat-grid'
    seats.forEach(seat => {
        const button = document.createElement('button')
        button.type = 'button'
        button.className = 'seat-button'
        const isAvailable = seat.trangThai === 'TRONG'
        const isBooked = seat.trangThai === 'DA_DAT'
        const isSelected = selectedSeatIds.has(seat.maGhe)
        if (isBooked) {
            button.classList.add('seat-booked')
        } else if (isSelected) {
            button.classList.add('seat-selected')
        } else if (isAvailable) {
            button.classList.add('seat-available')
        } else {
            button.classList.add('seat-unavailable')
        }
        button.disabled =!isAvailable
        button.setAttribute('aria-pressed',String(isSelected))
        button.setAttribute('aria-label',`Ghế ${seat.soGhe}, ${seat.loaiGhe}, ` + `${seat.trangThai}` )
        const seatNumber = document.createElement('span')
        seatNumber.className = 'seat-number'
        seatNumber.textContent = seat.soGhe
        const seatType = document.createElement('small')
        seatType.className = 'seat-type'
        seatType.textContent = seat.loaiGhe
        button.append(seatNumber, seatType)
        if (isAvailable) {
            button.addEventListener('click', () => {
                onToggle(seat)
            })
        }
        grid.append(button)
    })
    container.append(grid)
}
