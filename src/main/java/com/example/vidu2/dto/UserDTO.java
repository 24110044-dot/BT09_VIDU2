package com.example.vidu2.dto;

public record UserDTO(
		Long id,
		String username,
		String email,
		String fullName,
		String images,
		String roleName,
		boolean enabled) {
}
