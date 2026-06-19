package com.example.projectmanager.listener;

import com.example.projectmanager.event.ProjectCreatedEvent;
import com.example.projectmanager.model.Project;
import com.example.projectmanager.service.ProjectNotificationService;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class ProjectNotificationListener {

    private final ProjectNotificationService notificationService;

    public ProjectNotificationListener(ProjectNotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @EventListener
    public void onProjectCreated(ProjectCreatedEvent event) {
        Project p = event.getProject();
        notificationService.notifyProjectCreated(p);
    }
}