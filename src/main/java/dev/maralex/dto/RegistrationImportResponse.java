package dev.maralex.dto;

import java.util.List;

public class RegistrationImportResponse {
    private int requestsCreated;
    private int emailsSent;
    private int emailsFailed;
    private List<RegistrationImportItem> items;

    public int getRequestsCreated() { return requestsCreated; }
    public void setRequestsCreated(int requestsCreated) { this.requestsCreated = requestsCreated; }
    public int getEmailsSent() { return emailsSent; }
    public void setEmailsSent(int emailsSent) { this.emailsSent = emailsSent; }
    public int getEmailsFailed() { return emailsFailed; }
    public void setEmailsFailed(int emailsFailed) { this.emailsFailed = emailsFailed; }
    public List<RegistrationImportItem> getItems() { return items; }
    public void setItems(List<RegistrationImportItem> items) { this.items = items; }
}
