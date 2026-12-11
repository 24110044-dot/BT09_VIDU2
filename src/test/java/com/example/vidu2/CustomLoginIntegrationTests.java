package com.example.vidu2;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.imageio.ImageIO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import jakarta.validation.Validator;

import com.example.vidu2.dto.LoginDTO;
import com.example.vidu2.dto.RegisterDTO;
import com.example.vidu2.entity.Role;
import com.example.vidu2.entity.User;
import com.example.vidu2.mapper.UserMapper;
import com.example.vidu2.repository.RoleRepository;
import com.example.vidu2.repository.UserRepository;
import com.example.vidu2.security.CustomUserDetailsService;
import com.example.vidu2.service.UserService;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CustomLoginIntegrationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private RoleRepository roleRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private CustomUserDetailsService userDetailsService;

	@Autowired
	private UserMapper userMapper;

	@Autowired
	private UserService userService;

	@Autowired
	private Validator validator;

	private Role userRole;
	private Role adminRole;

	@BeforeEach
	void setUp() {
		userRepository.deleteAll();
		roleRepository.deleteAll();
		userRole = saveRole("ROLE_USER");
		adminRole = saveRole("ROLE_ADMIN");
		saveUser("user01", "user01@gmail.com", "Nguyễn Hữu Trung", userRole, true);
		saveUser("admin01", "admin01@gmail.com", "Administrator", adminRole, true);
		saveUser("disabled01", "disabled01@gmail.com", "Disabled", userRole, false);
	}

	@org.junit.jupiter.api.Test
	void rendersPublicLoginPage() throws Exception {
		mockMvc.perform(get("/login"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Username hoặc Email")))
				.andExpect(content().string(containsString("name=\"login\"")))
				.andExpect(content().string(containsString("name=\"password\"")))
				.andExpect(content().string(containsString("Welcome")))
				.andExpect(content().string(containsString("Back!")))
				.andExpect(content().string(containsString("public-shell")))
				.andExpect(content().string(containsString("Đăng ký ngay")));
	}

	@org.junit.jupiter.api.Test
	void rendersPublicRegistrationPage() throws Exception {
		mockMvc.perform(get("/register"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Tạo tài khoản")))
				.andExpect(content().string(containsString("name=\"username\"")))
				.andExpect(content().string(containsString("name=\"email\"")))
				.andExpect(content().string(containsString("name=\"confirmPassword\"")))
				.andExpect(content().string(containsString("name=\"avatarFile\"")))
				.andExpect(content().string(containsString("enctype=\"multipart/form-data\"")))
				.andExpect(content().string(containsString("name=\"_csrf\"")))
				.andExpect(content().string(containsString("Join The")))
				.andExpect(content().string(containsString("Crew!")))
				.andExpect(content().string(containsString("public-header")))
				.andExpect(content().string(containsString("Đăng nhập")));
	}

	@org.junit.jupiter.api.Test
	void loginDtoRequiresLoginAndPassword() {
		org.junit.jupiter.api.Assertions.assertEquals(2, validator.validate(new LoginDTO("", "")).size());
	}

	@org.junit.jupiter.api.Test
	void registersNewUserWithBcryptAndUserRoleIgnoringSubmittedPrivileges() throws Exception {
		mockMvc.perform(post("/register")
						.with(csrf())
						.param("username", "newuser")
						.param("email", "newuser@example.com")
						.param("password", "NewPassw0rd!")
						.param("confirmPassword", "NewPassw0rd!")
						.param("fullName", "New User")
						.param("role", "ROLE_ADMIN")
						.param("enabled", "false"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login?registered=true"));

		User registered = userRepository.findByUsername("newuser").orElseThrow();
		org.junit.jupiter.api.Assertions.assertTrue(registered.isEnabled());
		org.junit.jupiter.api.Assertions.assertEquals("ROLE_USER", registered.getRole().getName());
		org.junit.jupiter.api.Assertions.assertEquals("/images/avatar-default.png", registered.getImages());
		org.junit.jupiter.api.Assertions.assertTrue(registered.getPassword().startsWith("$2"));
		org.junit.jupiter.api.Assertions.assertTrue(passwordEncoder.matches("NewPassw0rd!", registered.getPassword()));

		mockMvc.perform(get("/login").param("registered", "true"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Đăng ký tài khoản thành công")));
	}

	@org.junit.jupiter.api.Test
	void registersWithUploadedAvatarAndServesSanitizedImage() throws Exception {
		mockMvc.perform(multipart("/register")
						.file(createPngAvatar())
						.with(csrf())
						.param("username", "avataruser")
						.param("email", "avataruser@example.com")
						.param("password", "NewPassw0rd!")
						.param("confirmPassword", "NewPassw0rd!")
						.param("fullName", "Avatar User"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login?registered=true"));

		String avatarPath = userRepository.findByUsername("avataruser").orElseThrow().getImages();
		org.junit.jupiter.api.Assertions.assertTrue(avatarPath.matches("/uploads/avatars/[a-f0-9-]+\\.png"));
		mockMvc.perform(get(avatarPath))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith(MediaType.IMAGE_PNG));
	}

	@org.junit.jupiter.api.Test
	void rejectsNonImageAvatarDuringRegistration() throws Exception {
		MockMultipartFile invalidAvatar = new MockMultipartFile(
				"avatarFile", "avatar.txt", MediaType.TEXT_PLAIN_VALUE, "not an image".getBytes());
		mockMvc.perform(multipart("/register")
						.file(invalidAvatar)
						.with(csrf())
						.param("username", "invalidavatar")
						.param("email", "invalidavatar@example.com")
						.param("password", "NewPassw0rd!")
						.param("confirmPassword", "NewPassw0rd!"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Ảnh phải là PNG hoặc JPEG hợp lệ")))
				.andExpect(content().string(org.hamcrest.Matchers.not(containsString("not an image"))));
		org.junit.jupiter.api.Assertions.assertFalse(userRepository.existsByUsername("invalidavatar"));
	}

	@org.junit.jupiter.api.Test
	void authenticatedUserCanChangeAvatarAndSessionShowsNewImage() throws Exception {
		MockHttpSession session = login("user01");
		mockMvc.perform(multipart("/profile/avatar")
						.file(createPngAvatar())
						.session(session)
						.with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/"));

		String avatarPath = userRepository.findByUsername("user01").orElseThrow().getImages();
		org.junit.jupiter.api.Assertions.assertTrue(avatarPath.startsWith("/uploads/avatars/"));
		mockMvc.perform(get("/").session(session))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString(avatarPath)))
				.andExpect(content().string(containsString("Cập nhật ảnh đại diện thành công")));
		mockMvc.perform(get(avatarPath))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith(MediaType.IMAGE_PNG));
	}

	@org.junit.jupiter.api.Test
	void rejectsDuplicateUsernameAndEmailWithoutCreatingAnotherAccount() throws Exception {
		mockMvc.perform(post("/register")
						.with(csrf())
						.param("username", "user01")
						.param("email", "another@example.com")
						.param("password", "NewPassw0rd!")
						.param("confirmPassword", "NewPassw0rd!"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Tên đăng nhập đã được sử dụng")))
				.andExpect(content().string(org.hamcrest.Matchers.not(containsString("NewPassw0rd!"))));
		org.junit.jupiter.api.Assertions.assertFalse(userRepository.existsByEmail("another@example.com"));

		mockMvc.perform(post("/register")
						.with(csrf())
						.param("username", "anotheruser")
						.param("email", "user01@gmail.com")
						.param("password", "NewPassw0rd!")
						.param("confirmPassword", "NewPassw0rd!"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Email đã được sử dụng")));
		org.junit.jupiter.api.Assertions.assertFalse(userRepository.existsByUsername("anotheruser"));
	}

	@org.junit.jupiter.api.Test
	void rejectsInvalidEmailBlankUsernameAndPasswordAndOversizedFields() throws Exception {
		mockMvc.perform(post("/register")
						.with(csrf())
						.param("username", "")
						.param("email", "not-an-email")
						.param("password", "")
						.param("confirmPassword", "")
						.param("fullName", "x".repeat(151))
						.param("images", "x".repeat(501)))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Vui lòng nhập tên đăng nhập")))
				.andExpect(content().string(containsString("Email không hợp lệ")))
				.andExpect(content().string(containsString("Vui lòng nhập mật khẩu")))
				.andExpect(content().string(containsString("Họ tên không được vượt quá 150 ký tự")))
				.andExpect(content().string(containsString("Đường dẫn ảnh không được vượt quá 500 ký tự")));
		org.junit.jupiter.api.Assertions.assertFalse(userRepository.existsByUsername(""));
	}

	@org.junit.jupiter.api.Test
	void rejectsPasswordConfirmationMismatchWithoutEchoingEitherPassword() throws Exception {
		mockMvc.perform(post("/register")
						.with(csrf())
						.param("username", "mismatch")
						.param("email", "mismatch@example.com")
						.param("password", "SecretPassw0rd!")
						.param("confirmPassword", "DifferentPassw0rd!")
						.param("fullName", "Mismatch User"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Mật khẩu xác nhận không khớp")))
				.andExpect(content().string(org.hamcrest.Matchers.not(containsString("SecretPassw0rd!"))))
				.andExpect(content().string(org.hamcrest.Matchers.not(containsString("DifferentPassw0rd!"))));
		org.junit.jupiter.api.Assertions.assertFalse(userRepository.existsByUsername("mismatch"));
	}

	@org.junit.jupiter.api.Test
	void reportsMissingUserRoleWithoutCreatingItOrSavingTheAccount() {
		userRepository.deleteAll();
		roleRepository.delete(userRole);

		RegisterDTO registration = new RegisterDTO();
		registration.setUsername("missingrole");
		registration.setEmail("missingrole@example.com");
		registration.setPassword("NewPassw0rd!");
		registration.setConfirmPassword("NewPassw0rd!");

		IllegalStateException exception = org.junit.jupiter.api.Assertions.assertThrows(
				IllegalStateException.class, () -> userService.register(registration));
		org.junit.jupiter.api.Assertions.assertTrue(exception.getMessage().contains("ROLE_USER"));
		org.junit.jupiter.api.Assertions.assertTrue(roleRepository.findByName("ROLE_USER").isEmpty());
		org.junit.jupiter.api.Assertions.assertFalse(userRepository.existsByUsername("missingrole"));
	}

	@ParameterizedTest
	@ValueSource(strings = { "newuser", "newuser@example.com" })
	void canLogInWithNewlyRegisteredUsernameOrEmail(String login) throws Exception {
		mockMvc.perform(post("/register")
						.with(csrf())
						.param("username", "newuser")
						.param("email", "newuser@example.com")
						.param("password", "NewPassw0rd!")
						.param("confirmPassword", "NewPassw0rd!")
						.param("fullName", "New User")
						.param("images", "/images/user.png"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login?registered=true"));

		mockMvc.perform(post("/login")
						.with(csrf())
						.param("login", login)
						.param("password", "NewPassw0rd!"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/"));
	}

	@ParameterizedTest
	@ValueSource(strings = { "user01", "user01@gmail.com" })
	void logsInUsingUsernameOrEmailAndRendersPrincipal(String login) throws Exception {
		MvcResult result = mockMvc.perform(post("/login")
						.with(csrf())
						.param("login", login)
						.param("password", "Passw0rd!"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/"))
				.andReturn();

		MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
		mockMvc.perform(get("/").session(session))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Nguyễn Hữu Trung")))
				.andExpect(content().string(containsString("user01@gmail.com")))
				.andExpect(content().string(containsString("/images/avatar-default.png")))
				.andExpect(content().string(containsString("ROLE_USER")))
				.andExpect(content().string(containsString("data-bs-toggle=\"dropdown\"")))
				.andExpect(content().string(containsString("class=\"dropdown-menu dropdown-menu-end app-account-menu\"")))
				.andExpect(content().string(containsString("data-app-link=\"/\"")))
				.andExpect(content().string(containsString("action=\"/profile/avatar\"")))
				.andExpect(content().string(containsString("name=\"avatarFile\"")))
				.andExpect(content().string(org.hamcrest.Matchers.not(containsString("data-app-link=\"/admin\""))))
				.andExpect(content().string(containsString("method=\"post\"")));
	}

	@ParameterizedTest
	@ValueSource(strings = { "missing-user", "missing@example.com", "disabled01" })
	void rejectsInvalidMissingOrDisabledCredentials(String login) throws Exception {
		String password = "disabled01".equals(login) ? "Passw0rd!" : "wrong-password";
		mockMvc.perform(post("/login")
						.with(csrf())
						.param("login", login)
						.param("password", password))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login?error=true"));
	}

	@org.junit.jupiter.api.Test
	void rejectsIncorrectPasswordForAnExistingUser() throws Exception {
		mockMvc.perform(post("/login")
						.with(csrf())
						.param("login", "user01")
						.param("password", "wrong-password"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login?error=true"));
	}

	@org.junit.jupiter.api.Test
	void userCanAccessHomeButCannotAccessAdmin() throws Exception {
		MockHttpSession session = login("user01");
		mockMvc.perform(get("/").session(session))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Quyền truy cập")))
				.andExpect(content().string(containsString("application-shell")));
		mockMvc.perform(get("/admin").session(session)).andExpect(status().isForbidden());
	}

	@org.junit.jupiter.api.Test
	void adminCanAccessHomeAndDashboard() throws Exception {
		MockHttpSession session = login("admin01@gmail.com");
		mockMvc.perform(get("/").session(session)).andExpect(status().isOk());
		mockMvc.perform(get("/admin").session(session))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Administrator")))
				.andExpect(content().string(containsString("admin01@gmail.com")))
				.andExpect(content().string(containsString("ROLE_ADMIN")))
				.andExpect(content().string(containsString("data-app-link=\"/admin\"")))
				.andExpect(content().string(containsString("ADMIN WORKSPACE")))
				.andExpect(content().string(containsString("Quản lý người dùng")))
				.andExpect(content().string(containsString("href=\"/admin/users\"")));
	}

	@org.junit.jupiter.api.Test
	void adminCanBrowseAllRealAccountsAndSearchByEmail() throws Exception {
		MockHttpSession session = login("admin01");
		User currentAdmin = userRepository.findByUsername("admin01").orElseThrow();
		User otherAdmin = saveUser("admin02", "admin02@gmail.com", "Other Administrator", adminRole, true);
		mockMvc.perform(get("/admin/users").session(session))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Người dùng")))
				.andExpect(content().string(containsString("user01@gmail.com")))
				.andExpect(content().string(containsString("admin01@gmail.com")))
				.andExpect(content().string(containsString("ROLE_ADMIN")))
				.andExpect(content().string(containsString("name=\"q\"")))
				.andExpect(content().string(containsString(
						"href=\"/admin/users/" + otherAdmin.getId() + "/password\"")))
				.andExpect(content().string(containsString(
						"href=\"/admin/users/" + currentAdmin.getId() + "/password\"")))
				.andExpect(content().string(org.hamcrest.Matchers.not(containsString("Chỉnh sửa"))));

		mockMvc.perform(get("/admin/users").param("q", "user01@gmail.com").session(session))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("user01@gmail.com")))
				.andExpect(content().string(org.hamcrest.Matchers.not(
						containsString("<td class=\"admin-user-email\">admin01@gmail.com</td>"))));
	}

	@org.junit.jupiter.api.Test
	void userCannotAccessAdminUserManagement() throws Exception {
		MockHttpSession session = login("user01");
		mockMvc.perform(get("/admin/users").session(session)).andExpect(status().isForbidden());
		mockMvc.perform(get("/admin/users/new").session(session)).andExpect(status().isForbidden());
	}

	@org.junit.jupiter.api.Test
	void adminUserFormsRenderWithCsrfAndExistingAccountData() throws Exception {
		MockHttpSession session = login("admin01");
		User user = userRepository.findByUsername("user01").orElseThrow();
		mockMvc.perform(get("/admin/users/new").session(session))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Tạo tài khoản")))
				.andExpect(content().string(containsString("name=\"_csrf\"")))
				.andExpect(content().string(containsString("ROLE_USER")));
		mockMvc.perform(get("/admin/users/{id}/edit", user.getId()).session(session))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/admin/users/{id}/password", user.getId()).session(session))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Mật khẩu mới")))
				.andExpect(content().string(containsString("name=\"_csrf\"")));
	}

	@org.junit.jupiter.api.Test
	void adminCreatesOnlyUserRoleAccountWithBcryptPassword() throws Exception {
		MockHttpSession session = login("admin01");
		mockMvc.perform(post("/admin/users")
						.session(session)
						.with(csrf())
						.param("username", "manageduser")
						.param("email", "manageduser@example.com")
						.param("fullName", "Managed User")
						.param("password", "ManagedPassw0rd!")
						.param("confirmPassword", "ManagedPassw0rd!")
						.param("role", "ROLE_ADMIN"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/users?created=true"));

		User created = userRepository.findByUsername("manageduser").orElseThrow();
		org.junit.jupiter.api.Assertions.assertEquals("ROLE_USER", created.getRole().getName());
		org.junit.jupiter.api.Assertions.assertTrue(created.isEnabled());
		org.junit.jupiter.api.Assertions.assertEquals("/images/avatar-default.png", created.getImages());
		org.junit.jupiter.api.Assertions.assertTrue(passwordEncoder.matches("ManagedPassw0rd!", created.getPassword()));
		org.junit.jupiter.api.Assertions.assertNotEquals("ManagedPassw0rd!", created.getPassword());
	}

	@org.junit.jupiter.api.Test
	void adminCreateRejectsDuplicateUsernameAndEmail() throws Exception {
		MockHttpSession session = login("admin01");
		mockMvc.perform(post("/admin/users")
						.session(session)
						.with(csrf())
						.param("username", "user01")
						.param("email", "unique@example.com")
						.param("password", "ManagedPassw0rd!")
						.param("confirmPassword", "ManagedPassw0rd!"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Tên đăng nhập đã được sử dụng")))
				.andExpect(content().string(org.hamcrest.Matchers.not(containsString("ManagedPassw0rd!"))));
		org.junit.jupiter.api.Assertions.assertFalse(userRepository.existsByEmail("unique@example.com"));

		mockMvc.perform(post("/admin/users")
						.session(session)
						.with(csrf())
						.param("username", "anothermanaged")
						.param("email", "user01@gmail.com")
						.param("password", "ManagedPassw0rd!")
						.param("confirmPassword", "ManagedPassw0rd!"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Email đã được sử dụng")));
		org.junit.jupiter.api.Assertions.assertFalse(userRepository.existsByUsername("anothermanaged"));
	}

	@org.junit.jupiter.api.Test
	void adminCanViewAccountDetailsButCannotEditThem() throws Exception {
		MockHttpSession session = login("admin01");
		User user = userRepository.findByUsername("user01").orElseThrow();
		String originalEmail = user.getEmail();
		String originalName = user.getFullName();
		mockMvc.perform(post("/admin/users/{id}/edit", user.getId())
						.session(session)
						.with(csrf())
						.param("username", "renameduser")
						.param("email", "renamed@example.com")
						.param("fullName", "Renamed User"))
				.andExpect(status().isNotFound());
		User unchanged = userRepository.findById(user.getId()).orElseThrow();
		org.junit.jupiter.api.Assertions.assertEquals("user01", unchanged.getUsername());
		org.junit.jupiter.api.Assertions.assertEquals(originalEmail, unchanged.getEmail());
		org.junit.jupiter.api.Assertions.assertEquals(originalName, unchanged.getFullName());
	}

	@org.junit.jupiter.api.Test
	void adminCanResetPasswordsForUsersOtherAdminsAndSelf() throws Exception {
		MockHttpSession session = login("admin01");
		User user = userRepository.findByUsername("user01").orElseThrow();
		mockMvc.perform(post("/admin/users/{id}/password", user.getId())
						.session(session)
						.with(csrf())
						.param("password", "ResetPassw0rd!")
						.param("confirmPassword", "ResetPassw0rd!"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/users?passwordUpdated=true"));

		User updated = userRepository.findById(user.getId()).orElseThrow();
		org.junit.jupiter.api.Assertions.assertTrue(passwordEncoder.matches("ResetPassw0rd!", updated.getPassword()));
		org.junit.jupiter.api.Assertions.assertNotEquals("ResetPassw0rd!", updated.getPassword());

		User otherAdmin = saveUser("admin02", "admin02@gmail.com", "Other Administrator", adminRole, true);
		mockMvc.perform(get("/admin/users/{id}/password", otherAdmin.getId()).session(session))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("admin02@gmail.com")))
				.andExpect(content().string(containsString("ROLE_ADMIN")));
		mockMvc.perform(post("/admin/users/{id}/password", otherAdmin.getId())
						.session(session)
						.with(csrf())
						.param("password", "OtherAdminPassw0rd!")
						.param("confirmPassword", "OtherAdminPassw0rd!"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/users?passwordUpdated=true"));
		org.junit.jupiter.api.Assertions.assertTrue(passwordEncoder.matches(
				"OtherAdminPassw0rd!",
				userRepository.findById(otherAdmin.getId()).orElseThrow().getPassword()));

		User admin = userRepository.findByUsername("admin01").orElseThrow();
		String originalAdminPassword = admin.getPassword();
		mockMvc.perform(get("/admin/users/{id}/password", admin.getId()).session(session))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("admin01@gmail.com")));
		mockMvc.perform(post("/admin/users/{id}/password", admin.getId())
						.session(session)
						.with(csrf())
						.param("password", "NewAdminPassw0rd!")
						.param("confirmPassword", "NewAdminPassw0rd!"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/users?passwordUpdated=true"));
		String updatedAdminPassword = userRepository.findById(admin.getId()).orElseThrow().getPassword();
		org.junit.jupiter.api.Assertions.assertTrue(passwordEncoder.matches(
				"NewAdminPassw0rd!", updatedAdminPassword));
		org.junit.jupiter.api.Assertions.assertNotEquals(originalAdminPassword, updatedAdminPassword);
	}

	@org.junit.jupiter.api.Test
	void adminPasswordResetRejectsMismatchWithoutEchoingPasswords() throws Exception {
		MockHttpSession session = login("admin01");
		User user = userRepository.findByUsername("user01").orElseThrow();
		String oldPassword = user.getPassword();
		mockMvc.perform(post("/admin/users/{id}/password", user.getId())
						.session(session)
						.with(csrf())
						.param("password", "SecretPassw0rd!")
						.param("confirmPassword", "DifferentPassw0rd!"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Mật khẩu xác nhận không khớp")))
				.andExpect(content().string(org.hamcrest.Matchers.not(containsString("SecretPassw0rd!"))))
				.andExpect(content().string(org.hamcrest.Matchers.not(containsString("DifferentPassw0rd!"))));
		org.junit.jupiter.api.Assertions.assertEquals(oldPassword,
				userRepository.findById(user.getId()).orElseThrow().getPassword());
	}

	@org.junit.jupiter.api.Test
	void logoutInvalidatesAuthenticationAndProtectsHome() throws Exception {
		MockHttpSession session = login("user01");
		mockMvc.perform(post("/logout").session(session).with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login?logout=true"))
				.andExpect(cookie().maxAge("JSESSIONID", 0));
		mockMvc.perform(get("/")).andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login"));
	}

	@org.junit.jupiter.api.Test
	void repositoryLookupBcryptAndMapStructMappingWork() {
		User user = userRepository.findByUsername("user01").orElseThrow();
		org.junit.jupiter.api.Assertions.assertTrue(
				passwordEncoder.matches("Passw0rd!", user.getPassword()));
		org.junit.jupiter.api.Assertions.assertNotEquals("Passw0rd!", user.getPassword());
		org.junit.jupiter.api.Assertions.assertTrue(userRepository.findByEmail("user01@gmail.com").isPresent());
		org.junit.jupiter.api.Assertions.assertTrue(
				userRepository.findByUsernameOrEmail("user01", "user01@gmail.com").isPresent());
		org.junit.jupiter.api.Assertions.assertEquals("ROLE_USER", userMapper.toDto(user).roleName());
		org.junit.jupiter.api.Assertions.assertEquals("user01",
				userDetailsService.loadUserByUsername("user01@gmail.com").getUsername());
	}

	private MockHttpSession login(String login) throws Exception {
		MvcResult result = mockMvc.perform(post("/login")
						.with(csrf())
						.param("login", login)
						.param("password", "Passw0rd!"))
				.andExpect(status().is3xxRedirection())
				.andReturn();
		return (MockHttpSession) result.getRequest().getSession(false);
	}

	private Role saveRole(String name) {
		Role role = new Role();
		role.setName(name);
		return roleRepository.saveAndFlush(role);
	}

	private User saveUser(String username, String email, String name, Role role, boolean enabled) {
		User user = new User();
		user.setUsername(username);
		user.setEmail(email);
		user.setPassword(passwordEncoder.encode("Passw0rd!"));
		user.setFullName(name);
		user.setImages(null);
		user.setRole(role);
		user.setEnabled(enabled);
		return userRepository.saveAndFlush(user);
	}

	private MockMultipartFile createPngAvatar() throws IOException {
		BufferedImage image = new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB);
		ByteArrayOutputStream output = new ByteArrayOutputStream();
		ImageIO.write(image, "png", output);
		return new MockMultipartFile("avatarFile", "avatar.png", MediaType.IMAGE_PNG_VALUE, output.toByteArray());
	}
}
