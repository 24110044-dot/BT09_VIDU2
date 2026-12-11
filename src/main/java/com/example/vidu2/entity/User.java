package com.example.vidu2.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Nationalized;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
public class User {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Nationalized
	@Column(name = "username", nullable = false, unique = true, length = 50)
	private String username;

	@Nationalized
	@Column(name = "email", nullable = false, unique = true, length = 150)
	private String email;

	@Nationalized
	@Column(name = "password", nullable = false, length = 255)
	private String password;

	@Nationalized
	@Column(name = "full_name", length = 150)
	private String fullName;

	@Nationalized
	@Column(name = "images", length = 500)
	private String images;

	@Column(name = "enabled", nullable = false)
	private boolean enabled = true;

	@ManyToOne(fetch = FetchType.EAGER)
	@JoinColumn(name = "role_id", nullable = false)
	private Role role;
}
