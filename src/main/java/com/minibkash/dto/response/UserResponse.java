package com.minibkash.dto.response;

import com.minibkash.entity.Role;
import com.minibkash.entity.UserStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserResponse {
    private UUID id;
    private String phoneNumber;
    private UserStatus status;
    private Role role;
    private LocalDateTime createdAt;
}
