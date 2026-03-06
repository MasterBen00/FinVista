package com.beniamin.finvista.audit;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuditService {
	private final AuditLogRepository auditLogRepository;
	private final ObjectMapper objectMapper;

	@Transactional
	public void log(
		UUID actorUserId,
		String actorEmail,
		String action,
		String targetType,
		String targetId,
		AuditStatus status,
		String message,
		Map<String, Object> metadata
	) {
		AuditLog item = new AuditLog();
		item.setActorUserId(actorUserId);
		item.setActorEmail(actorEmail);
		item.setAction(action);
		item.setTargetType(targetType);
		item.setTargetId(targetId);
		item.setStatus(status);
		item.setMessage(message);
		item.setMetadataJson(toJson(metadata));
		auditLogRepository.save(item);
	}

	@Transactional
	public long cleanupOlderThanDays(int retentionDays) {
		Instant cutoff = Instant.now().minusSeconds(Math.max(1, retentionDays) * 86_400L);
		return auditLogRepository.deleteByCreatedAtBefore(cutoff);
	}

	private String toJson(Map<String, Object> metadata) {
		if (metadata == null || metadata.isEmpty()) {
			return null;
		}
		try {
			return objectMapper.writeValueAsString(metadata);
		} catch (JsonProcessingException ex) {
			log.warn("Failed to serialize audit metadata", ex);
			return null;
		}
	}
}
