package com.beniamin.finvista.auth;

import com.beniamin.finvista.auth.dto.UserProfileResponse;
import com.beniamin.finvista.user.AppUser;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface UserMapper {
	UserProfileResponse toProfileResponse(AppUser user);
}
