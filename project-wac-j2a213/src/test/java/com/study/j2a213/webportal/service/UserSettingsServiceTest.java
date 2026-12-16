package com.study.j2a213.webportal.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.study.j2a213.webportal.bean.Ddata;
import com.study.j2a213.webportal.bean.UserData;
import com.study.j2a213.webportal.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class UserSettingsServiceTest {
    @Mock
    private UserRepository user_repository;

    @InjectMocks
    private UserService user_service;

    @Test
    void teacherCannotReadClassOutsideCurrentAssignments() {
        when(user_repository.findEnabledRole("teacher01")).thenReturn("TEACHER");
        when(user_repository.isTeacherAssignedToClass("teacher01", 2026, "J2A2"))
                .thenReturn(false);

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> user_service.getClassStudents("teacher01", 2026, "J2A2"));

        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
        verify(user_repository, never()).findCurrentStudents(2026, "J2A2");
    }

    @Test
    void teacherCannotMoveStudentToUnassignedClass() {
        when(user_repository.findEnabledRole("teacher01")).thenReturn("TEACHER");
        when(user_repository.isTeacherAssignedToClass("teacher01", 2026, "J2A1"))
                .thenReturn(true);
        when(user_repository.isTeacherAssignedToClass("teacher01", 2026, "J2A2"))
                .thenReturn(false);

        assertThrows(ResponseStatusException.class, () -> user_service.moveStudent(
                "teacher01", "student01", 2026, "J2A1", 2026, "J2A2", 3));

        verify(user_repository, never()).findEnabledRoleForUpdate("student01");
        verify(user_repository, never()).endAllCurrentAssignments("student01");
    }

    @Test
    void moveEndsCurrentAssignmentsBeforeAddingTheNewOne() {
        when(user_repository.findEnabledRole("teacher01")).thenReturn("TEACHER");
        when(user_repository.isTeacherAssignedToClass("teacher01", 2026, "J2A1"))
                .thenReturn(true);
        when(user_repository.findEnabledRoleForUpdate("student01")).thenReturn("STUDENT");
        when(user_repository.hasCurrentAssignment("student01", 2026, "J2A1"))
                .thenReturn(true);

        user_service.moveStudent(
                "teacher01", "student01", 2026, "J2A1", 2026, "J2A1", 4);

        InOrder in_order = inOrder(user_repository);
        in_order.verify(user_repository).endAllCurrentAssignments("student01");
        in_order.verify(user_repository).insertOrReactivateAssignment(
                new Ddata("student01", 2026, "J2A1", 4, true));
    }

    @Test
    void disablingStudentRequiresCurrentMembershipInManagedClass() {
        when(user_repository.findEnabledRole("teacher01")).thenReturn("TEACHER");
        when(user_repository.isTeacherAssignedToClass("teacher01", 2026, "J2A1"))
                .thenReturn(true);
        when(user_repository.findEnabledRoleForUpdate("student02")).thenReturn("STUDENT");
        when(user_repository.hasCurrentAssignment("student02", 2026, "J2A1"))
                .thenReturn(false);

        assertThrows(ResponseStatusException.class, () -> user_service.disableStudent(
                "teacher01", "student02", 2026, "J2A1"));

        verify(user_repository, never()).updateManagedUserEnabled("student02", false);
    }

    @Test
    void disablingStudentOnlyChangesEnabledFlagAndKeepsAssignmentHistory() {
        when(user_repository.findEnabledRole("teacher01")).thenReturn("TEACHER");
        when(user_repository.isTeacherAssignedToClass("teacher01", 2026, "J2A1"))
                .thenReturn(true);
        when(user_repository.findEnabledRoleForUpdate("student01")).thenReturn("STUDENT");
        when(user_repository.hasCurrentAssignment("student01", 2026, "J2A1"))
                .thenReturn(true);
        when(user_repository.updateManagedUserEnabled("student01", false)).thenReturn(true);

        user_service.disableStudent("teacher01", "student01", 2026, "J2A1");

        verify(user_repository).updateManagedUserEnabled("student01", false);
        verify(user_repository, never()).endAllCurrentAssignments("student01");
        verify(user_repository, never()).insertOrReactivateAssignment(
                org.mockito.ArgumentMatchers.any());
    }

    @Test
    void adminCanUseCurrentClassesWithoutTeacherAssignment() {
        when(user_repository.findEnabledRole("admin01")).thenReturn("ADMIN");
        when(user_repository.isCurrentClass(2026, "J2A1")).thenReturn(true);

        user_service.getClassStudents("admin01", 2026, "J2A1");

        verify(user_repository).findCurrentStudents(2026, "J2A1");
    }

    @Test
    void addingStudentCreatesAccountAndCurrentAssignmentTogether() {
        when(user_repository.findEnabledRole("teacher01")).thenReturn("TEACHER");
        when(user_repository.isTeacherAssignedToClass("teacher01", 2026, "J2A1"))
                .thenReturn(true);
        when(user_repository.user_mAdd(org.mockito.ArgumentMatchers.any())).thenReturn(true);
        when(user_repository.user_dAdd(org.mockito.ArgumentMatchers.any())).thenReturn(true);

        user_service.addStudentToClass(
                "teacher01",
                new UserData("student03", "pass1234", "生徒", "student@example.com", "STUDENT", true),
                2026,
                "J2A1",
                5);

        InOrder in_order = inOrder(user_repository);
        in_order.verify(user_repository).user_mAdd(
                new UserData("student03", "pass1234", "生徒", "student@example.com", "STUDENT", true));
        in_order.verify(user_repository).user_dAdd(
                new Ddata("student03", 2026, "J2A1", 5, true));
    }

}
