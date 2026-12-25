package com.sreeman.portfolio.modules.contact;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

public interface ContactMessageRepository extends JpaRepository<ContactMessage, Long> {

	Page<ContactMessage> findAllByOrderByCreatedAtDescIdDesc(Pageable pageable);

	Page<ContactMessage> findByStateOrderByCreatedAtDescIdDesc(ContactMessage.State state, Pageable pageable);

	@Transactional
	@Modifying
	@Query("update ContactMessage m set m.notified = true where m.id = :id")
	void markNotified(long id);
}
