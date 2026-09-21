package com.odev.task_management_system.attachment;

import com.odev.task_management_system.attachment.dto.response.AttachmentResponse;
import com.odev.task_management_system.attachment.entity.Attachment;
import com.odev.task_management_system.attachment.repository.AttachmentRepository;
import com.odev.task_management_system.attachment.service.AttachmentService;
import com.odev.task_management_system.attachment.service.FileStorageService;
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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.multipart.MultipartFile;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
class AttachmentServiceTest {

    @Mock private AttachmentRepository attachmentRepository;
    @Mock private TaskRepository taskRepository;
    @Mock private ProjectMemberRepository projectMemberRepository;
    @Mock private UserRepository userRepository;
    @Mock private FileStorageService fileStorageService;

    private AttachmentService attachmentService;

    private static final Long PROJECT_ID = 100L;
    private static final Long TASK_ID = 500L;
    private static final Long OWNER_ID = 1L;
    private static final Long MEMBER_ID = 2L;
    private static final Long VIEWER_ID = 3L;

    private Project project;
    private Task task;

    @BeforeEach
    void setUp() {
        attachmentService = new AttachmentService(
                attachmentRepository, taskRepository, projectMemberRepository, userRepository, fileStorageService);

        project = new Project();
        project.setId(PROJECT_ID);

        task = new Task();
        task.setId(TASK_ID);
        task.setProject(project);
    }

    private ProjectMember membership(Long userId, ProjectMemberRole role) {
        ProjectMember pm = new ProjectMember();
        pm.setRole(role);
        return pm;
    }

    private MultipartFile testFile() {
        return new MockMultipartFile("file", "report.pdf", "application/pdf", "dummy content".getBytes());
    }

    // ---------- upload ----------

    @Test
    void upload_byMember_succeeds() {
        when(projectMemberRepository.findByProject_IdAndUser_Id(PROJECT_ID, MEMBER_ID))
                .thenReturn(Optional.of(membership(MEMBER_ID, ProjectMemberRole.MEMBER)));
        when(taskRepository.findByIdAndDeletedFalse(TASK_ID)).thenReturn(Optional.of(task));
        when(fileStorageService.store(any())).thenReturn("uuid-generated-name.pdf");
        when(userRepository.getReferenceById(MEMBER_ID)).thenReturn(new User());
        when(attachmentRepository.save(any(Attachment.class))).thenAnswer(inv -> inv.getArgument(0));

        AttachmentResponse response = attachmentService.upload(PROJECT_ID, TASK_ID, testFile(), MEMBER_ID);

        assertThat(response.fileName()).isEqualTo("report.pdf");
        assertThat(response.contentType()).isEqualTo("application/pdf");
    }

    @Test
    void upload_byViewer_throwsAccessDenied() {
        when(projectMemberRepository.findByProject_IdAndUser_Id(PROJECT_ID, VIEWER_ID))
                .thenReturn(Optional.of(membership(VIEWER_ID, ProjectMemberRole.VIEWER)));

        assertThatThrownBy(() -> attachmentService.upload(PROJECT_ID, TASK_ID, testFile(), VIEWER_ID))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("Viewers cannot upload");

        verify(fileStorageService, never()).store(any());
    }

    @Test
    void upload_emptyFile_throwsIllegalArgument() {
        when(projectMemberRepository.findByProject_IdAndUser_Id(PROJECT_ID, MEMBER_ID))
                .thenReturn(Optional.of(membership(MEMBER_ID, ProjectMemberRole.MEMBER)));
        when(taskRepository.findByIdAndDeletedFalse(TASK_ID)).thenReturn(Optional.of(task));

        MultipartFile emptyFile = new MockMultipartFile("file", "empty.txt", "text/plain", new byte[0]);

        assertThatThrownBy(() -> attachmentService.upload(PROJECT_ID, TASK_ID, emptyFile, MEMBER_ID))
                .isInstanceOf(IllegalArgumentException.class);

        verify(fileStorageService, never()).store(any());
    }

    @Test
    void upload_byNonMember_throwsAccessDenied() {
        when(projectMemberRepository.findByProject_IdAndUser_Id(PROJECT_ID, 999L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> attachmentService.upload(PROJECT_ID, TASK_ID, testFile(), 999L))
                .isInstanceOf(AccessDeniedException.class);
    }

    // ---------- deleteAttachment ----------

    @Test
    void deleteAttachment_byUploader_deletesFileAndRecord() {
        Attachment attachment = new Attachment();
        attachment.setId(20L);
        attachment.setStoredFileName("uuid-name.pdf");
        User uploader = new User();
        uploader.setId(MEMBER_ID);
        attachment.setUploadedBy(uploader);

        when(projectMemberRepository.existsByProject_IdAndUser_Id(PROJECT_ID, MEMBER_ID)).thenReturn(true);
        when(taskRepository.findByIdAndDeletedFalse(TASK_ID)).thenReturn(Optional.of(task));
        when(attachmentRepository.findByIdAndTask_Id(20L, TASK_ID)).thenReturn(Optional.of(attachment));
        when(projectMemberRepository.findByProject_IdAndUser_Id(PROJECT_ID, MEMBER_ID))
                .thenReturn(Optional.of(membership(MEMBER_ID, ProjectMemberRole.MEMBER)));

        attachmentService.deleteAttachment(PROJECT_ID, TASK_ID, 20L, MEMBER_ID);

        verify(fileStorageService).delete("uuid-name.pdf");
        verify(attachmentRepository).delete(attachment);
    }

    @Test
    void deleteAttachment_byProjectOwner_succeedsEvenIfNotUploader() {
        Attachment attachment = new Attachment();
        attachment.setId(20L);
        attachment.setStoredFileName("uuid-name.pdf");
        User uploader = new User();
        uploader.setId(MEMBER_ID); // uploaded by member, not owner
        attachment.setUploadedBy(uploader);

        when(projectMemberRepository.existsByProject_IdAndUser_Id(PROJECT_ID, OWNER_ID)).thenReturn(true);
        when(taskRepository.findByIdAndDeletedFalse(TASK_ID)).thenReturn(Optional.of(task));
        when(attachmentRepository.findByIdAndTask_Id(20L, TASK_ID)).thenReturn(Optional.of(attachment));
        when(projectMemberRepository.findByProject_IdAndUser_Id(PROJECT_ID, OWNER_ID))
                .thenReturn(Optional.of(membership(OWNER_ID, ProjectMemberRole.OWNER)));

        attachmentService.deleteAttachment(PROJECT_ID, TASK_ID, 20L, OWNER_ID);

        verify(fileStorageService).delete("uuid-name.pdf");
        verify(attachmentRepository).delete(attachment);
    }

    @Test
    void deleteAttachment_byUnrelatedMember_throwsAccessDenied_andNeverTouchesDisk() {
        Attachment attachment = new Attachment();
        attachment.setId(20L);
        attachment.setStoredFileName("uuid-name.pdf");
        User uploader = new User();
        uploader.setId(MEMBER_ID);
        attachment.setUploadedBy(uploader);

        when(projectMemberRepository.existsByProject_IdAndUser_Id(PROJECT_ID, VIEWER_ID)).thenReturn(true);
        when(taskRepository.findByIdAndDeletedFalse(TASK_ID)).thenReturn(Optional.of(task));
        when(attachmentRepository.findByIdAndTask_Id(20L, TASK_ID)).thenReturn(Optional.of(attachment));
        when(projectMemberRepository.findByProject_IdAndUser_Id(PROJECT_ID, VIEWER_ID))
                .thenReturn(Optional.of(membership(VIEWER_ID, ProjectMemberRole.VIEWER)));

        assertThatThrownBy(() -> attachmentService.deleteAttachment(PROJECT_ID, TASK_ID, 20L, VIEWER_ID))
                .isInstanceOf(AccessDeniedException.class);

        // Critical: verify the file was NEVER touched on disk when authorization fails
        verify(fileStorageService, never()).delete(any());
        verify(attachmentRepository, never()).delete(any());
    }

    // ---------- getForDownload ----------

    @Test
    void getForDownload_byNonMember_throwsAccessDenied() {
        when(projectMemberRepository.existsByProject_IdAndUser_Id(PROJECT_ID, 999L)).thenReturn(false);

        assertThatThrownBy(() -> attachmentService.getForDownload(PROJECT_ID, TASK_ID, 20L, 999L))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void getForDownload_attachmentNotFound_throwsEntityNotFound() {
        when(projectMemberRepository.existsByProject_IdAndUser_Id(PROJECT_ID, OWNER_ID)).thenReturn(true);
        when(taskRepository.findByIdAndDeletedFalse(TASK_ID)).thenReturn(Optional.of(task));
        when(attachmentRepository.findByIdAndTask_Id(999L, TASK_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> attachmentService.getForDownload(PROJECT_ID, TASK_ID, 999L, OWNER_ID))
                .isInstanceOf(EntityNotFoundException.class);
    }
}
