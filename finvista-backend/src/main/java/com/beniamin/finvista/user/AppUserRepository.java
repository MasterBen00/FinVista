package com.beniamin.finvista.user;

import java.util.Optional;
import java.util.UUID;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppUserRepository extends JpaRepository<AppUser, UUID> {
	Optional<AppUser> findByEmailIgnoreCase(String email);
	Optional<AppUser> findByReferralCode(String referralCode);
	boolean existsByEmailIgnoreCase(String email);
	boolean existsByReferralCode(String referralCode);
	long countByPlan(UserPlan plan);
	long countByReferredByUser_Id(UUID referredByUserId);
	List<AppUser> findByReferredByUser_Id(UUID referredByUserId);
	Page<AppUser> findByEmailContainingIgnoreCaseOrFullNameContainingIgnoreCase(String email, String fullName, Pageable pageable);
}
