package com.example.factorycare.service;

import java.util.List;

import com.example.factorycare.dto.notification.NotificationResponse;
import com.example.factorycare.entity.User;
import com.example.factorycare.enums.NotificationType;
import com.example.factorycare.enums.Role;

public interface NotificationService {

	void notifyUser(User recipient, NotificationType type, String title, String message, String referenceType, Long referenceId);

	void notifyRoles(List<Role> roles, NotificationType type, String title, String message, String referenceType, Long referenceId);

	List<NotificationResponse> getMyNotifications(boolean unreadOnly);

	long getUnreadCount();

	NotificationResponse markAsRead(Long id);

	int markAllAsRead();
}
