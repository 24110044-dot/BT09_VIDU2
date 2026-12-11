package com.example.vidu2.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.vidu2.security.CustomUserDetails;
import com.example.vidu2.service.InvalidAvatarException;
import com.example.vidu2.service.UserService;

@Controller
public class ProfileController {

	private final UserService userService;

	public ProfileController(UserService userService) {
		this.userService = userService;
	}

	@PostMapping("/profile/avatar")
	public String updateAvatar(
			@AuthenticationPrincipal CustomUserDetails currentUser,
			@RequestParam("avatarFile") MultipartFile avatarFile,
			RedirectAttributes redirectAttributes) {
		if (avatarFile == null || avatarFile.isEmpty()) {
			redirectAttributes.addFlashAttribute("avatarError", "Hãy chọn ảnh PNG hoặc JPEG trước khi lưu.");
			return "redirect:/";
		}

		try {
			String avatarPath = userService.updateAvatar(currentUser.getId(), avatarFile);
			currentUser.updateImages(avatarPath);
			redirectAttributes.addFlashAttribute("avatarSuccess", "Cập nhật ảnh đại diện thành công.");
		} catch (InvalidAvatarException exception) {
			redirectAttributes.addFlashAttribute("avatarError", exception.getMessage());
		}
		return "redirect:/";
	}
}
