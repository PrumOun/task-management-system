package com.odev.task_management_system.task;

import com.odev.task_management_system.task.service.TaskService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(MockitoExtension.class)
class TaskServicePaginationTest {

    // Using reflection to test the private buildPageable method directly,
    // since it's pure validation logic with no dependencies worth mocking.
    private Object invokeBuildPageable(TaskService service, int page, int size, String sortBy, String direction) throws Exception {
        Method m = TaskService.class.getDeclaredMethod(
                "buildPageable", int.class, int.class, String.class, String.class);
        m.setAccessible(true);
        return m.invoke(service, page, size, sortBy, direction);
    }

    @Test
    void buildPageable_invalidSortField_throwsIllegalArgument() {
        TaskService service = new TaskService(null, null, null, null, null);

        assertThatThrownBy(() -> invokeBuildPageable(service, 0, 20, "password", "asc"))
                .cause()
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid sort field");
    }

    @Test
    void buildPageable_sizeExceedsMax_isClamped() throws Exception {
        TaskService service = new TaskService(null, null, null, null, null);

        var pageable = (org.springframework.data.domain.Pageable)
                invokeBuildPageable(service, 0, 99999, "createdAt", "asc");

        assertThat(pageable.getPageSize()).isEqualTo(100);
    }
}
