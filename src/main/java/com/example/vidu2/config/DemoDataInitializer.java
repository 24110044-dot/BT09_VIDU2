package com.example.vidu2.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.example.vidu2.entity.Role;
import com.example.vidu2.entity.User;
import com.example.vidu2.repository.RoleRepository;
import com.example.vidu2.repository.UserRepository;

@Component
@ConditionalOnProperty(name = "app.demo-data.enabled", havingValue = "true", matchIfMissing = true)
public class DemoDataInitializer implements CommandLineRunner {

	private static final Logger logger = LoggerFactory.getLogger(DemoDataInitializer.class);

	private final RoleRepository roleRepository;
	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;

	public DemoDataInitializer(
			RoleRepository roleRepository,
			UserRepository userRepository,
			PasswordEncoder passwordEncoder) {
		this.roleRepository = roleRepository;
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
	}

	@Override
	@Transactional
	public void run(String... args) {
		Role userRole = findOrCreateRole("ROLE_USER");
		Role adminRole = findOrCreateRole("ROLE_ADMIN");
		createDemoUserIfAbsent("user01", "user01@gmail.com", "Nguyễn Hữu Trung",
				"/images/user.png", userRole);
		createDemoUserIfAbsent("admin01", "admin01@gmail.com", "Administrator",
				"/images/avatar-default.png", adminRole);
	}

	private Role findOrCreateRole(String name) {
		return roleRepository.findByName(name).orElseGet(() -> {
			Role role = new Role();
			role.setName(name);
			return roleRepository.save(role);
		});
	}

	private void createDemoUserIfAbsent(
			String username,
			String email,
			String fullName,
			String images,
			Role role) {
		if (userRepository.findByUsername(username).isPresent()
				|| userRepository.findByEmail(email).isPresent()) {
			return;
		}

		User user = new User();
		user.setUsername(username);
		user.setEmail(email);
		user.setPassword(passwordEncoder.encode("123456"));
		user.setFullName(fullName);
		user.setImages(images);
		user.setEnabled(true);
		user.setRole(role);
		userRepository.save(user);
		logger.info("Created demo account '{}' with role '{}'.", username, role.getName());
	}
}
