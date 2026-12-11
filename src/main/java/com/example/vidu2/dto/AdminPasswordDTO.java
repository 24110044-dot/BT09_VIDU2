package com.example.vidu2.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminPasswordDTO {

	@NotBlank(message = "Vui lòng nhập mật khẩu mới.")
	private String password;

	@NotBlank(message = "Vui lòng xác nhận mật khẩu mới.")
	private String confirmPassword;
}
