package com.beniamin.finvista.auth.security;

import com.beniamin.finvista.user.AppUser;
import com.beniamin.finvista.user.UserRole;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

public record UserPrincipal(
	UUID id,
	String email,
	String passwordHash,
	UserRole role
) implements UserDetails {
	public static UserPrincipal from(AppUser user) {
		return new UserPrincipal(user.getId(), user.getEmail(), user.getPasswordHash(), user.getRole());
	}

	@Override
	public Collection<? extends GrantedAuthority> getAuthorities() {
		UserRole effectiveRole = role == null ? UserRole.USER : role;
		return List.of(new SimpleGrantedAuthority("ROLE_" + effectiveRole.name()));
	}

	@Override
	public String getPassword() {
		return passwordHash;
	}

	@Override
	public String getUsername() {
		return email;
	}
}
