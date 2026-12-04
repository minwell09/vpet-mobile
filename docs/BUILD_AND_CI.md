# Hướng dẫn Build, CI/CD & Kiểm thử

Tài liệu này hướng dẫn cách cấu hình môi trường, quy trình build APK qua GitHub Actions và các quy tắc đảm bảo nâng cấp ứng dụng không cần gỡ bản cũ.

---

## 1. Thông số kỹ thuật

- **Package / Application ID:** `com.vpet.mobile`
- **Min SDK:** 26 (Android 8.0)
- **Compile & Target SDK:** 35 (Android 15)
- **JDK:** 17 (Temurin)
- **UI Framework:** Jetpack Compose (BOM `2024.10.01`, Material 3)
- **Persistence:** Jetpack DataStore Preferences `1.1.1`

---

## 2. Quy trình CI/CD (GitHub Actions)

Workflow được cấu hình tại [.github/workflows/build-apk.yml](../.github/workflows/build-apk.yml) và tự động chạy khi push/PR vào nhánh `main`/`master` hoặc kích hoạt thủ công (`workflow_dispatch`):

1. Thiết lập **JDK 17** và bộ nhớ đệm **Gradle**.
2. Giải mã release keystore từ GitHub Secrets (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`) nếu được cấu hình.
3. Chạy kiểm thử đơn vị và kiểm tra build debug:
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```
4. Build bản Release đã ký & tối ưu (`isMinifyEnabled = true`, `isShrinkResources = true`):
   ```bash
   ./gradlew assembleRelease
   ```
5. Đóng gói artifact **`vpet-mobile-release-apk`** (`app/build/outputs/apk/release/app-release.apk`, lưu trữ 30 ngày).

---

## 3. Quy tắc tương thích nâng cấp tại chỗ (In-Place Update)

Để người dùng cài đè bản APK mới trực tiếp mà không phải gỡ ứng dụng cũ (tránh mất dữ liệu Coins/Notes):

1. **Giữ nguyên `applicationId`** (`com.vpet.mobile`) trong `app/build.gradle.kts`.
2. **Tăng dần `versionCode`**: Tự động tính theo `10 + GITHUB_RUN_NUMBER` (`versionName = "3.2.$GITHUB_RUN_NUMBER"`), không hardcode giá trị thấp hơn.
3. **Ký nhất quán bằng Release Keystore**: Luôn duy trì bước giải mã `KEYSTORE_BASE64` và cấu hình `signingConfigs.release` trong CI.
4. **Tương thích ngược dữ liệu lưu**: Mọi thay đổi ở `ModularCharacterConfig`, `GameSaveData`, `PetNote` đều phải có giá trị mặc định an toàn khi đọc JSON từ phiên bản cũ.

---

## 4. Kiểm thử đơn vị (`CharacterConfigTest`)

Bộ kiểm thử tại [CharacterConfigTest.kt](../app/src/test/java/com/vpet/mobile/CharacterConfigTest.kt) xác minh tự động trong mỗi lần build:

- Trạng thái khởi tạo (`500 Coins`, chỉ số mặc định, danh mục 48 vật phẩm tiêu hao).
- Trạng thái tạm tắt tùy chỉnh nhân vật (`MainSectionTab` và `ShopSubTab.activeTabs`).
- Đầy đủ 13 animation Catgirl v3 khớp `catgirl/manifest.json` (tên, số frame, FPS, đường dẫn file PNG thực tế) và nền `bg_cafe_360x800.png`, đồng thời xác nhận thư mục asset cũ `assets/dist/` đã bị xóa.
- Giải mã an toàn JSON cũ từ DataStore để bảo đảm nâng cấp tại chỗ.
- Vòng lặp serialize/deserialize của `PetNote` và tính toàn vẹn của gói icon `assets/ui_icons/`.
