package ch.ssgn.clubmanager.backend.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.lang.reflect.Method;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

class EventControllerUnitTest {

    @Test
    void getEvent_declaresAllowedRoles() throws NoSuchMethodException {
        Method getEventMethod = EventController.class.getMethod("getEvent", UUID.class);

        PreAuthorize preAuthorize = getEventMethod.getAnnotation(PreAuthorize.class);

        assertNotNull(preAuthorize);
        assertEquals("hasAnyRole('ADMIN','TRAINER','MEMBER')", preAuthorize.value());
    }

    @Test
    void getEventStatistics_declaresEligibleAuthenticatedRoles() throws NoSuchMethodException {
        Method getEventStatisticsMethod = EventController.class.getMethod("getEventStatistics", UUID.class);

        PreAuthorize preAuthorize = getEventStatisticsMethod.getAnnotation(PreAuthorize.class);

        assertNotNull(preAuthorize);
        assertEquals("hasAnyRole('ADMIN','TRAINER')", preAuthorize.value());
    }
}
