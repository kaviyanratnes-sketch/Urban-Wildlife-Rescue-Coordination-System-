package wildliferescue;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.Arrays;

import org.junit.Test;

import wildliferescue.exception.InvalidInputException;
import wildliferescue.model.Animal;
import wildliferescue.model.Bird;
import wildliferescue.model.Condition;
import wildliferescue.model.IncidentStatus;
import wildliferescue.model.Mammal;
import wildliferescue.model.Person;
import wildliferescue.model.Reptile;
import wildliferescue.model.Reporter;
import wildliferescue.model.RescueTeam;
import wildliferescue.model.TeamMember;

public class ModelTest {

    @Test
    public void createAnimalGivesTheRightSubclass() throws Exception {
        assertTrue(Animal.createAnimal("bird", "Owl") instanceof Bird);
        assertTrue(Animal.createAnimal("REPTILE", "Cobra") instanceof Reptile);
        assertTrue(Animal.createAnimal("Mammal", "Monkey") instanceof Mammal);
    }

    @Test
    public void subclassesBehaveDifferently() throws Exception {
        Animal bird = Animal.createAnimal("BIRD", "Owl");
        Animal reptile = Animal.createAnimal("REPTILE", "Cobra");
        assertEquals("BIRD_HANDLING", bird.getRequiredSkill());
        assertEquals("REPTILE_HANDLING", reptile.getRequiredSkill());
        assertFalse(bird.getAdvice().equals(reptile.getAdvice()));
    }

    @Test
    public void personsDescribeTheirOwnRole() throws Exception {
        Person reporter = new Reporter("Amal", "0771234567", "");
        Person member = new TeamMember("Nimal", "Vet");
        assertEquals("Reporter", reporter.getRole());
        assertEquals("Vet", member.getRole());
    }

    @Test(expected = InvalidInputException.class)
    public void unknownAnimalTypeIsRejected() throws Exception {
        Animal.createAnimal("FISH", "Shark");
    }

    @Test(expected = InvalidInputException.class)
    public void unknownConditionIsRejected() throws Exception {
        Condition.fromText("SLEEPY");
    }

    @Test(expected = InvalidInputException.class)
    public void nameCannotBeEmpty() throws Exception {
        new TeamMember("  ", "Vet");
    }

    @Test
    public void badPhoneNumbersAreRejected() {
        for (String phone : new String[] {"123", "abc1234567", "", "1234567890123456"}) {
            try {
                Reporter.checkPhone(phone);
                fail("accepted " + phone);
            } catch (InvalidInputException expected) {
                // correct
            }
        }
    }

    @Test
    public void goodPhoneAndEmailAreAccepted() throws Exception {
        Reporter.checkPhone("+94 77 123 4567");
        Reporter.checkEmail("amal@mail.lk");
        Reporter.checkEmail("");
    }

    @Test(expected = InvalidInputException.class)
    public void badEmailIsRejected() throws Exception {
        Reporter.checkEmail("not-an-email");
    }

    @Test
    public void incidentNeedsAddressAndArea() throws Exception {
        try {
            TestData.incident("BIRD", "INJURED", "ROAD", " ", 1, false);
            fail("accepted an empty area");
        } catch (InvalidInputException expected) {
            // correct
        }
    }

    @Test
    public void rooftopAndWaterNeedAnExtraSkill() throws Exception {
        assertEquals(Arrays.asList("BIRD_HANDLING", "HEIGHT_RESCUE"),
                TestData.incident("BIRD", "TRAPPED", "ROOFTOP", "Colombo", 1, false).getRequiredSkills());
        assertEquals(Arrays.asList("MAMMAL_HANDLING", "WATER_RESCUE"),
                TestData.incident("MAMMAL", "TRAPPED", "WATER", "Colombo", 1, false).getRequiredSkills());
        assertEquals(Arrays.asList("BIRD_HANDLING"),
                TestData.incident("BIRD", "TRAPPED", "ROAD", "Colombo", 1, false).getRequiredSkills());
    }

    @Test
    public void statusMovesOneStepAtATime() {
        assertEquals(IncidentStatus.ASSIGNED, IncidentStatus.PENDING_ASSIGNMENT.next());
        assertEquals(IncidentStatus.COMPLETED, IncidentStatus.IN_PROGRESS.next());
        assertEquals(null, IncidentStatus.COMPLETED.next());
        assertTrue(IncidentStatus.ASSIGNED.isActive());
        assertFalse(IncidentStatus.COMPLETED.isActive());
    }

    @Test
    public void teamEquipmentIgnoresCase() throws Exception {
        RescueTeam team = TestData.team("T1", "Colombo", "BIRD", 2);
        assertTrue(team.hasEquipment("net"));
        assertTrue(team.hasEquipment("ANIMAL CARRIER"));
        assertFalse(team.hasEquipment("Snake tongs"));
    }

    @Test(expected = InvalidInputException.class)
    public void teamMaximumMustBeInRange() throws Exception {
        TestData.team("T1", "Colombo", "BIRD", 0);
    }
}
