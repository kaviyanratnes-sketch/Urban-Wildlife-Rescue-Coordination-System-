package wildliferescue.service;

import java.util.concurrent.Callable;

import wildliferescue.model.RescueIncident;

/** A job for a worker thread: registers one report. */
public class ReportTask implements Callable<String> {

    private IncidentManager manager;
    private RescueIncident incident;

    public ReportTask(IncidentManager manager, RescueIncident incident) {
        this.manager = manager;
        this.incident = incident;
    }

    @Override
    public String call() {
        return manager.addIncidentWithoutSaving(incident);
    }
}
