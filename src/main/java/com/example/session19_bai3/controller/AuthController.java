package com.example.session19_bai3.controller;

import com.example.session19_bai3.entity.RefreshToken;
import com.example.session19_bai3.service.RefreshTokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final RefreshTokenService refreshTokenService;

    // Hàm đăng nhập - tạo Refresh Token cho thiết bị
    // Client gửi header "Device-Id" để định danh thiết bị
    @PostMapping("/login")
    public ResponseEntity<?> login(
            @RequestBody Map<String, String> loginRequest,
            @RequestHeader(value = "Device-Id", required = false) String deviceId) {

        // ... logic xác thực username/password (giả sử userId = 1L để demo)
        Long userId = 1L; // Thay bằng userId thực sau khi xác thực

        RefreshToken refreshToken = refreshTokenService.createRefreshToken(userId, deviceId);

        return ResponseEntity.ok(Map.of(
                "message", "Đăng nhập thành công",
                "refreshToken", refreshToken.getToken(),
                "deviceId", refreshToken.getDeviceId() // Trả về deviceId để client lưu lại
        ));
    }

    //  Logout thiết bị hiện tại - chỉ xóa token của thiết bị này
    // Client gửi header "Device-Id" để biết xóa token nào
    @PostMapping("/logout")
    public ResponseEntity<?> logout(
            @RequestHeader("Device-Id") String deviceId,
            @RequestHeader("User-Id") Long userId) { // Hoặc lấy từ JWT token

        refreshTokenService.logoutDevice(userId, deviceId);

        return ResponseEntity.ok(Map.of(
                "message", "Đăng xuất thiết bị hiện tại thành công"
        ));
    }
    //  MỚI: Logout tất cả thiết bị - xóa toàn bộ token của user
    @PostMapping("/logoutAllDevices")
    public ResponseEntity<?> logoutAllDevices(
            @RequestHeader("User-Id") Long userId) { // Hoặc lấy từ JWT token

        refreshTokenService.logoutAllDevices(userId);

        return ResponseEntity.ok(Map.of(
                "message", "Đã đăng xuất khỏi tất cả thiết bị thành công"
        ));
    }

    // Hàm refresh access token bằng refresh token
    @PostMapping("/refresh-token")
    public ResponseEntity<?> refreshToken(@RequestBody Map<String, String> request) {
        String tokenStr = request.get("refreshToken");

        return refreshTokenService.findByToken(tokenStr)
                .map(refreshTokenService::verifyExpiration)
                .map(token -> ResponseEntity.ok(Map.of(
                        "message", "Token mới đã được cấp",
                        "userId", token.getUser().getId()
                        // Thêm access token mới ở đây
                )))
                .orElse(ResponseEntity.badRequest().body(
                        Map.of("error", "Refresh Token không hợp lệ")
                ));
    }
}
