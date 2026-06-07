# Phần 1 - Phân tích logic

## Phân tích cơ chế hiện tại của RefreshTokenService và RefreshTokenRepository

Trong hệ thống JWT thông thường, `RefreshTokenService` chịu trách nhiệm tạo mới, xác thực, gia hạn và thu hồi Refresh Token, trong khi `RefreshTokenRepository` được sử dụng để lưu trữ và truy vấn dữ liệu Refresh Token trong cơ sở dữ liệu.

Một thiết kế phổ biến hiện nay bao gồm các chức năng:

* Tạo Refresh Token khi người dùng đăng nhập.
* Lưu Refresh Token vào database.
* Kiểm tra thời gian hết hạn của Refresh Token.
* Xóa hoặc vô hiệu hóa Refresh Token khi người dùng đăng xuất.
* Tìm Refresh Token theo giá trị token hoặc theo người dùng.

Ví dụ:

```java
RefreshToken createRefreshToken(Long userId);

Optional<RefreshToken> findByToken(String token);

void deleteByToken(String token);
```

Cơ chế này hoạt động tốt đối với trường hợp người dùng chỉ đăng nhập trên một thiết bị. Tuy nhiên khi người dùng đăng nhập trên nhiều thiết bị khác nhau, nhiều hạn chế bắt đầu xuất hiện.

---

## Đánh giá hiệu quả cơ chế logout hiện tại

Hiện tại hệ thống chỉ thực hiện:

```java
deleteByToken(refreshToken);
```

Điều này đồng nghĩa với việc chỉ Refresh Token hiện tại bị vô hiệu hóa.

Ví dụ:

Người dùng đăng nhập trên:

* Điện thoại Android.
* Máy tính cá nhân.
* Máy tính bảng.

Khi đăng xuất trên điện thoại:

```text
Android      -> Token bị xóa
PC           -> Token vẫn còn hiệu lực
Tablet       -> Token vẫn còn hiệu lực
```

Kết quả là các phiên làm việc còn lại vẫn tiếp tục hoạt động bình thường.

### Ưu điểm

* Đơn giản.
* Dễ triển khai.
* Không ảnh hưởng tới các thiết bị khác.

### Nhược điểm

* Không đáp ứng yêu cầu bảo mật cao.
* Không hỗ trợ đăng xuất toàn bộ thiết bị.
* Khó kiểm soát khi thiết bị bị mất hoặc bị đánh cắp.
* Người dùng không biết còn bao nhiêu phiên đang hoạt động.

---

## Các hạn chế của hệ thống hiện tại

### 1. Không định danh thiết bị

Refresh Token hiện tại không chứa thông tin về thiết bị đã tạo ra nó.

Ví dụ:

```java
id
token
userId
expiryDate
```

Không có:

```java
deviceId
```

Do đó hệ thống không thể xác định:

* Token thuộc điện thoại nào.
* Token thuộc máy tính nào.
* Token thuộc trình duyệt nào.

Khi logout, server chỉ biết token cần xóa mà không biết nó đại diện cho phiên nào.

---

### 2. Không hỗ trợ Logout All Devices

Hiện tại hệ thống chỉ hỗ trợ:

```text
Đăng xuất phiên hiện tại
```

Nhưng chưa hỗ trợ:

```text
Đăng xuất tất cả thiết bị
```

Đây là tính năng rất quan trọng trong các hệ thống:

* Ngân hàng điện tử.
* Thanh toán trực tuyến.
* Thương mại điện tử.
* Mạng xã hội.

Ví dụ:

Người dùng nghi ngờ tài khoản bị lộ.

Họ cần:

```text
Đăng xuất khỏi mọi thiết bị
```

để ngay lập tức vô hiệu hóa toàn bộ Refresh Token.

Hệ thống hiện tại chưa đáp ứng được yêu cầu này.

---

### 3. Không có cơ chế dọn dẹp token hết hạn

Sau khi Refresh Token hết hạn:

```text
expiryDate < thời gian hiện tại
```

token vẫn tiếp tục tồn tại trong database.

Theo thời gian:

```text
100 token
1000 token
10000 token
100000 token
```

dữ liệu dư thừa sẽ ngày càng tăng.

Hậu quả:

* Tốn dung lượng lưu trữ.
* Làm chậm truy vấn.
* Khó quản lý dữ liệu.
* Tăng nguy cơ bảo mật nếu dữ liệu cũ bị khai thác.

---

### 4. Khó quản lý nhiều phiên đăng nhập

Do không có deviceId nên hệ thống không thể:

* Liệt kê danh sách thiết bị đang đăng nhập.
* Hiển thị lịch sử đăng nhập.
* Thu hồi token theo từng thiết bị.
* Phát hiện thiết bị lạ.

Điều này làm giảm khả năng quản lý phiên người dùng.

---

## Đề xuất cải tiến

### 1. Bổ sung deviceId cho Refresh Token

Entity nên được mở rộng như sau:

```java
id
token
userId
deviceId
expiryDate
```

Trong đó:

```java
deviceId
```

là mã định danh duy nhất của mỗi thiết bị hoặc phiên làm việc.

Ví dụ:

```text
Phone   -> UUID-A
Laptop  -> UUID-B
Tablet  -> UUID-C
```

Lợi ích:

* Quản lý chính xác từng phiên đăng nhập.
* Thu hồi token theo từng thiết bị.
* Theo dõi hoạt động của người dùng.
* Hỗ trợ logout linh hoạt.

---

### 2. Hỗ trợ Logout theo thiết bị hiện tại

API:

```http
POST /api/auth/logout
```

Client gửi:

```json
{
  "deviceId": "UUID-A"
}
```

Server sẽ:

1. Tìm Refresh Token theo userId và deviceId.
2. Xóa đúng token của thiết bị đó.
3. Giữ nguyên các phiên khác.

Ví dụ:

```text
Phone   -> Logout
Laptop  -> Vẫn hoạt động
Tablet  -> Vẫn hoạt động
```

Điều này mang lại trải nghiệm tốt hơn cho người dùng.

---

### 3. Hỗ trợ Logout All Devices

API mới:

```http
POST /api/auth/logoutAllDevices
```

Server sẽ:

1. Xác định userId.
2. Tìm toàn bộ Refresh Token của người dùng.
3. Xóa tất cả token liên quan.

Ví dụ:

```text
Phone   -> Logout
Laptop  -> Logout
Tablet  -> Logout
```

Tính năng này đặc biệt quan trọng khi:

* Tài khoản bị nghi ngờ xâm nhập.
* Người dùng đổi mật khẩu.
* Thiết bị bị thất lạc.

---

### 4. Tự động dọn dẹp Refresh Token hết hạn

Bổ sung phương thức:

```java
deleteExpiredTokens();
```

Logic:

1. Tìm tất cả token có thời gian hết hạn nhỏ hơn thời gian hiện tại.
2. Xóa khỏi database.
3. Ghi log số lượng token đã được dọn dẹp.

Ví dụ:

```java
refreshTokenRepository
        .deleteByExpiryDateBefore(Instant.now());
```

Lợi ích:

* Giảm dữ liệu dư thừa.
* Tối ưu hiệu năng hệ thống.
* Giảm nguy cơ bảo mật.
* Dễ quản lý cơ sở dữ liệu.

---

## Tầm quan trọng của deviceId

deviceId là thành phần quan trọng nhất trong mô hình quản lý Refresh Token đa thiết bị.

Nó cho phép hệ thống:

* Phân biệt các phiên đăng nhập khác nhau.
* Logout đúng thiết bị yêu cầu.
* Hỗ trợ logout toàn bộ thiết bị.
* Theo dõi lịch sử đăng nhập.
* Phát hiện thiết bị bất thường.
* Tăng cường bảo mật cho tài khoản người dùng.

Đối với hệ thống thanh toán điện tử có hàng triệu giao dịch mỗi ngày, việc quản lý Refresh Token theo deviceId giúp nâng cao đáng kể khả năng kiểm soát phiên làm việc, giảm rủi ro truy cập trái phép và mang lại trải nghiệm sử dụng an toàn, nhất quán trên nhiều thiết bị.
