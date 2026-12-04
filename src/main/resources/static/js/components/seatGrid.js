const SEAT_TYPE_LABELS = {
    GHE_THUONG: 'Thường',
    GHE_VIP: 'VIP',
    GHE_DOI: 'Ghế đôi',
}

const SEAT_TYPE_CLASSES = {
    GHE_THUONG: 'seat-type-standard',
    GHE_VIP: 'seat-type-vip',
    GHE_DOI: 'seat-type-couple',
}

/**
 * Chuyển mã loại ghế backend sang nhãn tiếng Việt dễ đọc.
 */
export function formatSeatTypeLabel(loaiGhe) {
    return SEAT_TYPE_LABELS[loaiGhe] || loaiGhe || 'Thường'
}

function parseSeatRowAndCol(soGhe) {
    const text = String(soGhe ?? '').trim()
    const match = /^([A-Za-z]+)(\d+)$/.exec(text)
    if (match) {
        return { row: match[1].toUpperCase(), col: Number(match[2]) }
    }
    return { row: '', col: Number.POSITIVE_INFINITY }
}

/**
 * Nhóm danh sách ghế theo từng hàng (A, B, C...) để ghế cùng 1 hàng luôn nằm trên 1 dòng ngang.
 */
function groupSeatsByRow(seats) {
    const groups = new Map()
    seats.forEach(seat => {
        const { row } = parseSeatRowAndCol(seat.soGhe)
        const key = row || 'KHAC'
        if (!groups.has(key)) {
            groups.set(key, [])
        }
        groups.get(key).push(seat)
    })

    return Array.from(groups.entries()).map(([rowKey, rowSeats]) => {
        const sorted = [...rowSeats].sort((a, b) => {
            const pa = parseSeatRowAndCol(a.soGhe)
            const pb = parseSeatRowAndCol(b.soGhe)
            if (pa.col !== pb.col) {
                return pa.col - pb.col
            }
            return String(a.soGhe ?? '').localeCompare(String(b.soGhe ?? ''))
        })
        return { rowKey, seats: sorted }
    })
}

/**
 * Tạo sơ đồ ghế từ danh sách SeatResponse.
 *
 * @param {HTMLElement} container Vùng hiển thị sơ đồ
 * @param {Array} seats Danh sách ghế từ backend
 * @param {Set<string>} selectedSeatIds Các mã ghế đang chọn
 * @param {Function} onToggle Callback khi chọn/bỏ chọn ghế
 */
export function renderSeatGrid(container, seats, selectedSeatIds, onToggle) {
    container.replaceChildren()

    // Màn hình chiếu phim.
    const screen = document.createElement('div')
    screen.className = 'seat-screen'
    screen.textContent = 'MÀN HÌNH'
    container.append(screen)

    const scrollWrapper = document.createElement('div')
    scrollWrapper.className = 'seat-map-scroll'

    const rowsContainer = document.createElement('div')
    rowsContainer.className = 'seat-rows'

    const groupedRows = groupSeatsByRow(seats)

    groupedRows.forEach(({ rowKey, seats: rowSeats }) => {
        const rowEl = document.createElement('div')
        rowEl.className = 'seat-row'
        rowEl.setAttribute('role', 'group')
        rowEl.setAttribute('aria-label', rowKey === 'KHAC' ? 'Hàng ghế' : `Hàng ${rowKey}`)

        rowSeats.forEach(seat => {
            const button = document.createElement('button')
            button.type = 'button'
            button.className = 'seat-button'

            const typeClass = SEAT_TYPE_CLASSES[seat.loaiGhe] || 'seat-type-standard'
            button.classList.add(typeClass)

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

            const typeLabel = formatSeatTypeLabel(seat.loaiGhe)
            const statusLabel = isBooked ? 'Đã đặt' : (isSelected ? 'Đang chọn' : (isAvailable ? 'Trống' : 'Không khả dụng'))

            button.disabled = !isAvailable
            button.setAttribute('aria-pressed', String(isSelected))
            button.setAttribute('aria-label', `Ghế ${seat.soGhe}, ${typeLabel}, ${statusLabel}`)

            const seatNumber = document.createElement('span')
            seatNumber.className = 'seat-number'
            seatNumber.textContent = seat.soGhe

            const seatType = document.createElement('small')
            seatType.className = 'seat-type'
            seatType.textContent = typeLabel

            button.append(seatNumber, seatType)

            if (isAvailable) {
                button.addEventListener('click', () => {
                    onToggle(seat)
                })
            }

            rowEl.append(button)
        })

        rowsContainer.append(rowEl)
    })

    scrollWrapper.append(rowsContainer)
    container.append(scrollWrapper)
}
