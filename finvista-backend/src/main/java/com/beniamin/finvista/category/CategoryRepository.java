package com.beniamin.finvista.category;

import com.beniamin.finvista.transaction.TransactionType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, UUID> {
	List<Category> findByUserIdOrUserIsNullOrderByTypeAscNameAsc(UUID userId);

	List<Category> findByTypeAndUserIdOrTypeAndUserIsNullOrderByNameAsc(
		TransactionType typeForUser,
		UUID userId,
		TransactionType typeForDefault
	);

	boolean existsByUserIdAndNameIgnoreCaseAndType(UUID userId, String name, TransactionType type);

	Optional<Category> findByUserIdAndNameIgnoreCaseAndType(UUID userId, String name, TransactionType type);

	Optional<Category> findByIdAndUserId(UUID id, UUID userId);

	long countByUser_Id(UUID userId);
}
