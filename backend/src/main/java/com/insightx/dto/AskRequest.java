package com.insightx.dto;

// body sent from the frontend chat box, e.g. {"question": "why did sales drop?", "sessionId": "abc"}
public class AskRequest {
    private String question;
    private String sessionId;

    public String getQuestion() { return question; }
    public void setQuestion(String question) { this.question = question; }

    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }
}
