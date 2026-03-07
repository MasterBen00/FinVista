package com.beniamin.finvista.support;

import com.beniamin.finvista.notification.NotificationService;
import com.beniamin.finvista.notification.NotificationType;
import com.beniamin.finvista.ops.OpsAlertService;
import com.beniamin.finvista.user.AppUserRepository;
import com.beniamin.finvista.user.UserRole;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class SupportSlaMonitorService {
	private final SupportTicketRepository supportTicketRepository;
	private final AppUserRepository appUserRepository;
	private final NotificationService notificationService;
	private final OpsAlertService opsAlertService;

	@Transactional
	@Scheduled(cron = "${app.support.sla-monitor-cron:0 */10 * * * *}")
	public void monitorOverdueSla() {
		List<SupportTicket> overdue = supportTicketRepository.findBySlaDueAtBeforeAndStatusInAndSlaBreachAlertedAtIsNull(
			Instant.now(),
			List.of(SupportTicketStatus.OPEN, SupportTicketStatus.IN_PROGRESS)
		);
		if (overdue.isEmpty()) {
			return;
		}

		var admins = appUserRepository.findByRoleAndDeletedAtIsNull(UserRole.ADMIN);
		for (SupportTicket ticket : overdue) {
			String title = "Support SLA breached";
			String message = "Ticket " + ticket.getId() + " (" + ticket.getSubject() + ") is overdue.";
			for (var admin : admins) {
				notificationService.push(admin.getId(), NotificationType.SYSTEM, title, message);
			}
			opsAlertService.send(title, message);
			ticket.setSlaBreachAlertedAt(Instant.now());
		}
		supportTicketRepository.saveAll(overdue);
		log.info("Support SLA monitor alerted {} overdue tickets", overdue.size());
	}
}
