package com.example.vidu2.controller;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;

import jakarta.validation.Valid;

import com.example.vidu2.dto.RegisterDTO;
import com.example.vidu2.repository.UserRepository;
import com.example.vidu2.service.InvalidAvatarException;
import com.example.vidu2.service.UserRegistrationConflictException;
import com.example.vidu2.service.UserService;

@Controller
public class AuthController {

	private final UserService userService;
	private final UserRepository userRepository;

	public AuthController(UserService userService, UserRepository userRepository) {
		this.userService = userService;
		this.userRepository = userRepository;
	}

	@GetMapping("/login")
	public String login() {
		return "auth/login";
	}

	@GetMapping("/register")
	public String registerForm(Model model) {
		model.addAttribute("registerDTO", new RegisterDTO());
		return "auth/register";
	}

	@PostMapping("/register")
	public String register(
			@Valid @ModelAttribute("registerDTO") RegisterDTO registration,
			BindingResult bindingResult) {
		if (registration.getPassword() != null
				&& !registration.getPassword().equals(registration.getConfirmPassword())) {
			bindingResult.rejectValue("confirmPassword", "password.mismatch",
					"Mật khẩu xác nhận không khớp.");
		}
		if (bindingResult.hasErrors()) {
			return "auth/register";
		}

		try {
			userService.register(registration, registration.getAvatarFile());
		} catch (InvalidAvatarException exception) {
			bindingResult.rejectValue("avatarFile", "avatar.invalid", exception.getMessage());
			return "auth/register";
		} catch (UserRegistrationConflictException exception) {
			bindingResult.rejectValue(exception.getField(), "registration.conflict", exception.getMessage());
			return "auth/register";
		} catch (DataIntegrityViolationException exception) {
			if (userRepository.existsByUsername(registration.getUsername().trim())) {
				bindingResult.rejectValue("username", "registration.conflict",
						"Tên đăng nhập đã được sử dụng.");
				return "auth/register";
			}
			if (userRepository.existsByEmail(registration.getEmail().trim())) {
				bindingResult.rejectValue("email", "registration.conflict",
						"Email đã được sử dụng.");
				return "auth/register";
			}
			throw exception;
		}

		return "redirect:/login?registered=true";
	}
}
