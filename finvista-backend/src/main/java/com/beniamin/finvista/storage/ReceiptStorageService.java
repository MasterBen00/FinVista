package com.beniamin.finvista.storage;

import com.beniamin.finvista.common.ApiException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
@EnableConfigurationProperties(StorageProperties.class)
public class ReceiptStorageService {
	private static final List<String> DEFAULT_ALLOWED_TYPES = List.of(
		"image/jpeg",
		"image/png",
		"image/webp",
		"application/pdf"
	);

	private final StorageProperties storageProperties;

	public StoredReceipt store(MultipartFile file) {
		if (file == null || file.isEmpty()) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Receipt file is required");
		}
		long maxSize = storageProperties.maxReceiptFileSizeBytes() > 0
			? storageProperties.maxReceiptFileSizeBytes()
			: 5_242_880L;
		if (file.getSize() > maxSize) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Receipt file is too large");
		}
		String contentType = normalize(file.getContentType());
		List<String> allowedTypes = storageProperties.allowedReceiptContentTypes() == null || storageProperties.allowedReceiptContentTypes().isEmpty()
			? DEFAULT_ALLOWED_TYPES
			: storageProperties.allowedReceiptContentTypes();
		if (contentType == null || allowedTypes.stream().noneMatch(type -> type.equalsIgnoreCase(contentType))) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Unsupported receipt file type");
		}

		String extension = extensionFor(file.getOriginalFilename(), contentType);
		String fileName = UUID.randomUUID().toString().replace("-", "") + extension;
		Path base = receiptsDirectory();
		Path target = base.resolve(fileName).normalize();
		if (!target.startsWith(base)) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Invalid receipt file path");
		}
		try {
			Files.createDirectories(base);
			try (InputStream inputStream = file.getInputStream()) {
				Files.copy(inputStream, target, StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (IOException ex) {
			throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Failed to store receipt file");
		}
		return new StoredReceipt(fileName, "/api/transactions/receipts/" + fileName, contentType, file.getSize());
	}

	public Resource load(String fileName) {
		if (fileName == null || !fileName.matches("^[A-Za-z0-9._-]{10,200}$")) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Invalid receipt filename");
		}
		Path base = receiptsDirectory();
		Path file = base.resolve(fileName).normalize();
		if (!file.startsWith(base) || !Files.exists(file)) {
			throw new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Receipt not found");
		}
		try {
			return new UrlResource(file.toUri());
		} catch (IOException ex) {
			throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Failed to read receipt");
		}
	}

	private Path receiptsDirectory() {
		String configured = normalize(storageProperties.receiptsDir());
		if (configured == null) {
			return Path.of("storage", "receipts").toAbsolutePath().normalize();
		}
		return Path.of(configured).toAbsolutePath().normalize();
	}

	private String extensionFor(String originalFilename, String contentType) {
		String fallback = switch (contentType.toLowerCase(Locale.ROOT)) {
			case "image/jpeg" -> ".jpg";
			case "image/png" -> ".png";
			case "image/webp" -> ".webp";
			case "application/pdf" -> ".pdf";
			default -> "";
		};
		String name = normalize(originalFilename);
		if (name == null || !name.contains(".")) {
			return fallback;
		}
		String extension = name.substring(name.lastIndexOf('.')).toLowerCase(Locale.ROOT);
		if (!extension.matches("^\\.[a-z0-9]{1,6}$")) {
			return fallback;
		}
		return extension;
	}

	private String normalize(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isBlank() ? null : trimmed;
	}

	public record StoredReceipt(
		String fileName,
		String url,
		String contentType,
		long size
	) {
	}
}

