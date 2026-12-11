package com.example.vidu2.service;

public class UserRegistrationConflictException extends RuntimeException {

	private final String field;

	public UserRegistrationConflictException(String field, String message) {
		super(message);
		this.field = field;
	}

	public String getField() {
		return field;
	}
}
