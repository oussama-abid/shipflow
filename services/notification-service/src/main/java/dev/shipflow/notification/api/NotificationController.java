package dev.shipflow.notification.api;


import dev.shipflow.notification.application.NotificationService;
import dev.shipflow.notification.domain.Notification;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }


    @GetMapping
    public List<NotificationResponse> getNotifications(@RequestParam String trackingNumber) {
        return notificationService.getNotifications(trackingNumber)
            .stream()
            .map(NotificationResponse::from)
            .toList();
    }


}
