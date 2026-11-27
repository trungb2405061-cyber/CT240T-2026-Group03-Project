import { renderHeader } from './header.js'
import { renderFooter } from './footer.js'

/**
 * Khởi tạo bố cục dùng chung của một trang.
 *
 * Đợt 1: chưa cần truyền thông tin xác thực.
 *
 * Đợt 2: có thể truyền session và onLogout từ module xác thực.
 */
export function initLayout({
    session = null,
    onLogout = null,
} = {}) {

    renderHeader({
        session,
        onLogout,
    })

    renderFooter()
}