package wildliferescue;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import wildliferescue.model.PriorityLevel;
import wildliferescue.model.RescueIncident;
import wildliferescue.service.PriorityCalculator;

public class PriorityCalculatorTest {

    private PriorityCalculator calculator = new PriorityCalculator();

    @Test
    public void injuredBirdInDangerOnRoadIsCritical() throws Exception {
        RescueIncident i = TestData.incident("BIRD", "INJURED", "ROAD", "Colombo", 1, true);
        calculator.assess(i);
        assertEquals(85, i.getPriorityScore());   // 30 + 30 + 5 + 20
        assertEquals(PriorityLevel.CRITICAL, i.getPriorityLevel());
    }

    @Test
    public void displacedSingleAnimalInParkIsLow() throws Exception {
        RescueIncident i = TestData.incident("BIRD", "DISPLACED", "PARK", "Colombo", 1, false);
        assertEquals(20, calculator.calculateScore(i));   // 10 + 0 + 5 + 5
        assertEquals(PriorityLevel.LOW, PriorityLevel.fromScore(20));
    }

    @Test
    public void animalPointsStopAtTwenty() throws Exception {
        RescueIncident four = TestData.incident("BIRD", "DISPLACED", "PARK", "Colombo", 4, false);
        RescueIncident fifty = TestData.incident("BIRD", "DISPLACED", "PARK", "Colombo", 50, false);
        assertEquals(calculator.calculateScore(four), calculator.calculateScore(fifty));
    }

    @Test
    public void highestPossibleScoreIsOneHundred() throws Exception {
        assertEquals(100, calculator.calculateScore(TestData.incident("BIRD", "INJURED", "ROAD", "Colombo", 20, true)));
    }

    @Test
    public void levelBoundaries() {
        assertEquals(PriorityLevel.LOW, PriorityLevel.fromScore(29));
        assertEquals(PriorityLevel.MEDIUM, PriorityLevel.fromScore(30));
        assertEquals(PriorityLevel.MEDIUM, PriorityLevel.fromScore(54));
        assertEquals(PriorityLevel.HIGH, PriorityLevel.fromScore(55));
        assertEquals(PriorityLevel.HIGH, PriorityLevel.fromScore(74));
        assertEquals(PriorityLevel.CRITICAL, PriorityLevel.fromScore(75));
    }

    @Test
    public void moreUrgentIncidentComesFirstWhenSorted() throws Exception {
        RescueIncident low = TestData.incident("BIRD", "DISPLACED", "PARK", "Colombo", 1, false);
        RescueIncident critical = TestData.incident("BIRD", "INJURED", "ROAD", "Colombo", 1, true);
        calculator.assess(low);
        calculator.assess(critical);
        assertTrue(critical.compareTo(low) < 0);
        assertTrue(low.compareTo(critical) > 0);
    }
}
