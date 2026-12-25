package com.sreeman.portfolio.modules.contact;

import com.sreeman.portfolio.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Emails the owner about a new message, after the message is committed. A failed
 * email is logged and leaves {@code notified = false}; the message itself is kept
 * and shows in the dashboard either way.
 */
@Component
public class ContactNotifier {

	private static final Logger log = LoggerFactory.getLogger(ContactNotifier.class);

	private final ObjectProvider<JavaMailSender> mailSender;
	private final ContactMessageRepository repository;
	private final AppProperties.Contact settings;
	private final String smtpHost;

	public ContactNotifier(ObjectProvider<JavaMailSender> mailSender, ContactMessageRepository repository,
			AppProperties props, @Value("${spring.mail.host:}") String smtpHost) {
		this.mailSender = mailSender;
		this.repository = repository;
		this.settings = props.contact();
		this.smtpHost = smtpHost;
	}

	public boolean enabled() {
		return !isBlank(smtpHost) && !isBlank(settings.notifyTo()) && !isBlank(settings.mailFrom())
				&& mailSender.getIfAvailable() != null;
	}

	@Async
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void onContactReceived(ContactReceivedEvent event) {
		if (!enabled()) {
			log.info("Contact message {} stored; email notification is not configured", event.messageId());
			return;
		}
		SimpleMailMessage mail = new SimpleMailMessage();
		mail.setFrom(settings.mailFrom());
		mail.setTo(settings.notifyTo());
		mail.setReplyTo(event.email());
		mail.setSubject("[Portfolio] New message from " + event.name());
		mail.setText("""
				From: %s <%s>
				Subject: %s

				%s

				--
				Message #%d. Reply to this email to answer the sender directly.
				""".formatted(event.name(), event.email(), event.subject() == null ? "(none)" : event.subject(),
				event.message(), event.messageId()));
		try {
			mailSender.getObject().send(mail);
			repository.markNotified(event.messageId());
			log.info("Contact message {} emailed to the owner", event.messageId());
		}
		catch (MailException ex) {
			log.warn("Could not email contact message {}: {}", event.messageId(), ex.getMessage());
		}
	}

	private static boolean isBlank(String s) {
		return s == null || s.isBlank();
	}
}
