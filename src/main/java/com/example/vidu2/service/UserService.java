package com.example.vidu2.service;

import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.example.vidu2.dto.AdminUserCreateDTO;
import com.example.vidu2.dto.RegisterDTO;
import com.example.vidu2.dto.UserDTO;
import com.example.vidu2.entity.Role;
import com.example.vidu2.entity.User;
import com.example.vidu2.mapper.UserMapper;
import com.example.vidu2.repository.RoleRepository;
import com.example.vidu2.repository.UserRepository;

@Service
public class UserService {

	private static final String DEFAULT_AVATAR = "/images/avatar-default.png";

	private final UserRepository userRepository;
	private final RoleRepository roleRepository;
	private final PasswordEncoder passwordEncoder;
	private final AvatarStorageService avatarStorageService;
	private final UserMapper userMapper;

	public UserService(
			UserRepository userRepository,
			RoleRepository roleRepository,
			PasswordEncoder passwordEncoder,
			AvatarStorageService avatarStorageService,
			UserMapper userMapper) {
		this.userRepository = userRepository;
		this.roleRepository = roleRepository;
		this.passwordEncoder = passwordEncoder;
		this.avatarStorageService = avatarStorageService;
		this.userMapper = userMapper;
	}

	@Transactional
	public void register(RegisterDTO registration) {
		register(registration, null);
	}

	@Transactional
	public void register(RegisterDTO registration, MultipartFile avatarFile) {
		String username = registration.getUsername().trim();
		String email = registration.getEmail().trim();
		if (userRepository.existsByUsername(username)) {
			throw new UserRegistrationConflictException("username", "Tên đăng nhập đã được sử dụng.");
		}
		if (userRepository.existsByEmail(email)) {
			throw new UserRegistrationConflictException("email", "Email đã được sử dụng.");
		}

		Role userRole = roleRepository.findByName("ROLE_USER")
				.orElseThrow(() -> new IllegalStateException(
						"Không tìm thấy role ROLE_USER trong database CustomLoginDB; cần cấu hình role có sẵn."));

		User user = new User();
		user.setUsername(username);
		user.setEmail(email);
		user.setPassword(passwordEncoder.encode(registration.getPassword()));
		user.setFullName(StringUtils.hasText(registration.getFullName())
				? registration.getFullName().trim()
				: null);
		String avatarPath = StringUtils.hasText(registration.getImages())
				? registration.getImages().trim()
				: DEFAULT_AVATAR;
		if (avatarFile != null && !avatarFile.isEmpty()) {
			avatarPath = avatarStorageService.store(avatarFile);
		}
		user.setImages(avatarPath);
		user.setEnabled(true);
		user.setRole(userRole);
		try {
			userRepository.saveAndFlush(user);
		} catch (DataAccessException exception) {
			cleanupUploadedAvatar(avatarFile, avatarPath, exception);
			throw exception;
		}
	}

	@Transactional(readOnly = true)
	public Page<UserDTO> findUsers(String search, Pageable pageable) {
		String query = search == null ? "" : search.trim();
		Page<User> users = query.isEmpty()
				? userRepository.findAll(pageable)
				: userRepository
						.findByUsernameContainingIgnoreCaseOrEmailContainingIgnoreCaseOrFullNameContainingIgnoreCase(
								query, query, query, pageable);
		return users.map(userMapper::toDto);
	}

	@Transactional
	public void createManagedUser(AdminUserCreateDTO form) {
		String username = form.getUsername().trim();
		String email = form.getEmail().trim();
		if (userRepository.existsByUsername(username)) {
			throw new UserRegistrationConflictException("username", "Tên đăng nhập đã được sử dụng.");
		}
		if (userRepository.existsByEmail(email)) {
			throw new UserRegistrationConflictException("email", "Email đã được sử dụng.");
		}

		Role userRole = findUserRole();
		User user = new User();
		user.setUsername(username);
		user.setEmail(email);
		user.setPassword(passwordEncoder.encode(form.getPassword()));
		user.setFullName(StringUtils.hasText(form.getFullName()) ? form.getFullName().trim() : null);
		user.setImages(DEFAULT_AVATAR);
		user.setEnabled(true);
		user.setRole(userRole);
		userRepository.saveAndFlush(user);
	}

	@Transactional(readOnly = true)
	public UserDTO findAccountForPasswordReset(Long userId) {
		return userMapper.toDto(findAccount(userId));
	}

	@Transactional
	public void updateAccountPassword(Long userId, String password) {
		User user = findAccount(userId);
		user.setPassword(passwordEncoder.encode(password));
		userRepository.saveAndFlush(user);
	}

	@Transactional
	public String updateAvatar(Long userId, MultipartFile avatarFile) {
		User user = userRepository.findById(userId)
				.orElseThrow(() -> new IllegalStateException("Không tìm thấy tài khoản đang đăng nhập."));
		String avatarPath = avatarStorageService.store(avatarFile);
		user.setImages(avatarPath);
		try {
			userRepository.saveAndFlush(user);
		} catch (DataAccessException exception) {
			try {
				avatarStorageService.deleteStoredAvatar(avatarPath);
			} catch (AvatarStorageException cleanupException) {
				exception.addSuppressed(cleanupException);
			}
			throw exception;
		}
		return avatarPath;
	}

	private User findAccount(Long userId) {
		return userRepository.findById(userId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
	}

	private Role findUserRole() {
		return roleRepository.findByName("ROLE_USER")
				.orElseThrow(() -> new IllegalStateException(
						"Không tìm thấy role ROLE_USER trong database CustomLoginDB; cần cấu hình role có sẵn."));
	}

	private void cleanupUploadedAvatar(
			MultipartFile avatarFile,
			String avatarPath,
			DataAccessException originalException) {
		if (avatarFile == null || avatarFile.isEmpty()) {
			return;
		}
		try {
			avatarStorageService.deleteStoredAvatar(avatarPath);
		} catch (AvatarStorageException cleanupException) {
			originalException.addSuppressed(cleanupException);
		}
	}
}
