package com.sreeman.portfolio.modules.contact;

/** Published when a visitor's message is stored; triggers the email notification after commit. */
public record ContactReceivedEvent(long messageId, String name, String email, String subject, String message) {
}
