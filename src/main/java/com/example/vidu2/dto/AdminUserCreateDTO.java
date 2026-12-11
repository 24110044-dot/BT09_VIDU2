package com.example.vidu2.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminUserCreateDTO {

	@NotBlank(message = "Vui lòng nhập tên đăng nhập.")
	@Size(max = 50, message = "Tên đăng nhập không được vượt quá 50 ký tự.")
	private String username;

	@NotBlank(message = "Vui lòng nhập email.")
	@Email(message = "Email không hợp lệ.")
	@Size(max = 150, message = "Email không được vượt quá 150 ký tự.")
	private String email;

	@Size(max = 150, message = "Họ tên không được vượt quá 150 ký tự.")
	private String fullName;

	@NotBlank(message = "Vui lòng nhập mật khẩu.")
	private String password;

	@NotBlank(message = "Vui lòng xác nhận mật khẩu.")
	private String confirmPassword;
}
