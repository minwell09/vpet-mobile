# Kiến trúc Floating Pet Overlay Service

`FloatingPetService` là Android Foreground Service (`foregroundServiceType="specialUse"`) giúp hiển thị nhân vật trực tiếp trên mọi ứng dụng thông qua quyền `SYSTEM_ALERT_WINDOW`.

---

## 1. Hệ thống 5 cửa sổ Overlay

Dịch vụ quản lý tối đa 5 `View` gắn trực tiếp vào `WindowManager` (`TYPE_APPLICATION_OVERLAY`, `PixelFormat.TRANSLUCENT`), dùng chung một `OverlayLifecycleOwner` để chạy Jetpack Compose bên ngoài `Activity`:

1. **`petOverlayView`** (`116.dp x 116.dp`): Cửa sổ chính chứa `ModularCharacterCanvas` trong suốt, xử lý sự kiện cảm ứng (chạm, kéo, ném).
2. **`actionBarView`** (`FloatingActionPillBar`): Thanh pill nổi gồm 5 tab (`Stats | Play | Shop | Bag | Notes`), tự ẩn sau `5.5s` nếu không tương tác.
3. **`miniPanelView`** (`276.dp x 320.dp` — `FloatingMiniPanelContent`): Thẻ nổi đầy đủ chức năng ngay cạnh pet, không cần mở lại `MainActivity`. Tự động bật/tắt `FLAG_NOT_FOCUSABLE` khi nhập ghi chú trong tab `Notes` để mở bàn phím mềm mượt mà.
4. **`speechBubbleView`** (`PetReminderSpeechBubble`): Bong bóng thoại hiện phía trên pet khi đến hạn nhắc nhở ghi chú (`Done` / `Freeze 10m -15 Coins`).
5. **`closeTargetView`** (`DismissTargetView` — Native `View`): Nút tròn `✕` ở giữa cạnh dưới màn hình, chỉ xuất hiện khi người dùng kéo pet.

---

## 2. Máy trạng thái & Tương tác

```mermaid
stateDiagram-v2
    [*] --> IDLE
    IDLE --> WALK: Tự chủ 2D Roam
    IDLE --> JUMP: Tự chủ Playful Hop
    IDLE --> TIMED_ACTIVITY: Chọn Play hoặc tự chủ theo giờ
    IDLE --> WAVE: Chạm mở Action Bar

    IDLE --> DRAG: Kéo vượt touchSlop
    WALK --> DRAG: Kéo vượt touchSlop
    TIMED_ACTIVITY --> DRAG: Kéo vượt touchSlop

    DRAG --> CRY_RESIST: Vào vùng cảnh báo nút X (<= 150dp)
    CRY_RESIST --> ESCAPE_JUMP: Thả tay ở vùng cảnh báo -> JUMP -> HAPPY
    CRY_RESIST --> DISMISS_ZONE: Vào vùng hủy (<= 56dp)
    DISMISS_ZONE --> FAREWELL: Thả tay -> CRY (chỉ số thấp) hoặc WAVE (chỉ số tốt)
    FAREWELL --> [*]: Kết thúc 1 chu kỳ -> cleanupAllOverlayViews & stopSelf

    DRAG --> THROW_FLIGHT: Thả tay tốc độ >= 800 px/s (DRAG + trọng lực/nảy)
    THROW_FLIGHT --> JUMP: Chạm đáy hoặc dừng -> JUMP one-shot
    DRAG --> IDLE: Thả tay tốc độ chậm

    IDLE --> TALK_REMINDER: Đến hạn ghi chú (-10 Coins)
    TALK_REMINDER --> HAPPY: Nhấn Done
    TALK_REMINDER --> IDLE: Nhấn Freeze 10m (-15 Coins)

    ESCAPE_JUMP --> IDLE
    JUMP --> IDLE
    HAPPY --> IDLE
    WAVE --> IDLE
    WALK --> IDLE
    TIMED_ACTIVITY --> IDLE
```

---

## 3. Vật lý kéo, ném & cơ chế chống lỡ tay tắt

- **Vật lý ném (`VelocityTracker`)**:
  - Khi thả tay với vận tốc `>= 800 px/s` (giới hạn tối đa `3200 px/s`), pet chuyển sang vòng lặp vật lý `16 ms/tick` với trọng lực `2200 px/s²`, lực cản không khí `0.988/tick` và hệ số nảy cạnh màn hình (`0.68` hai bên, `0.55` cạnh trên).
  - Khi chạm đáy màn hình hoặc giảm tốc, pet phát 1 chu kỳ `JUMP` rồi trở về `IDLE`.
- **Vùng kháng cự nút `✕` (3 giai đoạn)**:
  - **Warning Zone (`<= 150dp`)**: Pet chuyển sang animation `CRY`, rung nhẹ và bị đẩy lệch ra `14dp` ngược hướng nút `✕`. Nếu người dùng thả tay tại đây, pet nhảy vòng cung (`JUMP`) về giữa màn hình rồi ăn mừng (`HAPPY`).
  - **Dismiss Zone (`<= 56dp`)**: Nút `✕` phóng to đỏ rực. Nếu thả tay, dịch vụ khóa tương tác, phát 1 chu kỳ tạm biệt (`CRY` nếu `mood < 50 || hunger < 40 || health < 40`, ngược lại `WAVE`), sau đó gọi `cleanupAllOverlayViews()` xóa sạch mọi cửa sổ qua `removeViewImmediate` trước khi `stopForeground` & `stopSelf`.

---

## 4. Hành vi tự chủ & Tiết kiệm pin

- **Vòng lặp tự chủ (`startAutonomousBehaviorLoop`)**: Cứ mỗi `4–8 giây` khi pet đang `IDLE` và không mở panel/bong bóng:
  - Giờ làm việc (`9–11h`, `14–17h`): có xác suất tự làm việc (`WORK_OFFICE`).
  - Giờ ăn (`11–13h`, `18–20h`): có xác suất tự nấu ăn (`WORK_COOK`) hoặc rửa bát (`WORK_DISHES`).
  - Buổi tối (`20–23h30`): có xác suất nhảy múa (`DANCE`) hoặc bơi (`SWIM`).
  - Nếu `mood < 35` hoặc `hunger < 35`: có xác suất khóc (`CRY`).
  - Mặc định xen kẽ giữa đi dạo 2D (`WALK`), nhảy (`JUMP`), nhảy múa (`DANCE`), vẫy chào (`WAVE`) và vui vẻ (`HAPPY`).
- **Tối ưu pin khi tắt màn hình**:
  - Đăng ký `BroadcastReceiver` lắng nghe `ACTION_SCREEN_OFF` và `ACTION_SCREEN_ON`.
  - Khi màn hình tắt: dừng toàn bộ coroutine đi dạo, tự chủ, nhắc nhở và đặt `isScreenOn = false` để tạm dừng hoàn toàn vòng lặp tick của `ModularCharacterCanvas`.
  - Khi màn hình bật lại: tự động khôi phục các vòng lặp hoạt động.
