# Kiến trúc hệ thống — VPet Mobile

Tài liệu này mô tả kiến trúc tổng thể, luồng dữ liệu, pipeline dựng hình pixel-art và cơ chế lưu trữ của ứng dụng **VPet Mobile** (Android Native — Kotlin + Jetpack Compose).

---

## 1. Tổng quan kiến trúc

Ứng dụng được xây dựng theo mô hình **MVVM kết hợp Foreground Overlay Service**, chia thành 2 môi trường thực thi chính dùng chung một lớp dữ liệu (`data/`) và engine dựng hình (`engine/`):

1. **Main App (`MainActivity` + `CharacterViewModel` + `MainScreen`)**: Giao diện chính để xem pet trong bối cảnh quán cafe, thực hiện hoạt động, thử nghiệm animation, mua vật phẩm tiêu hao và triệu hồi pet nổi ra màn hình.
2. **Floating Overlay (`FloatingPetService` + `FloatingMiniPanelContent`)**: Dịch vụ chạy nền (Foreground Service `specialUse`) vẽ pet trực tiếp lên trên các ứng dụng khác qua `WindowManager`, tích hợp vật lý kéo/ném, hành vi tự chủ 2D, mini-panel điều khiển tại chỗ và nhắc nhở ghi chú chủ động.

```mermaid
flowchart TD
    subgraph UI["Tầng Giao diện (Jetpack Compose)"]
        MA["MainActivity"] --> MS["MainScreen (Interact / Animations / Shop)"]
        FPS["FloatingPetService"] --> FP["FramelessFloatingPetContent"]
        FPS --> FMP["FloatingMiniPanelContent (Stats / Play / Shop / Bag / Notes)"]
        FPS --> SB["PetReminderSpeechBubble"]
    end

    subgraph State["Tầng Trạng thái & Điều phối"]
        VM["CharacterViewModel (StateFlow&lt;CharacterUiState&gt;)"]
        FState["FloatingPetUiState (MutableStateFlow)"]
    end

    subgraph Engine["Engine Dựng hình Pixel-Art"]
        MCC["ModularCharacterCanvas (Zero-alloc Draw Loop)"]
        PI["PixelIcon &amp; UiPixelIconRepository"]
    end

    subgraph Data["Tầng Dữ liệu & Lưu trữ"]
        ASR["AtlasSpriteRepository (LruCache ARGB_8888)"]
        CPS["CharacterPreferencesStore (Jetpack DataStore)"]
        Assets["Android Assets (catgirl/ &amp; ui_icons/)"]
    end

    MS <--> VM
    VM --> MCC
    VM --> ASR
    VM --> CPS

    FP --> MCC
    FMP --> FState
    FPS --> FState
    FPS --> ASR
    FPS --> CPS

    ASR --> Assets
    PI --> Assets
```

---

## 2. Cấu trúc thư mục mã nguồn

```text
app/src/main/
├── AndroidManifest.xml                   # Khai báo quyền Overlay, Foreground Service, FileProvider
├── assets/
│   ├── catgirl/                          # Bộ asset Catgirl 96x96 v3 (manifest.json + 13 sheets + bg_cafe)
│   └── ui_icons/                         # Bộ icon UI pixel-art (ui_manifest.json, ui_icons.png/json)
└── java/com/vpet/mobile/
    ├── VPetApplication.kt                # UncaughtExceptionHandler lưu crash log cục bộ
    ├── MainActivity.kt                   # Entry point, xin quyền SYSTEM_ALERT_WINDOW, hiện crash report
    ├── model/
    │   ├── ModularModels.kt              # AnimType (13 anims), ModularRenderBundle, ModularCharacterConfig
    │   └── GameEconomyModels.kt          # PetStats, GameSaveData, PetNote, PetActivity, ShopCatalog
    ├── data/
    │   ├── AtlasSpriteRepository.kt      # Đọc catgirl/manifest.json, decode & cache spritesheet PNG
    │   └── CharacterPreferencesStore.kt  # Đọc/ghi JSON bằng Jetpack DataStore Preferences
    ├── engine/
    │   └── ModularCharacterCanvas.kt     # Canvas dựng hình pixel-perfect (FilterQuality.None)
    ├── viewmodel/
    │   └── CharacterViewModel.kt         # StateFlow cho MainScreen, hoạt động, shop & preview animation
    ├── service/
    │   ├── FloatingPetService.kt         # Foreground Service quản lý 5 cửa sổ overlay & AI tự chủ
    │   ├── FloatingMiniPanelContent.kt   # UI thanh pill nổi, mini-panel 5 tab & bong bóng nhắc nhở
    │   └── OverlayLifecycleOwner.kt      # LifecycleOwner/SavedStateRegistryOwner cho ComposeView trong Service
    └── ui/
        ├── MainScreen.kt                 # Màn hình chính (Stage + Bottom Sheet 3 tab)
        ├── theme/Theme.kt                # Bảng màu CozyColors & Material3 Theme
        └── components/
            ├── StardewComponents.kt      # CozyFloatingCard, CozyPillChip, CozyItemCard, CozySectionHeader
            ├── PixelIcon.kt              # Tải & vẽ icon UI từ assets/ui_icons/
            └── PixelBitmapUtils.kt       # Tiện ích cắt biên bitmap (auto-crop)
```

---

## 3. Pipeline dựng hình Pixel-Art

Để đảm bảo hình ảnh pixel-art sắc nét và tiết kiệm pin/RAM trên thiết bị di động:

1. **Giải mã không suy hao (`AtlasSpriteRepository`)**:
   - Đọc cấu hình từ `assets/catgirl/manifest.json` (`resolution: [96, 96]`, `frame_count`, `fps: 12`, đường dẫn `spritesheet`).
   - Decode PNG với `Bitmap.Config.ARGB_8888`, `inScaled = false`, `inDither = false`.
   - Lưu trong `LruCache<String, CachedSheet>` giới hạn theo byte (1/8 `Runtime.maxMemory()`, kẹp trong khoảng `8 MB .. 32 MB`).
   - Đóng gói kết quả thành `ModularRenderBundle` (chứa danh sách `AtlasLayerDrawable`, `frameCount`, `frameWidth`, `frameHeight`).

2. **Vòng lặp vẽ không cấp phát bộ nhớ (`ModularCharacterCanvas`)**:
   - Trước khi vẽ, mảng `IntOffset` của tất cả các frame được tính sẵn (`PrecomputedLayerDrawData`) bên ngoài lambda `Canvas { ... }`.
   - `currentFrameState` (`mutableIntStateOf`) chỉ được đọc trong pha **Draw**, tránh việc mỗi tick animation (`12 FPS`) gây recompose toàn bộ cây UI xung quanh.
   - Hỗ trợ **pha lặp nâng cao** qua `AnimType.loopStartFrame` (ví dụ `SWIM` chạy intro nhảy xuống nước ở frame `0..5` một lần, sau đó lặp mượt mà frame `6..15`).
   - Phóng to theo bội số nguyên (`snappedScale`) kết hợp `FilterQuality.None` để pixel luôn vuông và sắc nét.
   - Dừng tick ngay lập tức khi `isPaused = true` (ví dụ khi tắt màn hình trong `FloatingPetService`).

---

## 4. Quản lý trạng thái & Lưu trữ dữ liệu

### Luồng trạng thái
- **Màn hình chính**: `CharacterViewModel` quản lý `StateFlow<CharacterUiState>`, đồng bộ dữ liệu từ `CharacterPreferencesStore` khi khởi tạo hoặc khi quay lại từ overlay (`onNewIntent` -> `reloadFromStore()`).
- **Pet nổi**: `FloatingPetService` quản lý `MutableStateFlow<FloatingPetUiState>` độc lập trên `SupervisorJob + Dispatchers.Main.immediate`. Trước khi triệu hồi pet nổi, `MainActivity` gọi `vm.persistAll()` để đảm bảo trạng thái mới nhất đã được ghi xuống đĩa.

### Lưu trữ cục bộ (`CharacterPreferencesStore`)
Sử dụng **Jetpack DataStore Preferences** (`vpet_modular_character`) lưu 3 khóa JSON:

| Khóa Preferences | Model tương ứng | Nội dung lưu trữ |
|---|---|---|
| `modular_config_json` | `ModularCharacterConfig` | Cấu hình ngoại hình (giữ lại để tương thích ngược khi bật lại tùy chỉnh nhân vật). |
| `vpet_game_save_json` | `GameSaveData` | `coins`, `stats` (`energy`, `hunger`, `mood`, `health`), `unlockedIds`, `inventory`, `equippedBlanketId`, `ownedBlanketIds`. |
| `vpet_notes_json` | `List<PetNote>` | Danh sách ghi chú & lịch nhắc nhở (`id`, `content`, `remindAtMillis`, `isUrgent`, `isCompleted`). |

> **Tương thích nâng cấp tại chỗ (In-place upgrade):** Mọi hàm `fromJsonString(...)` đều có giá trị mặc định an toàn và `try/catch` để người dùng nâng cấp APK từ phiên bản cũ không bao giờ bị crash khi nạp dữ liệu cũ.

---

## 5. Xử lý lỗi & Crash Reporting

`VPetApplication` đăng ký một `Thread.UncaughtExceptionHandler` tùy chỉnh:
- Khi có ngoại lệ chưa được bắt, stack trace (tối đa 4000 ký tự kèm thời gian & tên thread) được ghi ra `filesDir/last_crash.txt` trước khi chuyển tiếp cho handler mặc định của hệ thống.
- Ở lần mở app tiếp theo, `MainActivity` đọc và xóa tệp này qua `VPetApplication.readAndClearCrashReport(this)` rồi hiển thị `AlertDialog` cho phép người dùng sao chép log gửi báo lỗi.
