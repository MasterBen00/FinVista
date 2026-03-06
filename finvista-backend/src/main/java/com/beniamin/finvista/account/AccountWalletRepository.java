package com.beniamin.finvista.account;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountWalletRepository extends JpaRepository<AccountWallet, UUID> {
	List<AccountWallet> findByUser_IdOrderByCreatedAtDesc(UUID userId);

	Optional<AccountWallet> findByIdAndUser_Id(UUID id, UUID userId);

	Optional<AccountWallet> findFirstByUser_IdAndIsDefaultTrue(UUID userId);

	Optional<AccountWallet> findByUser_IdAndNameIgnoreCase(UUID userId, String name);
}
