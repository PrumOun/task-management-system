package com.odev.task_management_system.comment;
import com.odev.task_management_system.comment.dto.request.CommentCreateRequest;
import com.odev.task_management_system.comment.dto.response.CommentResponse;
import com.odev.task_management_system.comment.entity.Comment;
import com.odev.task_management_system.comment.repository.CommentRepository;
import com.odev.task_management_system.comment.service.CommentService;
import com.odev.task_management_system.project.entity.Project;
import com.odev.task_management_system.project.entity.ProjectMember;
import com.odev.task_management_system.project.entity.ProjectMemberRole;
import com.odev.task_management_system.project.repository.ProjectMemberRepository;
import com.odev.task_management_system.task.entity.Task;
import com.odev.task_management_system.task.repository.TaskRepository;
import com.odev.task_management_system.user.entity.User;
import com.odev.task_management_system.user.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CommentServiceTest {

    @Mock private CommentRepository commentRepository;
    @Mock private TaskRepository taskRepository;
    @Mock private ProjectMemberRepository projectMemberRepository;
    @Mock private UserRepository userRepository;

    private CommentService commentService;

    private static final Long PROJECT_ID = 100L;
    private static final Long TASK_ID = 500L;
    private static final Long OWNER_ID = 1L;
    private static final Long MEMBER_ID = 2L;
    private static final Long VIEWER_ID = 3L;
    private static final Long OUTSIDER_ID = 999L;

    private Project project;
    private Task task;

    @BeforeEach
    void setUp() {
        commentService = new CommentService(commentRepository, userRepository, taskRepository, projectMemberRepository);

        project = new Project();
        project.setId(PROJECT_ID);

        task = new Task();
        task.setId(TASK_ID);
        task.setProject(project);
    }

    private ProjectMember membership(Long userId, ProjectMemberRole role) {
        User user = new User();
        user.setId(userId);
        ProjectMember pm = new ProjectMember();
        pm.setUser(user);
        pm.setRole(role);
        return pm;
    }

    // ---------- createComment ----------

    @Test
    void createComment_byMember_succeeds() {
        when(projectMemberRepository.existsByProject_IdAndUser_Id(PROJECT_ID, MEMBER_ID)).thenReturn(true);
        when(taskRepository.findByIdAndDeletedFalse(TASK_ID)).thenReturn(Optional.of(task));
        when(userRepository.getReferenceById(MEMBER_ID)).thenReturn(new User());
        when(commentRepository.save(any(Comment.class))).thenAnswer(inv -> {
            Comment c = inv.getArgument(0);
            c.setId(10L);
            return c;
        });

        CommentResponse response = commentService.createComment(
                PROJECT_ID, TASK_ID, new CommentCreateRequest("Looks good"), MEMBER_ID);

        assertThat(response.message()).isEqualTo("Looks good");
    }

    @Test
    void createComment_byViewer_succeeds() {
        // Deliberate: VIEWERs are allowed to comment, unlike editing tasks
        when(projectMemberRepository.existsByProject_IdAndUser_Id(PROJECT_ID, VIEWER_ID)).thenReturn(true);
        when(taskRepository.findByIdAndDeletedFalse(TASK_ID)).thenReturn(Optional.of(task));
        when(userRepository.getReferenceById(VIEWER_ID)).thenReturn(new User());
        when(commentRepository.save(any(Comment.class))).thenAnswer(inv -> inv.getArgument(0));

        CommentResponse response = commentService.createComment(
                PROJECT_ID, TASK_ID, new CommentCreateRequest("Just watching"), VIEWER_ID);

        assertThat(response.message()).isEqualTo("Just watching");
    }

    @Test
    void createComment_byNonMember_throwsAccessDenied() {
        when(projectMemberRepository.existsByProject_IdAndUser_Id(PROJECT_ID, OUTSIDER_ID)).thenReturn(false);

        assertThatThrownBy(() -> commentService.createComment(
                PROJECT_ID, TASK_ID, new CommentCreateRequest("Hi"), OUTSIDER_ID))
                .isInstanceOf(AccessDeniedException.class);

        verify(commentRepository, never()).save(any());
    }

    @Test
    void createComment_taskFromDifferentProject_throwsNotFound() {
        Project otherProject = new Project();
        otherProject.setId(999L);
        Task foreignTask = new Task();
        foreignTask.setId(TASK_ID);
        foreignTask.setProject(otherProject);

        when(projectMemberRepository.existsByProject_IdAndUser_Id(PROJECT_ID, MEMBER_ID)).thenReturn(true);
        when(taskRepository.findByIdAndDeletedFalse(TASK_ID)).thenReturn(Optional.of(foreignTask));

        assertThatThrownBy(() -> commentService.createComment(
                PROJECT_ID, TASK_ID, new CommentCreateRequest("Hi"), MEMBER_ID))
                .isInstanceOf(EntityNotFoundException.class);
    }

    // ---------- listComments ----------

    @Test
    void listComments_returnsInChronologicalOrder() {
        Comment first = new Comment();
        first.setId(1L);
        first.setMessage("First");
        first.setUser(userWithId(MEMBER_ID));

        Comment second = new Comment();
        second.setId(2L);
        second.setMessage("Second");
        second.setUser(userWithId(VIEWER_ID));

        when(projectMemberRepository.existsByProject_IdAndUser_Id(PROJECT_ID, OWNER_ID)).thenReturn(true);
        when(taskRepository.findByIdAndDeletedFalse(TASK_ID)).thenReturn(Optional.of(task));
        when(commentRepository.findAllByTask_IdOrderByCreatedAtAsc(TASK_ID))
                .thenReturn(List.of(first, second));

        List<CommentResponse> result = commentService.listComments(PROJECT_ID, TASK_ID, OWNER_ID);

        assertThat(result).hasSize(2);
        assertThat(result.get(0).message()).isEqualTo("First");
        assertThat(result.get(1).message()).isEqualTo("Second");
    }

    // ---------- deleteComment ----------

    @Test
    void deleteComment_byAuthor_succeeds() {
        Comment comment = new Comment();
        comment.setId(10L);
        comment.setUser(userWithId(MEMBER_ID));

        when(projectMemberRepository.existsByProject_IdAndUser_Id(PROJECT_ID, MEMBER_ID)).thenReturn(true);
        when(taskRepository.findByIdAndDeletedFalse(TASK_ID)).thenReturn(Optional.of(task));
        when(commentRepository.findByIdAndTask_Id(10L, TASK_ID)).thenReturn(Optional.of(comment));

        commentService.deleteComment(PROJECT_ID, TASK_ID, 10L, MEMBER_ID);

        verify(commentRepository).delete(comment);
    }

    @Test
    void deleteComment_byProjectOwner_succeedsEvenIfNotAuthor() {
        Comment comment = new Comment();
        comment.setId(10L);
        comment.setUser(userWithId(MEMBER_ID)); // authored by member, not owner

        when(projectMemberRepository.existsByProject_IdAndUser_Id(PROJECT_ID, OWNER_ID)).thenReturn(true);
        when(taskRepository.findByIdAndDeletedFalse(TASK_ID)).thenReturn(Optional.of(task));
        when(commentRepository.findByIdAndTask_Id(10L, TASK_ID)).thenReturn(Optional.of(comment));
        when(projectMemberRepository.findByProject_IdAndUser_Id(PROJECT_ID, OWNER_ID))
                .thenReturn(Optional.of(membership(OWNER_ID, ProjectMemberRole.OWNER)));

        commentService.deleteComment(PROJECT_ID, TASK_ID, 10L, OWNER_ID);

        verify(commentRepository).delete(comment);
    }

    @Test
    void deleteComment_byUnrelatedMember_throwsAccessDenied() {
        Comment comment = new Comment();
        comment.setId(10L);
        comment.setUser(userWithId(MEMBER_ID)); // authored by member

        when(projectMemberRepository.existsByProject_IdAndUser_Id(PROJECT_ID, VIEWER_ID)).thenReturn(true);
        when(taskRepository.findByIdAndDeletedFalse(TASK_ID)).thenReturn(Optional.of(task));
        when(commentRepository.findByIdAndTask_Id(10L, TASK_ID)).thenReturn(Optional.of(comment));
        when(projectMemberRepository.findByProject_IdAndUser_Id(PROJECT_ID, VIEWER_ID))
                .thenReturn(Optional.of(membership(VIEWER_ID, ProjectMemberRole.VIEWER)));

        assertThatThrownBy(() -> commentService.deleteComment(PROJECT_ID, TASK_ID, 10L, VIEWER_ID))
                .isInstanceOf(AccessDeniedException.class);

        verify(commentRepository, never()).delete(any());
    }

    @Test
    void deleteComment_notFound_throwsEntityNotFound() {
        when(projectMemberRepository.existsByProject_IdAndUser_Id(PROJECT_ID, OWNER_ID)).thenReturn(true);
        when(taskRepository.findByIdAndDeletedFalse(TASK_ID)).thenReturn(Optional.of(task));
        when(commentRepository.findByIdAndTask_Id(999L, TASK_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> commentService.deleteComment(PROJECT_ID, TASK_ID, 999L, OWNER_ID))
                .isInstanceOf(EntityNotFoundException.class);
    }

    private User userWithId(Long id) {
        User u = new User();
        u.setId(id);
        return u;
    }
}
