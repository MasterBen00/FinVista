package com.beniamin.finvista.admin;

import com.beniamin.finvista.user.AppUser;
import com.beniamin.finvista.user.AppUserRepository;
import com.beniamin.finvista.user.UserRole;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class AdminBootstrapService implements ApplicationRunner {
	private final AdminProperties adminProperties;
	private final AppUserRepository appUserRepository;

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		Set<String> adminEmails = parseEmails(adminProperties.bootstrapEmails());
		if (adminEmails.isEmpty()) {
			return;
		}
		for (String email : adminEmails) {
			AppUser user = appUserRepository.findByEmailIgnoreCase(email).orElse(null);
			if (user == null) {
				log.warn("Admin bootstrap email not found in users table: {}", email);
				continue;
			}
			if (user.getRole() == UserRole.ADMIN) {
				continue;
			}
			user.setRole(UserRole.ADMIN);
			appUserRepository.save(user);
			log.info("Granted ADMIN role to {}", email);
		}
	}

	private Set<String> parseEmails(String csv) {
		if (csv == null || csv.isBlank()) {
			return Set.of();
		}
		return Arrays.stream(csv.split(","))
			.map(String::trim)
			.filter(item -> !item.isBlank())
			.map(item -> item.toLowerCase(Locale.ROOT))
			.collect(Collectors.toSet());
	}
}

