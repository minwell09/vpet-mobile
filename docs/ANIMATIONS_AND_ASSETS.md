# Hệ thống Animation, Asset & Gameplay

Tài liệu này mô tả chi tiết bộ asset **Catgirl 96x96 v3**, ánh xạ animation và cơ chế hoạt động/kinh tế trong ứng dụng.

---

## 1. Cấu trúc Asset

Ứng dụng hiện sử dụng 2 thư mục asset gọn nhẹ trong `app/src/main/assets/`:

1. **`assets/catgirl/`** (~128 KB):
   - `manifest.json`: Siêu dữ liệu chuẩn của bộ `agent-pet-catgirl-96` (`v3.0.0`, canvas `96x96`, `fps: 12`, danh sách 13 animation).
   - `exports/catgirl_<anim>_sheet.png`: 13 dải spritesheet nằm ngang (`frameCount * 96` x `96` px, RGBA 8-bit).
   - `exports/bg_cafe_360x800.png`: Ảnh nền pixel-art quán cafe (`360x800`) hiển thị trên sân khấu `MainScreen`.
2. **`assets/ui_icons/`**:
   - `ui_manifest.json`, `ui_icons.json`, `ui_icons.png`: Bộ 33 icon UI pixel-art (tab, chỉ số, xu, hoạt động, nút đóng, chuông nhắc nhở...) được nạp qua `UiPixelIconRepository`.

---

## 2. Danh sách 13 Animation (`AnimType`)

Tất cả animation đều chạy ở tốc độ **12 FPS** trên khung `96x96`:

| `AnimType` | Key trong manifest | Số frame | Kích thước sheet | Hành vi lặp / Ghi chú | Ngữ cảnh sử dụng |
|---|---|---:|---|---|---|
| `IDLE` | `idle` | 16 | `1536x96` | Lặp liên tục | Trạng thái đứng nghỉ mặc định, hoạt động `Relax` |
| `WALK` | `walk` | 16 | `1536x96` | Lặp liên tục (lật ngang theo hướng) | Tự động đi dạo 2D trên màn hình nổi |
| `JUMP` | `jump` | 14 | `1344x96` | One-shot hoặc lặp khi bay | Nhảy vòng cung tự chủ, nhảy thoát vùng hủy, tiếp đất sau khi ném, chạm pet |
| `WAVE` | `wave` | 14 | `1344x96` | One-shot | Vẫy chào khi chạm pet, hoạt động `Say Hi`, tạm biệt khi pet vui |
| `SWIM` | `swim` | 16 | `1536x96` | **2 pha:** intro `0..5` (lặn), lặp `6..15` (bơi) | Hoạt động `Swim`, hành vi tự chủ buổi tối |
| `WORK_OFFICE` | `work_office` | 16 | `1536x96` | Lặp có thời hạn | Hoạt động `Office Work` (blazer + laptop), tự chủ giờ làm việc |
| `WORK_COOK` | `work_cook` | 16 | `1536x96` | Lặp có thời hạn | Hoạt động `Cooking` (tạp dề hồng + chảo), tự chủ giờ ăn |
| `WORK_DISHES` | `work_dishes` | 16 | `1536x96` | Lặp có thời hạn | Hoạt động `Wash Dishes` (găng tay vàng + bọt xà phòng), tự chủ giờ ăn |
| `TALK` | `talk` | 16 | `1536x96` | One-shot hoặc lặp khi nhắc nhở | Hoạt động `Chat`, bong bóng nhắc nhở ghi chú, chạm pet |
| `CRY` | `cry` | 16 | `1536x96` | One-shot hoặc lặp khi kéo vào vùng hủy | Kéo vào vùng cảnh báo `✕`, tạm biệt khi chỉ số thấp, không đủ xu |
| `HAPPY` | `happy` | 16 | `1536x96` | One-shot | Hoàn thành ghi chú, mua/dùng vật phẩm, chạm pet, sau khi thoát vùng hủy |
| `DANCE` | `dance` | 16 | `1536x96` | Lặp có thời hạn | Hoạt động `Dance`, hành vi tự chủ vui chơi |
| `DRAG` | `drag` | 24 | `2304x96` | Lặp liên tục | Bị nhấc lên kéo đi trên màn hình, đang bay trên không khi bị ném |

---

## 3. Hoạt động (`PetActivity`) & Kinh tế

Người chơi khởi đầu với **500 Coins** và 4 chỉ số (`Energy: 85`, `Hunger: 80`, `Mood: 85`, `Health: 100`, giới hạn `0..100`).

### Các hoạt động chính
| Hoạt động | Animation | Coins | Energy | Hunger | Mood | Health |
|---|---|---:|---:|---:|---:|---:|
| **Office Work** | `WORK_OFFICE` | `+50` | `-15` | `0` | `0` | `0` |
| **Cooking** | `WORK_COOK` | `+30` | `-10` | `+20` | `+5` | `0` |
| **Wash Dishes** | `WORK_DISHES` | `+35` | `-10` | `0` | `0` | `0` |
| **Swim** | `SWIM` | `0` | `-15` | `-5` | `+25` | `+10` |
| **Dance** | `DANCE` | `+10` | `-10` | `-5` | `+25` | `0` |
| **Say Hi** | `WAVE` (one-shot) | `+10` | `0` | `0` | `+15` | `0` |
| **Chat** | `TALK` (one-shot) | `+10` | `0` | `0` | `+15` | `0` |
| **Relax** | `IDLE` | `0` | `+40` | `0` | `+10` | `+10` |

### Cửa hàng vật phẩm tiêu hao (`ShopCatalog`)
- **48 vật phẩm tiêu hao** chia đều 3 nhóm: 16 món ăn Việt (`foodItems`), 16 đồ uống (`drinkItems`), 16 thuốc/chăm sóc sức khỏe (`medicineItems`).
- Khi sử dụng vật phẩm từ túi đồ (`Consumable Bag`), các chỉ số được cộng tương ứng và pet phát animation `HAPPY`.

---

## 4. Trạng thái chức năng Tùy chỉnh nhân vật

Chức năng tùy chỉnh nhân vật (Wardrobe: dáng người, giới tính, màu da, tóc, quần áo, mũ, kính, chăn) hiện đang **tạm tắt ở tầng UI** để đồng bộ với bộ spritesheet pre-rendered `catgirl`:
- `MainSectionTab` chỉ hiển thị `Interact`, `Animations` và `Shop`.
- `ShopSubTab.activeTabs` ẩn `OUTFITS` và `BLANKETS` (`isCustomization = true`).
- `FloatingMiniPanelContent` ẩn phần `Owned Wardrobe` trong tab `Stats`.
- Các model `ModularCharacterConfig` và trường lưu trữ cũ vẫn được giữ nguyên để không làm mất dữ liệu người dùng và sẵn sàng mở lại khi có bộ asset modular mới.
