package wildliferescue.service;

import wildliferescue.model.PriorityLevel;
import wildliferescue.model.RescueIncident;

/**
 * Works out how urgent an incident is. The score is out of 100:
 * condition points + 30 if the animal is in immediate danger + 5 for each animal (maximum 20)
 * + the risk points of the place it is in.
 */
public class PriorityCalculator {

    public int calculateScore(RescueIncident incident) {
        int score = incident.getCondition().getPoints();
        if (incident.isImmediateDanger()) {
            score = score + 30;
        }
        int animalPoints = incident.getAnimalCount() * 5;
        if (animalPoints > 20) {
            animalPoints = 20;
        }
        score = score + animalPoints;
        score = score + incident.getEnvironment().getRiskPoints();
        return score;
    }

    // calculates the score and stores the score and the level in the incident
    public void assess(RescueIncident incident) {
        int score = calculateScore(incident);
        incident.setPriority(score, PriorityLevel.fromScore(score));
    }
}
