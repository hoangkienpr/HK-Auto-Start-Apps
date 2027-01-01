# HK Auto Start Apps (Android & Android TV)

Ứng dụng Android viết bằng Kotlin được tối ưu hóa đặc biệt cho **Android TV** (hỗ trợ điều khiển D-Pad tuyệt đối) và các thiết bị **Kiosk, Smart Home** yêu cầu tự động khởi động lại ứng dụng khi thiết bị xảy ra các sự kiện hệ thống.

---

## 🌟 Tính năng nổi bật

1. **Sự kiện kích hoạt đa dạng**:
   - 🚀 **Khởi động xong (Boot Completed)**
   - 💡 **Bật sáng màn hình (Screen On)**
   - 🔓 **Mở khóa màn hình (User Present)**
2. **Tương thích Android TV & D-Pad Navigation**:
   - Giao diện Dark Theme hiện đại, không AppBar (tràn viền).
   - Hỗ trợ phím điều hướng D-Pad mượt mà với viền focus đậm (`16dp`) rõ nét trên màn hình TV lớn.
3. **Mini Web Server (Điều khiển từ xa qua điện thoại)**:
   - Tích hợp web server ngầm (cổng `9898`) ngay trên thiết bị.
   - Quản lý, cấu hình, chọn app và cấp quyền từ xa bằng điện thoại trên cùng mạng Wi-Fi mà không cần thao tác trực tiếp trên TV.
   - Cơ chế **Auto-Save** thời gian thực (click là cập nhật luôn).
4. **Tùy chọn nâng cao**:
   - Độ trễ khởi chạy toàn cục và riêng biệt cho từng app (`0s`, `3s`, `5s`, `10s`).
   - **Chờ kết nối Internet** trước khi mở app (phòng hờ mạng chưa sẵn sàng khi boot).
   - **Tự động thử lại (Auto-Retry)** nếu app đích mở lỗi.
   - Tìm kiếm ứng dụng tức thì (Search Bar) & danh sách cuộn ngang các app đã chọn ghim lên đầu.
   - Kiểm tra cập nhật tự động (Auto-Update Checker) từ GitHub Releases.

---

## 📥 Tải về & Cài đặt

Bản phát hành chính thức (APK signed) luôn sẵn sàng tại kho lưu trữ Release:
👉 **[HK-Auto-Start-Apps-Release](https://github.com/hoangkienpr/HK-Auto-Start-Apps-release)**

---

## 🛠️ Công cụ phát triển & Release

- **`push_source.bat`**: Đẩy mã nguồn mới nhất lên repo `HK-Auto-Start-Apps`.
- **`release.bat`**: Đóng gói Release APK, tự động sinh `version.json` và đẩy bản phát hành lên repo `HK-Auto-Start-Apps-release`.
