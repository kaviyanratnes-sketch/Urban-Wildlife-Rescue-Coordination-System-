package wildliferescue;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import wildliferescue.exception.InvalidInputException;
import wildliferescue.model.IncidentStatus;
import wildliferescue.model.Role;
import wildliferescue.service.AccessControl;

/** Tests for the roles and the coordinator PIN. */
public class AccessTest {

    @Test
    public void reporterCanOnlyReportAndLoadCsv() {
        assertTrue(Role.REPORTER.canUse(1));
        assertTrue(Role.REPORTER.canUse(10));
        assertFalse(Role.REPORTER.canUse(2));
        assertFalse(Role.REPORTER.canUse(5));
        assertFalse(Role.REPORTER.canUse(8));
    }

    @Test
    public void coordinatorCanUseEverythingExceptUpdateStatus() {
        for (int option = 1; option <= 11; option++) {
            assertEquals("option " + option, option != 8, Role.COORDINATOR.canUse(option));
        }
    }

    @Test
    public void rescueTeamCanReportViewAndUpdate() {
        assertTrue(Role.RESCUE_TEAM.canUse(1));
        assertTrue(Role.RESCUE_TEAM.canUse(2));
        assertTrue(Role.RESCUE_TEAM.canUse(8));
        assertFalse(Role.RESCUE_TEAM.canUse(7));
        assertFalse(Role.RESCUE_TEAM.canUse(10));
    }

    @Test
    public void everyRoleCanLogOut() {
        for (Role role : Role.values()) {
            assertTrue(role.canUse(0));
        }
    }

    @Test
    public void correctPinIsAcceptedAndWrongPinIsNot() {
        AccessControl access = new AccessControl();
        assertTrue(access.isCorrect(AccessControl.DEFAULT_PIN));
        assertFalse(access.isCorrect("0000"));
    }

    @Test
    public void pinMustBeFourDigits() throws Exception {
        String[] bad = {"123", "12345", "abcd", "12 4", "", null};
        for (String pin : bad) {
            try {
                AccessControl.checkFormat(pin);
                fail("PIN should be rejected: " + pin);
            } catch (InvalidInputException e) {
                // expected
            }
        }
        AccessControl.checkFormat("4821");
    }

    @Test
    public void statusStepsForTheTeamMenu() {
        assertEquals(IncidentStatus.IN_PROGRESS, IncidentStatus.ASSIGNED.next());
        assertEquals(IncidentStatus.COMPLETED, IncidentStatus.IN_PROGRESS.next());
    }
}
