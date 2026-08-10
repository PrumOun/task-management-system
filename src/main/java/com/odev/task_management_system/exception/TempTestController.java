package com.odev.task_management_system.exception;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TempTestController {
    @GetMapping("/test/not-found")
    public void triggerNotFound() {
        throw new EntityNotFoundException("User with id 999 not found");
    }

    @GetMapping("/test/crash")
    public void triggerCrash() {
        throw new RuntimeException("Something broke internally");
    }
}
