package com.sreeman.portfolio.modules.contact;

import com.sreeman.portfolio.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

@Entity
@Table(name = "contact_messages")
public class ContactMessage extends BaseEntity {

	public enum State {
		UNREAD, READ, ARCHIVED
	}

	@Column(nullable = false, length = 100)
	private String name;

	@Column(nullable = false, length = 254)
	private String email;

	@Column(length = 150)
	private String subject;

	@Column(nullable = false, length = 5000)
	private String message;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10)
	private State state = State.UNREAD;

	@Column(name = "ip_hash", length = 64)
	private String ipHash;

	@Column(name = "user_agent", length = 300)
	private String userAgent;

	@Column(nullable = false)
	private boolean notified;

	protected ContactMessage() {
	}

	public ContactMessage(String name, String email, String subject, String message, String ipHash, String userAgent) {
		this.name = name;
		this.email = email;
		this.subject = subject;
		this.message = message;
		this.ipHash = ipHash;
		this.userAgent = userAgent;
	}

	public void setState(State state) {
		this.state = state;
	}

	public String getName() {
		return name;
	}

	public String getEmail() {
		return email;
	}

	public String getSubject() {
		return subject;
	}

	public String getMessage() {
		return message;
	}

	public State getState() {
		return state;
	}

	public boolean isNotified() {
		return notified;
	}
}
