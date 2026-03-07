package com.beniamin.finvista.user;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AppUserRepository extends JpaRepository<AppUser, UUID> {
	Optional<AppUser> findByEmailIgnoreCase(String email);
	Optional<AppUser> findByEmailIgnoreCaseAndDeletedAtIsNull(String email);
	Optional<AppUser> findByEmailIgnoreCaseAndDeletedAtIsNullAndSuspendedFalse(String email);
	Optional<AppUser> findByIdAndDeletedAtIsNull(UUID id);
	Optional<AppUser> findByReferralCode(String referralCode);
	boolean existsByEmailIgnoreCase(String email);
	boolean existsByEmailIgnoreCaseAndDeletedAtIsNull(String email);
	boolean existsByReferralCode(String referralCode);
	long countByPlan(UserPlan plan);
	long countByPlanAndDeletedAtIsNull(UserPlan plan);
	long countByDeletedAtIsNull();
	List<AppUser> findByRoleAndDeletedAtIsNull(UserRole role);
	long countByReferredByUser_Id(UUID referredByUserId);
	List<AppUser> findByReferredByUser_Id(UUID referredByUserId);
	Page<AppUser> findByEmailContainingIgnoreCaseOrFullNameContainingIgnoreCase(String email, String fullName, Pageable pageable);
	Page<AppUser> findByDeletedAtIsNull(Pageable pageable);
	List<AppUser> findByDeletedAtIsNullAndSuspendedFalseAndWeeklySummaryEmailEnabledTrue();
	List<AppUser> findByDeletedAtIsNullAndSuspendedFalseAndNudgeOptInTrue();

	@Query("""
		select u from AppUser u
		where u.deletedAt is null
		and (lower(u.email) like lower(concat('%', :search, '%')) or lower(u.fullName) like lower(concat('%', :search, '%')))
		""")
	Page<AppUser> searchActive(@Param("search") String search, Pageable pageable);
}
