import { initAdminLayout } from '../../components/adminLayout.js'
import {
    showStatus,
    clearStatus,
} from '../../components/statusMessage.js'
import { getSession } from '../../auth/auth.js'

const pageStatus = document.getElementById('page-status')
const adminContent = document.getElementById('admin-content')
const accountSummary = document.getElementById('admin-account-summary')

async function initPage() {
    showStatus(pageStatus, 'loading', 'Đang xác minh quyền quản lý...')

    const session = await initAdminLayout()
    if (!session) {
        return
    }

    const activeSession = getSession()
    if (!activeSession || activeSession.accessToken !== session.accessToken) {
        return
    }

    if (accountSummary) {
        accountSummary.textContent =
            `Đang đăng nhập với mã tài khoản ${session.maTaiKhoan} (vai trò: Quản lý).`
    }

    clearStatus(pageStatus)
    adminContent.hidden = false
}

initPage()
