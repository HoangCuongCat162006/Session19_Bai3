package com.example.session19_bai3.entity;


import jakarta.persistence.*;
import lombok.Data;
import java.time.Instant;

@Entity
@Table(name = "refresh_tokens")
@Data
public class RefreshToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Token string dùng để xác thực
    @Column(nullable = false, unique = true)
    private String token;

    // Liên kết với user nào
    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // ✅ MỚI: Định danh thiết bị tạo ra token này (UUID)
    @Column(name = "device_id", nullable = false)
    private String deviceId;

    // Thời điểm hết hạn
    @Column(nullable = false)
    private Instant expiryDate;
}
