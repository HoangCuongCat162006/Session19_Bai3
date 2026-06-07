package com.example.session19_bai3.repository;


import com.example.session19_bai3.entity.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import java.time.Instant;
import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    // Tìm token theo giá trị chuỗi token
    Optional<RefreshToken> findByToken(String token);

    //  MỚI: Tìm token theo userId và deviceId (logout thiết bị cụ thể)
    Optional<RefreshToken> findByUserIdAndDeviceId(Long userId, String deviceId);

    //  MỚI: Xóa TẤT CẢ token của một user (logout all devices)
    @Modifying
    @Query("DELETE FROM RefreshToken rt WHERE rt.user.id = :userId")
    void deleteAllByUserId(Long userId);

    // MỚI: Xóa các token đã hết hạn (dọn dẹp định kỳ)
    @Modifying
    @Query("DELETE FROM RefreshToken rt WHERE rt.expiryDate < :now")
    void deleteAllExpiredTokens(Instant now);
}
