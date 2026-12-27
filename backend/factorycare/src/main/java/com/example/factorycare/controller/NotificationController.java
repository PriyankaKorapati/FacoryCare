package com.example.factorycare.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.factorycare.dto.notification.NotificationResponse;
import com.example.factorycare.service.NotificationService;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

	private final NotificationService notificationService;

	public NotificationController(NotificationService notificationService) {
		this.notificationService = notificationService;
	}

	@GetMapping
	public ResponseEntity<List<NotificationResponse>> getMyNotifications(
			@RequestParam(defaultValue = "false") boolean unreadOnly) {
		return ResponseEntity.ok(notificationService.getMyNotifications(unreadOnly));
	}

	@GetMapping("/unread-count")
	public ResponseEntity<Map<String, Long>> getUnreadCount() {
		return ResponseEntity.ok(Map.of("count", notificationService.getUnreadCount()));
	}

	@PutMapping("/{id}/read")
	public ResponseEntity<NotificationResponse> markAsRead(@PathVariable Long id) {
		return ResponseEntity.ok(notificationService.markAsRead(id));
	}

	@PutMapping("/read-all")
	public ResponseEntity<Map<String, Integer>> markAllAsRead() {
		return ResponseEntity.ok(Map.of("updated", notificationService.markAllAsRead()));
	}
}
