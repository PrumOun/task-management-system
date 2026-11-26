package com.odev.task_management_system.email;

import java.time.LocalDate;

public record TaskAssignedEmailData(
        String taskTitle,
        String projectName,
        String priority,
        LocalDate dueDate
) { }
