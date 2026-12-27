package com.example.factorycare.dto.notification;

import java.time.LocalDateTime;

import com.example.factorycare.entity.Notification;
import com.example.factorycare.enums.NotificationType;

public record NotificationResponse(
	Long id,
	NotificationType type,
	String title,
	String message,
	String referenceType,
	Long referenceId,
	boolean read,
	LocalDateTime createdAt
) {
	public static NotificationResponse from(Notification n) {
		return new NotificationResponse(
			n.getId(),
			n.getType(),
			n.getTitle(),
			n.getMessage(),
			n.getReferenceType(),
			n.getReferenceId(),
			n.isRead(),
			n.getCreatedAt()
		);
	}
}
