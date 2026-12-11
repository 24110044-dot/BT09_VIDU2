package com.example.vidu2.config;

import java.nio.file.Path;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class AvatarResourceConfig implements WebMvcConfigurer {

	private final String avatarResourceLocation;

	public AvatarResourceConfig(@Value("${app.avatar.storage-dir:uploads/avatars}") String storageDirectory) {
		String location = Path.of(storageDirectory).toAbsolutePath().normalize().toUri().toString();
		this.avatarResourceLocation = location.endsWith("/") ? location : location + "/";
	}

	@Override
	public void addResourceHandlers(ResourceHandlerRegistry registry) {
		registry.addResourceHandler("/uploads/avatars/**")
				.addResourceLocations(avatarResourceLocation);
	}
}
