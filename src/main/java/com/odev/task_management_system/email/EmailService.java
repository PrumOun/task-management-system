package com.odev.task_management_system.email;

import com.odev.task_management_system.task.entity.Task;
import com.odev.task_management_system.user.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {
    private final JavaMailSender mailSender;

    @Value("${app.mail.from}")
    private String fromAddress;

    @Async
    public void sendTaskAssignedEmail(String toEmail, String recipientName, TaskAssignedEmailData data) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromAddress);
            message.setTo(toEmail);
            message.setSubject("You've been assigned a task: " + data.taskTitle());
            message.setText(buildBody(recipientName, data));
            mailSender.send(message);
        } catch (Exception e) {
            log.error("Failed to send task-assigned email to {}", toEmail, e);
        }
    }

    private String buildBody(String recipientName, TaskAssignedEmailData data) {
        StringBuilder sb = new StringBuilder();
        sb.append("Hi ").append(recipientName).append(",\n\n");
        sb.append("You have been assigned to the task \"").append(data.taskTitle()).append("\" ");
        sb.append("in project \"").append(data.projectName()).append("\".\n\n");
        sb.append("Priority: ").append(data.priority()).append("\n");
        if (data.dueDate() != null) {
            sb.append("Due date: ").append(data.dueDate()).append("\n");
        }
        sb.append("\nLog in to view the full task details.");
        return sb.toString();
    }
}
