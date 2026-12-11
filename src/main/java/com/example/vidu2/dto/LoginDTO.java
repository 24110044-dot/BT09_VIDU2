package com.example.vidu2.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginDTO(
		@NotBlank(message = "Vui lòng nhập tên đăng nhập hoặc email.")
		String login,
		@NotBlank(message = "Vui lòng nhập mật khẩu.")
		String password) {
}
