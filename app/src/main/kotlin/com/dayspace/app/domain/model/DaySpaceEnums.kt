package com.dayspace.app.domain.model

enum class TaskPriority(val labelVi: String, val labelEn: String, val level: Int) {
    LOW("Thấp", "Low", 1),
    MEDIUM("Trung bình", "Medium", 2),
    HIGH("Cao", "High", 3)
}

enum class TaskStatus(val labelVi: String, val labelEn: String) {
    TODO("Chưa làm", "To do"),
    IN_PROGRESS("Đang làm", "In progress"),
    DONE("Hoàn thành", "Completed"),
    FAILED("Thất bại", "Failed")
}

enum class GoalScope(val labelVi: String, val labelEn: String) {
    DAILY("Ngày", "Daily"),
    WEEKLY("Tuần", "Weekly"),
    MONTHLY("Tháng", "Monthly"),
    YEARLY("Năm", "Yearly"),
    LONG_TERM("Dài hạn", "Long-term")
}

enum class UtilityFolderType(val titleVi: String, val titleEn: String) {
    TASKS("Công việc", "Tasks"),
    JOURNALS("Nhật ký mỗi ngày", "Daily Journals"),
    GOALS("Mục tiêu", "Goals"),
    NOTES("Ghi chú", "Notes"),
    SHOPPING("Danh sách mua sắm", "Shopping List"),
    EXPENSES("Chi tiêu cá nhân", "Expenses"),
    REMINDERS("Việc cần nhớ", "Reminders"),
    DOCUMENTS("Tài liệu cá nhân", "Personal Docs"),
    CODE_SNIPPETS("Code Snippets", "Code Snippets"),
    DEV_TOOLS("Công cụ Dev", "Dev Toolbox"),
    SCREEN_TIME("Thời gian sử dụng", "Screen Time")
}

enum class AppThemeMode(val labelVi: String, val labelEn: String) {
    SYSTEM("Theo hệ thống", "System default"),
    LIGHT("Sáng", "Light"),
    DARK("Tối", "Dark"),
    WARM_PAPER("Giấy ấm", "Warm Paper"),
    MIDNIGHT_AURORA("Cực quang", "Aurora")
}

enum class AppLanguage(val code: String, val label: String) {
    VI("vi", "Tiếng Việt"),
    EN("en", "English")
}

enum class MainTab(
    val route: String,
    val labelVi: String,
    val labelEn: String
) {
    HOME("home", "Trang chủ", "Home"),
    FILES("files", "Không gian", "My Files"),
    PLANS("plans", "Kế hoạch", "Shared"),
    PHOTOS("photos", "Bộ sưu tập", "Photos"),
    ME("me", "Tôi", "Me")
}
