package com.sreeman.portfolio.modules.contact;

import com.sreeman.portfolio.common.activity.ActivityLog;
import com.sreeman.portfolio.common.activity.ActivityLog.Action;
import com.sreeman.portfolio.common.exception.NotFoundException;
import com.sreeman.portfolio.common.ratelimit.SlidingWindowLimiter;
import com.sreeman.portfolio.common.response.PageResponse;
import com.sreeman.portfolio.common.util.Text;
import com.sreeman.portfolio.config.AppProperties;
import com.sreeman.portfolio.modules.contact.ContactDtos.ContactMessageResponse;
import com.sreeman.portfolio.modules.contact.ContactDtos.ContactRequest;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.util.HexFormat;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ContactService {

	private static final Logger log = LoggerFactory.getLogger(ContactService.class);

	private final ContactMessageRepository repository;
	private final ApplicationEventPublisher events;
	private final ActivityLog activity;
	private final SlidingWindowLimiter limiter;
	private final byte[] ipSalt;

	public ContactService(ContactMessageRepository repository, ApplicationEventPublisher events, ActivityLog activity,
			AppProperties props) {
		this.repository = repository;
		this.events = events;
		this.activity = activity;
		AppProperties.Contact contact = props.contact();
		this.limiter = new SlidingWindowLimiter(contact.maxPerWindow(), contact.window(), Clock.systemUTC());
		if (contact.ipSalt() == null || contact.ipSalt().isBlank()) {
			byte[] random = new byte[32];
			new SecureRandom().nextBytes(random);
			this.ipSalt = random;
			log.warn("CONTACT_IP_SALT is not set; using a random salt, so stored IP hashes change on every restart.");
		}
		else {
			this.ipSalt = contact.ipSalt().getBytes(StandardCharsets.UTF_8);
		}
	}

	/**
	 * Stores a visitor message. A filled honeypot is accepted with the same 202 response
	 * (so bots learn nothing) but nothing is stored or emailed. Every attempt counts
	 * towards the per-IP limit.
	 */
	@Transactional
	public void submit(ContactRequest req, String clientIp, String userAgent) {
		String ipHash = hash(clientIp);
		limiter.acquire(ipHash);
		if (req.website() != null && !req.website().isBlank()) {
			log.info("Contact honeypot filled; message discarded");
			return;
		}
		ContactMessage message = repository.save(new ContactMessage(req.name().trim(), req.email().trim(),
				Text.blankToNull(req.subject()), req.message().trim(), ipHash, truncate(userAgent, 300)));
		events.publishEvent(new ContactReceivedEvent(message.getId(), message.getName(), message.getEmail(),
				message.getSubject(), message.getMessage()));
	}

	@Transactional(readOnly = true)
	public PageResponse<ContactMessageResponse> list(ContactMessage.State state, Pageable pageable) {
		var page = state == null ? repository.findAllByOrderByCreatedAtDescIdDesc(pageable)
				: repository.findByStateOrderByCreatedAtDescIdDesc(state, pageable);
		return PageResponse.of(page, ContactMessageResponse::of);
	}

	@Transactional(readOnly = true)
	public ContactMessageResponse get(long id) {
		return ContactMessageResponse.of(load(id));
	}

	@Transactional
	public ContactMessageResponse setState(long id, ContactMessage.State state) {
		ContactMessage message = load(id);
		message.setState(state);
		return ContactMessageResponse.of(message);
	}

	@Transactional
	public void delete(long id) {
		ContactMessage message = load(id);
		repository.delete(message);
		activity.record(Action.DELETED, "CONTACT_MESSAGE", id, "Message from " + message.getName() + " deleted");
	}

	/** For tests: forget all rate-limit counters. */
	public void resetRateLimit() {
		limiter.clear();
	}

	private ContactMessage load(long id) {
		return repository.findById(id).orElseThrow(() -> NotFoundException.of("Message", id));
	}

	private String hash(String ip) {
		try {
			MessageDigest sha = MessageDigest.getInstance("SHA-256");
			sha.update(ipSalt);
			sha.update((ip == null ? "" : ip).getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(sha.digest());
		}
		catch (NoSuchAlgorithmException ex) {
			throw new IllegalStateException(ex);
		}
	}

	private static String truncate(String s, int max) {
		if (s == null || s.isBlank()) {
			return null;
		}
		return s.length() <= max ? s : s.substring(0, max);
	}
}
