package com.example.factorycare.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.factorycare.dto.notification.NotificationResponse;
import com.example.factorycare.entity.Notification;
import com.example.factorycare.entity.User;
import com.example.factorycare.enums.NotificationType;
import com.example.factorycare.enums.Role;
import com.example.factorycare.exception.ResourceNotFoundException;
import com.example.factorycare.repository.NotificationRepository;
import com.example.factorycare.repository.UserRepository;
import com.example.factorycare.security.CurrentUserProvider;
import com.example.factorycare.service.NotificationService;

@Service
public class NotificationServiceImpl implements NotificationService {

	private final NotificationRepository notificationRepository;
	private final UserRepository userRepository;
	private final CurrentUserProvider currentUserProvider;

	public NotificationServiceImpl(
			NotificationRepository notificationRepository,
			UserRepository userRepository,
			CurrentUserProvider currentUserProvider) {
		this.notificationRepository = notificationRepository;
		this.userRepository = userRepository;
		this.currentUserProvider = currentUserProvider;
	}

	@Override
	@Transactional
	public void notifyUser(
			User recipient,
			NotificationType type,
			String title,
			String message,
			String referenceType,
			Long referenceId) {
		if (recipient == null) {
			return;
		}
		Notification n = new Notification();
		n.setRecipient(recipient);
		n.setType(type);
		n.setTitle(title);
		n.setMessage(message);
		n.setReferenceType(referenceType);
		n.setReferenceId(referenceId);
		notificationRepository.save(n);
	}

	@Override
	@Transactional
	public void notifyRoles(
			List<Role> roles,
			NotificationType type,
			String title,
			String message,
			String referenceType,
			Long referenceId) {
		List<User> recipients = userRepository.findByRoleInAndActiveTrue(roles);
		for (User recipient : recipients) {
			notifyUser(recipient, type, title, message, referenceType, referenceId);
		}
	}

	@Override
	@Transactional(readOnly = true)
	public List<NotificationResponse> getMyNotifications(boolean unreadOnly) {
		Long userId = currentUserProvider.getCurrentUserId();
		List<Notification> list = unreadOnly
			? notificationRepository.findTop50ByRecipientIdAndReadFalseOrderByCreatedAtDesc(userId)
			: notificationRepository.findTop50ByRecipientIdOrderByCreatedAtDesc(userId);
		return list.stream().map(NotificationResponse::from).toList();
	}

	@Override
	@Transactional(readOnly = true)
	public long getUnreadCount() {
		return notificationRepository.countByRecipientIdAndReadFalse(currentUserProvider.getCurrentUserId());
	}

	@Override
	@Transactional
	public NotificationResponse markAsRead(Long id) {
		Long userId = currentUserProvider.getCurrentUserId();
		Notification notification = notificationRepository.findByIdAndRecipientId(id, userId)
			.orElseThrow(() -> new ResourceNotFoundException("Notification not found with id: " + id));
		notification.setRead(true);
		return NotificationResponse.from(notificationRepository.save(notification));
	}

	@Override
	@Transactional
	public int markAllAsRead() {
		return notificationRepository.markAllReadByRecipientId(currentUserProvider.getCurrentUserId());
	}
}
