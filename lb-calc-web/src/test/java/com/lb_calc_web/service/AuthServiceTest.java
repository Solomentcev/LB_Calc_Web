package com.lb_calc_web.service;

import com.lb_calc_web.security.jwt.JwtService;
import com.lb_calc_web.domain.attributes.Role;
import com.lb_calc_web.domain.model.Employee;
import static org.mockito.ArgumentMatchers.eq;
import java.util.concurrent.CompletableFuture;
import org.springframework.transaction.support.TransactionSynchronizationUtils;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import com.lb_calc_web.event.UserEventType;
import com.lb_calc_web.event.UserEvent;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.dao.DataIntegrityViolationException;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class AuthServiceTest {

    @Test
    void refresh_shouldRejectTokenWithUnexpectedType() {
        EmployeeService employeeService = mock(EmployeeService.class);
        JwtService jwtService = mock(JwtService.class);
        Claims claims = mock(Claims.class);

        AuthService authService = new AuthService(
                employeeService,
                mock(com.lb_calc_web.security.EmployeeUserDetailsService.class),
                mock(PasswordEncoder.class),
                jwtService,
                mock(KafkaTemplate.class),
                "user-events"
        );

        when(jwtService.getRefreshClaims("signed-token")).thenReturn(claims);
        when(jwtService.isRefresh(claims)).thenReturn(false);

        assertThrows(
                JwtException.class,
                () -> authService.refresh("signed-token")
        );

        verifyNoInteractions(employeeService);
        verify(jwtService, never()).generateAccessToken(any());
        verify(jwtService, never()).generateRefreshToken(any());
    }

    @Test
    void refresh_shouldLoadPrincipalOnceAndSetSecurityContext() {
        EmployeeService employeeService = mock(EmployeeService.class);
        com.lb_calc_web.security.EmployeeUserDetailsService userDetailsService =
                mock(com.lb_calc_web.security.EmployeeUserDetailsService.class);
        JwtService jwtService = mock(JwtService.class);
        Claims claims = mock(Claims.class);
        com.lb_calc_web.security.EmployeePrincipal principal =
                new com.lb_calc_web.security.EmployeePrincipal(
                        42L, "user@example.com", "encoded", Role.ROLE_MANAGER, true);

        when(jwtService.getRefreshClaims("refresh-token")).thenReturn(claims);
        when(jwtService.isRefresh(claims)).thenReturn(true);
        when(claims.getSubject()).thenReturn("user@example.com");
        when(userDetailsService.loadUserByUsername("user@example.com")).thenReturn(principal);
        when(jwtService.generateAccessToken(principal)).thenReturn("new-access");
        when(jwtService.generateRefreshToken(principal)).thenReturn("new-refresh");

        AuthService authService = new AuthService(
                employeeService,
                userDetailsService,
                mock(PasswordEncoder.class),
                jwtService,
                mock(KafkaTemplate.class),
                "user-events"
        );

        try {
            org.springframework.security.core.context.SecurityContextHolder.clearContext();
            org.springframework.security.core.context.SecurityContextHolder.getContext()
                    .setAuthentication(null);

            var tokens = authService.refresh("refresh-token");

            org.junit.jupiter.api.Assertions.assertEquals("new-access", tokens.accessToken());
            org.junit.jupiter.api.Assertions.assertEquals("new-refresh", tokens.refreshToken());
            org.junit.jupiter.api.Assertions.assertSame(
                    principal,
                    org.springframework.security.core.context.SecurityContextHolder.getContext()
                            .getAuthentication().getPrincipal());
            verify(userDetailsService, times(1)).loadUserByUsername("user@example.com");
        } finally {
            org.springframework.security.core.context.SecurityContextHolder.clearContext();
        }
    }

    @Test
    void publishEvent_shouldWaitForSuccessfulTransactionCommit() {
        KafkaTemplate<String, UserEvent> kafkaTemplate = mock(KafkaTemplate.class);
        when(kafkaTemplate.send(eq("user-events"), eq("42"), any(UserEvent.class)))
                .thenReturn(CompletableFuture.completedFuture(null));

        AuthService authService = new AuthService(
                mock(EmployeeService.class),
                mock(com.lb_calc_web.security.EmployeeUserDetailsService.class),
                mock(PasswordEncoder.class),
                mock(JwtService.class),
                kafkaTemplate,
                "user-events"
        );

        TransactionSynchronizationManager.setActualTransactionActive(true);
        TransactionSynchronizationManager.initSynchronization();
        try {
            authService.publishEvent(UserEventType.USER_REGISTERED, 42L, "user@example.com");
            verifyNoInteractions(kafkaTemplate);

            TransactionSynchronizationUtils.invokeAfterCommit(
                    TransactionSynchronizationManager.getSynchronizations()
            );

            verify(kafkaTemplate).send(eq("user-events"), eq("42"), any(UserEvent.class));
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
            TransactionSynchronizationManager.setActualTransactionActive(false);
        }
    }

    @Test
    void publishEvent_shouldNotSendWhenTransactionRollsBack() {
        KafkaTemplate<String, UserEvent> kafkaTemplate = mock(KafkaTemplate.class);
        AuthService authService = new AuthService(
                mock(EmployeeService.class),
                mock(com.lb_calc_web.security.EmployeeUserDetailsService.class),
                mock(PasswordEncoder.class),
                mock(JwtService.class),
                kafkaTemplate,
                "user-events"
        );

        TransactionSynchronizationManager.setActualTransactionActive(true);
        TransactionSynchronizationManager.initSynchronization();
        try {
            authService.publishEvent(UserEventType.USER_REGISTERED, 42L, "user@example.com");
            TransactionSynchronizationUtils.invokeAfterCompletion(
                    TransactionSynchronizationManager.getSynchronizations(),
                    org.springframework.transaction.support.TransactionSynchronization.STATUS_ROLLED_BACK
            );
            verifyNoInteractions(kafkaTemplate);
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
            TransactionSynchronizationManager.setActualTransactionActive(false);
        }
    }


    @Test
    void registration_shouldRejectMissingPasswordBeforeDatabaseAccess() {
        EmployeeService employeeService = mock(EmployeeService.class);

        AuthService authService = new AuthService(
                employeeService,
                mock(com.lb_calc_web.security.EmployeeUserDetailsService.class),
                mock(PasswordEncoder.class),
                mock(JwtService.class),
                mock(KafkaTemplate.class),
                "user-events"
        );

        org.junit.jupiter.api.Assertions.assertThrows(
                IllegalArgumentException.class,
                () -> authService.registration("Иван", "Иванов", "user@example.com", null, null)
        );

        verifyNoInteractions(employeeService);
    }

    @Test
    void changePassword_shouldRejectBlankPasswordBeforeDatabaseAccess() {
        EmployeeService employeeService = mock(EmployeeService.class);
        AuthService authService = new AuthService(
                employeeService,
                mock(com.lb_calc_web.security.EmployeeUserDetailsService.class),
                mock(PasswordEncoder.class),
                mock(JwtService.class),
                mock(KafkaTemplate.class),
                "user-events"
        );

        org.junit.jupiter.api.Assertions.assertThrows(
                IllegalArgumentException.class,
                () -> authService.changePassword(1L, " ")
        );

        verifyNoInteractions(employeeService);
    }


    @Test
    void registration_shouldTranslateUniqueEmailConstraintViolation() {
        EmployeeService employeeService = mock(EmployeeService.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        KafkaTemplate<String, UserEvent> kafkaTemplate = mock(KafkaTemplate.class);

        when(passwordEncoder.encode("secret")).thenReturn("encoded");
        doThrow(new IllegalStateException("Email уже используется"))
                .when(employeeService).create(any(Employee.class), eq("encoded"));

        AuthService authService = new AuthService(
                employeeService,
                mock(com.lb_calc_web.security.EmployeeUserDetailsService.class),
                passwordEncoder,
                mock(JwtService.class),
                kafkaTemplate,
                "user-events"
        );

        IllegalStateException exception = org.junit.jupiter.api.Assertions.assertThrows(
                IllegalStateException.class,
                () -> authService.registration(
                    "Иван", "Иванов", "user@example.com", "secret", "secret")
        );

        org.junit.jupiter.api.Assertions.assertEquals("Email уже используется", exception.getMessage());
        verifyNoInteractions(kafkaTemplate);
    }


    @Test
    void publishEvent_shouldSwallowSynchronousKafkaFailure() {
        KafkaTemplate<String, UserEvent> kafkaTemplate = mock(KafkaTemplate.class);
        when(kafkaTemplate.send(eq("user-events"), eq("42"), any(UserEvent.class)))
                .thenThrow(new IllegalStateException("Kafka недоступен"));

        AuthService authService = new AuthService(
                mock(EmployeeService.class),
                mock(com.lb_calc_web.security.EmployeeUserDetailsService.class),
                mock(PasswordEncoder.class),
                mock(JwtService.class),
                kafkaTemplate,
                "user-events"
        );

        org.junit.jupiter.api.Assertions.assertDoesNotThrow(
                () -> authService.publishEvent(
                        UserEventType.USER_REGISTERED, 42L, "user@example.com")
        );

        verify(kafkaTemplate).send(eq("user-events"), eq("42"), any(UserEvent.class));
    }

    @Test
    void createEmployee_shouldPropagateNonEmailConstraintViolation() {
        EmployeeService employeeService = mock(EmployeeService.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);

        when(passwordEncoder.encode("secret")).thenReturn("encoded");
        DataIntegrityViolationException violation =
                new DataIntegrityViolationException("foreign key violation");
        doThrow(violation).when(employeeService).create(any(Employee.class), eq("encoded"));

        AuthService authService = new AuthService(
                employeeService,
                mock(com.lb_calc_web.security.EmployeeUserDetailsService.class),
                passwordEncoder,
                mock(JwtService.class),
                mock(KafkaTemplate.class),
                "user-events"
        );

        DataIntegrityViolationException thrown = org.junit.jupiter.api.Assertions.assertThrows(
                DataIntegrityViolationException.class,
                () -> authService.createEmployee(
                    "Иван", "Иванов", "user@example.com", Role.ROLE_MANAGER,
                    "secret", "secret")
        );

        org.junit.jupiter.api.Assertions.assertSame(violation, thrown);
    }

}
