package com.example.vidu2.controller;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.example.vidu2.dto.AdminPasswordDTO;
import com.example.vidu2.dto.AdminUserCreateDTO;
import com.example.vidu2.service.UserRegistrationConflictException;
import com.example.vidu2.service.UserService;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

	private static final int PAGE_SIZE = 10;

	private final UserService userService;

	public AdminUserController(UserService userService) {
		this.userService = userService;
	}

	@GetMapping
	public String list(
			@RequestParam(name = "q", defaultValue = "") String search,
			@RequestParam(name = "page", defaultValue = "0") int page,
			Model model) {
		model.addAttribute("usersPage", userService.findUsers(
				search, PageRequest.of(Math.max(page, 0), PAGE_SIZE, Sort.by(Sort.Direction.DESC, "id"))));
		model.addAttribute("searchQuery", search.trim());
		return "admin/users/list";
	}

	@GetMapping("/new")
	public String createForm(Model model) {
		model.addAttribute("userForm", new AdminUserCreateDTO());
		return "admin/users/create";
	}

	@PostMapping
	public String create(
			@Valid @ModelAttribute("userForm") AdminUserCreateDTO form,
			BindingResult bindingResult) {
		if (form.getPassword() != null && !form.getPassword().equals(form.getConfirmPassword())) {
			bindingResult.rejectValue("confirmPassword", "password.mismatch", "Mật khẩu xác nhận không khớp.");
		}
		if (bindingResult.hasErrors()) {
			return "admin/users/create";
		}

		try {
			userService.createManagedUser(form);
		} catch (UserRegistrationConflictException exception) {
			bindingResult.rejectValue(exception.getField(), "user.conflict", exception.getMessage());
			return "admin/users/create";
		}
		return "redirect:/admin/users?created=true";
	}

	@GetMapping("/{id}/password")
	public String passwordForm(@PathVariable Long id, Model model) {
		addPasswordFormModel(id, model);
		return "admin/users/password";
	}

	@PostMapping("/{id}/password")
	public String updatePassword(
			@PathVariable Long id,
			@Valid @ModelAttribute("passwordForm") AdminPasswordDTO form,
			BindingResult bindingResult,
			Model model) {
		if (form.getPassword() != null && !form.getPassword().equals(form.getConfirmPassword())) {
			bindingResult.rejectValue("confirmPassword", "password.mismatch", "Mật khẩu xác nhận không khớp.");
		}
		if (bindingResult.hasErrors()) {
			addPasswordTarget(id, model);
			return "admin/users/password";
		}

		userService.updateAccountPassword(id, form.getPassword());
		return "redirect:/admin/users?passwordUpdated=true";
	}

	private void addPasswordFormModel(Long id, Model model) {
		addPasswordTarget(id, model);
		model.addAttribute("passwordForm", new AdminPasswordDTO());
	}

	private void addPasswordTarget(Long id, Model model) {
		model.addAttribute("targetUser", userService.findAccountForPasswordReset(id));
		model.addAttribute("userId", id);
	}
}
