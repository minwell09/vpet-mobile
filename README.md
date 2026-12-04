# VPet Mobile — Floating Pixel Companion (Android Native)

**VPet Mobile** là ứng dụng thú cưng ảo hiển thị nổi trên màn hình điện thoại Android (**Kotlin + Jetpack Compose + MVVM + Foreground Overlay Service**), sử dụng bộ spritesheet pixel-art **Catgirl 96x96 v3** mượt mà ở 12 FPS cùng phong cách giao diện ấm cúng (Cozy Pixel).

## Tính năng nổi bật

- **13 Animation Catgirl 96x96 (12 FPS):** `idle`, `walk`, `jump`, `wave`, `swim` (2 pha lặn & bơi), `work_office`, `work_cook`, `work_dishes`, `talk`, `cry`, `happy`, `dance`, `drag` kèm bối cảnh quán cafe `bg_cafe_360x800.png`.
- **Floating Pet Overlay không viền:**
  - Kéo thả tự do, vật lý ném (`VelocityTracker` + trọng lực & nảy cạnh màn hình), vùng kháng cự chống lỡ tay tắt ở nút `✕`.
  - Tự động đi dạo 2D, nhảy vòng cung và thực hiện hoạt động theo khung giờ trong ngày.
  - Mini-panel nổi 5 tab (`Stats | Play | Shop | Bag | Notes`) ngay cạnh pet và bong bóng thoại nhắc nhở ghi chú chủ động.
  - Tự động tạm dừng toàn bộ vòng lặp dựng hình & AI khi màn hình tắt để tiết kiệm pin.
- **Kinh tế & Chăm sóc:** Hệ thống Coins, 4 chỉ số (`Hunger`, `Energy`, `Mood`, `Health`), 8 hoạt động tương tác và 48 vật phẩm tiêu hao (Đồ ăn, Đồ uống, Thuốc).
- **Ghi chú:** Chức năng tùy chỉnh nhân vật (Wardrobe / Outfits / Blankets) hiện đang tạm tắt ở tầng giao diện; dữ liệu lưu trữ cũ vẫn được giữ tương thích ngược hoàn toàn.

## Tài liệu dự án (`docs/`)

| Tài liệu | Nội dung |
|---|---|
| [ARCHITECTURE.md](docs/ARCHITECTURE.md) | Kiến trúc tổng thể (MVVM + Overlay Service), sơ đồ luồng dữ liệu, pipeline dựng hình pixel-art, lưu trữ DataStore và cơ chế ghi crash log. |
| [ANIMATIONS_AND_ASSETS.md](docs/ANIMATIONS_AND_ASSETS.md) | Cấu trúc asset `catgirl/` & `ui_icons/`, bảng chi tiết 13 animation, ánh xạ hoạt động/kinh tế và trạng thái tùy chỉnh nhân vật. |
| [FLOATING_PET_SERVICE.md](docs/FLOATING_PET_SERVICE.md) | Kiến trúc 5 cửa sổ overlay, máy trạng thái tương tác, vật lý ném, vùng kháng cự hủy và tối ưu pin. |
| [BUILD_AND_CI.md](docs/BUILD_AND_CI.md) | Thông số SDK, quy trình GitHub Actions build APK Release, quy tắc nâng cấp tại chỗ và bộ Unit Test. |

## Build APK

- **GitHub Actions (Khuyến nghị):** Push lên nhánh `main` để tự động chạy unit test và tạo artifact `vpet-mobile-release-apk` tại tab **Actions** (xem [build-apk.yml](.github/workflows/build-apk.yml)).
- **Local (nếu đã cài Android SDK):**
  ```bash
  ./gradlew testDebugUnitTest assembleDebug
  ```
