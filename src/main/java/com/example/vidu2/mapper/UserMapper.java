package com.example.vidu2.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.example.vidu2.dto.UserDTO;
import com.example.vidu2.entity.User;

@Mapper(componentModel = "spring")
public interface UserMapper {

	@Mapping(target = "roleName", source = "role.name")
	UserDTO toDto(User user);
}
