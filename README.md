# Continental DM — Personal Life Manager

> *Organize Your Life, One Day at a Time.*

Ứng dụng Android quản lý cuộc sống cá nhân **local-first** (chạy offline 100%, dữ liệu lưu trên máy bằng Room SQLite), được xây dựng bằng **Kotlin + Jetpack Compose + Material 3**, tái tạo giao diện **Microsoft OneDrive trên Android (Fluent 2)** kết hợp lưới ảnh **Pinterest Masonry 2 cột**.

---

## 📥 Tải về & Cài đặt APK trên Android

👉 **[Tải ngay Vanguard_Aim-debug.apk (v1.0.0 · 20.5 MB)](https://github.com/ducmanh-jr/Vanguard_Aim/raw/main/releases/Vanguard_Aim-debug.apk)**

*(Hoặc mở thư mục [`releases/Vanguard_Aim-debug.apk`](https://github.com/ducmanh-jr/Vanguard_Aim/blob/main/releases/Vanguard_Aim-debug.apk) và nhấn **Download raw file**.)*

### Hướng dẫn cài đặt nhanh
1. Nhấn vào liên kết tải `Vanguard_Aim-debug.apk` *(tệp phát hành chính thức của Continental DM trên GitHub)* ở trên bằng trình duyệt trên điện thoại Android.
2. Mở tệp `.apk` vừa tải về → chọn **Cài đặt** *(bật "Cho phép cài đặt ứng dụng không rõ nguồn gốc" nếu hệ thống hỏi)*.
3. Khi mở ứng dụng lần đầu, chọn **Cho phép** quyền Thông báo để nhận nhắc nhở tổng kết cuối ngày.
4. *(Khuyên dùng trên Samsung / Xiaomi / OPPO / vivo)*: Vào **Cài đặt điện thoại → Ứng dụng → Continental DM → Pin → Không hạn chế** để thông báo `20:30` luôn hoạt động ổn định.

---

## ✨ Tính năng chính (5 Tab chuẩn OneDrive)
- **Trang chủ (`Home`)**: Card *Dành cho bạn* (Tổng kết hôm nay & 3 mục tiêu ngày mai), tiến độ công việc, hoạt động gần đây và ảnh mới thêm.
- **Không gian (`My Files`)**: Cấu trúc Thư mục & Tệp chuẩn OneDrive gồm *Công việc (Tasks)*, *Nhật ký mỗi ngày*, *Ghi chú*, *Danh sách mua sắm*, *Chi tiêu cá nhân*, *Việc cần nhớ*, *Tài liệu cá nhân* kèm menu 3 chấm (`⋮`).
- **Kế hoạch (`Shared`)**: *Lịch cá nhân* (Ngày/Tuần/Tháng), *Mục tiêu* (Ngày/Tuần/Tháng/Năm/Dài hạn), *Thói quen* (Streak + Calendar Heatmap 28 ngày) và mục *Quan trọng*.
- **Bộ sưu tập (`Photos`)**: Giao diện OneDrive Photos + lưới **Pinterest Masonry 2 cột**, chọn ảnh từ thư viện hoặc chụp Camera, tự động nén tối ưu dung lượng và lưu bền vững nội bộ.
- **Tôi (`Me`)**: Hồ sơ & Ảnh đại diện, tổng quan dữ liệu, **Khóa mã PIN 6 số**, **Sao lưu & Khôi phục toàn phần 1 tệp `.ZIP`** (đủ 11 bảng + toàn bộ ảnh), Light/Dark Mode, Tiếng Việt / Tiếng Anh.

---

## 🛠️ Công nghệ sử dụng
- **Ngôn ngữ & UI**: Kotlin, Jetpack Compose, Material 3 (Fluent 2 tokens), Coil 3
- **Lưu trữ Local-first**: Room Database (11 bảng), Internal Image Storage (JPEG compression)
- **Thông báo nền**: WorkManager + `BOOT_COMPLETED` BroadcastReceiver + `POST_NOTIFICATIONS`

---

## 👤 Nhà phát hành
- **NGUYEN DUC MANH** (`04092005`)
