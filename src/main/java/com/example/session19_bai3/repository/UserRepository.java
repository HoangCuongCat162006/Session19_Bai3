package com.example.session19_bai3.repository;


import com.example.session19_bai3.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {
}
