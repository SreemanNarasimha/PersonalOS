package com.sreeman.portfolio.modules.contact;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.sreeman.portfolio.config.AppProperties;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

class ContactNotifierTest {

	private final JavaMailSender sender = mock(JavaMailSender.class);
	private final ContactMessageRepository repository = mock(ContactMessageRepository.class);
	private final ContactReceivedEvent event = new ContactReceivedEvent(7, "Ada Visitor", "ada@example.com", null,
			"Hello there, this is a message.");

	private ContactNotifier notifier(String host, String notifyTo) {
		StaticListableBeanFactory beans = new StaticListableBeanFactory();
		beans.addBean("mailSender", sender);
		AppProperties props = new AppProperties(null, null, null, null, null,
				new AppProperties.Contact(notifyTo, "portfolio@example.com", "salt", 3, Duration.ofHours(1)), null, null, null);
		return new ContactNotifier(beans.getBeanProvider(JavaMailSender.class), repository, props, host);
	}

	@Test
	void sendsReplyableEmailAndMarksNotified() {
		notifier("smtp.example.com", "owner@example.com").onContactReceived(event);

		ArgumentCaptor<SimpleMailMessage> mail = ArgumentCaptor.forClass(SimpleMailMessage.class);
		verify(sender).send(mail.capture());
		assertThat(mail.getValue().getTo()).containsExactly("owner@example.com");
		assertThat(mail.getValue().getFrom()).isEqualTo("portfolio@example.com");
		assertThat(mail.getValue().getReplyTo()).isEqualTo("ada@example.com");
		assertThat(mail.getValue().getSubject()).isEqualTo("[Portfolio] New message from Ada Visitor");
		assertThat(mail.getValue().getText()).contains("Hello there, this is a message.", "Subject: (none)");
		verify(repository).markNotified(7);
	}

	@Test
	void doesNothingWhenSmtpOrRecipientMissing() {
		notifier("", "owner@example.com").onContactReceived(event);
		notifier("smtp.example.com", "").onContactReceived(event);
		verify(sender, never()).send(any(SimpleMailMessage.class));
		verify(repository, never()).markNotified(anyLong());
	}

	@Test
	void failedSendLeavesMessageUnnotified() {
		doThrow(new MailSendException("connection refused")).when(sender).send(any(SimpleMailMessage.class));
		notifier("smtp.example.com", "owner@example.com").onContactReceived(event);
		verify(repository, never()).markNotified(anyLong());
	}
}
