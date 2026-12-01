import { initLayout } from './layout.js'
import { requireAuth } from '../auth/authGuard.js'
import { getSession } from '../auth/auth.js'

const ADMIN_NAV_ITEMS = [
    {
        label: 'Tổng quan quản lý',
        href: '/pages/admin/index.html',
        related: ['/pages/admin/index.html'],
    },
    {
        label: 'Quản lý phim',
        href: '/pages/admin/movies.html',
        related: ['/pages/admin/movies.html'],
    },
    {
        label: 'Quản lý phòng & ghế',
        href: '/pages/admin/rooms.html',
        related: ['/pages/admin/rooms.html', '/pages/admin/seats.html'],
    },
    {
        label: 'Quản lý suất chiếu',
        href: '/pages/admin/showtimes.html',
        related: ['/pages/admin/showtimes.html'],
    },
]

/**
 * Hiển thị thanh menu điều hướng phụ dùng chung cho toàn bộ các trang /pages/admin/*.
 */
function renderAdminNavigation() {
    const navElement = document.getElementById('admin-nav')
    if (!navElement) {
        return
    }

    const currentPath = window.location.pathname
    navElement.className = 'admin-nav'
    navElement.setAttribute('aria-label', 'Điều hướng khu vực quản lý')
    navElement.replaceChildren()

    ADMIN_NAV_ITEMS.forEach(item => {
        const link = document.createElement('a')
        link.href = item.href
        link.textContent = item.label
        link.className = 'admin-nav-link'

        if (item.related.includes(currentPath)) {
            link.classList.add('active')
            link.setAttribute(
                'aria-current',
                currentPath === item.href ? 'page' : 'location'
            )
        }

        navElement.append(link)
    })

    navElement.hidden = false
}

/**
 * Khởi tạo bố cục dùng chung cho tất cả các trang quản lý (/pages/admin/*).
 *
 * Quy trình:
 * 1. Khởi tạo Header, Footer và sự kiện phiên qua initLayout().
 * 2. Xác minh phiên và quyền QUAN_LY với backend qua requireAuth(['QUAN_LY']).
 * 3. Nếu hợp lệ, hiển thị thanh điều hướng quản lý và trả về đối tượng session.
 * 4. Nếu không hợp lệ, giữ nguyên trạng thái ẩn của các vùng data-private và trả về null.
 *
 * @returns {Promise<Object|null>} Phiên đăng nhập hợp lệ của QUAN_LY hoặc null
 */
export async function initAdminLayout() {
    initLayout()
    const session = await requireAuth(['QUAN_LY'])

    if (!session || getSession()?.accessToken !== session.accessToken) {
        return null
    }

    renderAdminNavigation()
    return session
}
