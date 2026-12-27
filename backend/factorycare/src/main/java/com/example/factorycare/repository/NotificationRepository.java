package com.example.factorycare.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.factorycare.entity.Notification;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

	List<Notification> findTop50ByRecipientIdOrderByCreatedAtDesc(Long recipientId);

	List<Notification> findTop50ByRecipientIdAndReadFalseOrderByCreatedAtDesc(Long recipientId);

	long countByRecipientIdAndReadFalse(Long recipientId);

	Optional<Notification> findByIdAndRecipientId(Long id, Long recipientId);

	@Modifying
	@Query("UPDATE Notification n SET n.read = true WHERE n.recipient.id = :recipientId AND n.read = false")
	int markAllReadByRecipientId(@Param("recipientId") Long recipientId);
}
