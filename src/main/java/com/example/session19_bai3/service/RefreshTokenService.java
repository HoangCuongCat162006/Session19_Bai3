package com.example.session19_bai3.service;

import com.example.session19_bai3.entity.RefreshToken;
import com.example.session19_bai3.repository.RefreshTokenRepository;
import com.example.session19_bai3.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.example.session19_bai3.entity.User;
import com.example.session19_bai3.repository.UserRepository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    @Value("${app.refresh-token.expiration-ms}")
    private Long refreshTokenDurationMs;

    private final RefreshTokenRepository refreshTokenRepository;
    private final UserRepository userRepository;

    // Hàm tạo Refresh Token mới khi user đăng nhập
    // deviceId có thể do client gửi lên (từ header), hoặc tự sinh UUID mới
    @Transactional
    public RefreshToken createRefreshToken(Long userId, String deviceId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User không tồn tại: " + userId));

        // Nếu client không gửi deviceId, tự sinh UUID mới
        String resolvedDeviceId = (deviceId != null && !deviceId.isBlank())
                ? deviceId
                : UUID.randomUUID().toString();

        // Kiểm tra nếu thiết bị này đã có token → cập nhật lại thay vì tạo mới
        Optional<RefreshToken> existingToken =
                refreshTokenRepository.findByUserIdAndDeviceId(userId, resolvedDeviceId);

        RefreshToken refreshToken = existingToken.orElse(new RefreshToken());
        refreshToken.setUser(user);
        refreshToken.setDeviceId(resolvedDeviceId);
        refreshToken.setToken(UUID.randomUUID().toString()); // Tạo chuỗi token ngẫu nhiên
        refreshToken.setExpiryDate(Instant.now().plusMillis(refreshTokenDurationMs));

        return refreshTokenRepository.save(refreshToken);
    }

    // Hàm kiểm tra token còn hạn không
    public RefreshToken verifyExpiration(RefreshToken token) {
        if (token.getExpiryDate().isBefore(Instant.now())) {
            refreshTokenRepository.delete(token);
            throw new RuntimeException("Refresh Token đã hết hạn. Vui lòng đăng nhập lại.");
        }
        return token;
    }

    // Hàm tìm token theo chuỗi token
    public Optional<RefreshToken> findByToken(String token) {
        return refreshTokenRepository.findByToken(token);
    }

    //  MỚI: Logout thiết bị cụ thể - xóa token theo userId + deviceId
    @Transactional
    public void logoutDevice(Long userId, String deviceId) {
        refreshTokenRepository.findByUserIdAndDeviceId(userId, deviceId)
                .ifPresent(refreshTokenRepository::delete);
    }

    //  MỚI: Logout tất cả thiết bị - xóa toàn bộ token của user
    @Transactional
    public void logoutAllDevices(Long userId) {
        refreshTokenRepository.deleteAllByUserId(userId);
    }

    //  MỚI: Dọn dẹp token hết hạn (gọi từ Scheduled task hoặc thủ công)
    // Ý tưởng: đặt @Scheduled(cron = "0 0 3 * * *") ở một lớp CleanupService
    // để chạy lúc 3 giờ sáng mỗi ngày
    @Transactional
    public void cleanExpiredTokens() {
        refreshTokenRepository.deleteAllExpiredTokens(Instant.now());
        System.out.println("✅ Đã dọn dẹp Refresh Token hết hạn lúc: " + Instant.now());
    }
}
