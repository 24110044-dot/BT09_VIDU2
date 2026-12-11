package com.example.vidu2.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.multipart.MultipartFile;

public class RegisterDTO {

	@NotBlank(message = "Vui lòng nhập tên đăng nhập.")
	@Size(max = 50, message = "Tên đăng nhập không được vượt quá 50 ký tự.")
	private String username;

	@NotBlank(message = "Vui lòng nhập email.")
	@Email(message = "Email không hợp lệ.")
	@Size(max = 150, message = "Email không được vượt quá 150 ký tự.")
	private String email;

	@NotBlank(message = "Vui lòng nhập mật khẩu.")
	private String password;

	@NotBlank(message = "Vui lòng xác nhận mật khẩu.")
	private String confirmPassword;

	@Size(max = 150, message = "Họ tên không được vượt quá 150 ký tự.")
	private String fullName;

	@Size(max = 500, message = "Đường dẫn ảnh không được vượt quá 500 ký tự.")
	private String images;

	private MultipartFile avatarFile;

	public String getUsername() {
		return username;
	}

	public void setUsername(String username) {
		this.username = username;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getPassword() {
		return password;
	}

	public void setPassword(String password) {
		this.password = password;
	}

	public String getConfirmPassword() {
		return confirmPassword;
	}

	public void setConfirmPassword(String confirmPassword) {
		this.confirmPassword = confirmPassword;
	}

	public String getFullName() {
		return fullName;
	}

	public void setFullName(String fullName) {
		this.fullName = fullName;
	}

	public String getImages() {
		return images;
	}

	public void setImages(String images) {
		this.images = images;
	}

	public MultipartFile getAvatarFile() {
		return avatarFile;
	}

	public void setAvatarFile(MultipartFile avatarFile) {
		this.avatarFile = avatarFile;
	}
}
