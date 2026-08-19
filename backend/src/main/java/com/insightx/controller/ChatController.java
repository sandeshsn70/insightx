package com.insightx.controller;

import com.insightx.dto.AskRequest;
import com.insightx.model.ChatMessage;
import com.insightx.repository.ChatMessageRepository;
import com.insightx.repository.SalesRecordRepository;
import com.insightx.service.LLMService;
import com.insightx.service.MlClientService;
import com.insightx.service.RagService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// this is the endpoint the chat box in the dashboard calls.
// it looks at the question and decides: is this a forecast question, a "why" question,
// or a general question that should be answered from uploaded documents (RAG)?
@RestController
@RequestMapping("/api/chat")
public class ChatController {

    @Autowired private ChatMessageRepository chatMessageRepository;
    @Autowired private SalesRecordRepository salesRecordRepository;
    @Autowired private RagService ragService;
    @Autowired private LLMService llmService;
    @Autowired private MlClientService mlClientService;

    @PostMapping("/ask")
    public Map<String, Object> ask(@RequestBody AskRequest request) {
        String question = request.getQuestion() == null ? "" : request.getQuestion().toLowerCase();
        Map<String, Object> result;

        if (containsAny(question, "predict", "forecast", "next month", "next quarter", "will be")) {
            result = handleForecastQuestion(request.getQuestion());
        } else if (containsAny(question, "why", "drop", "decline", "fell", "decreased", "root cause")) {
            result = handleWhyQuestion(request.getQuestion());
        } else {
            result = handleGeneralQuestion(request.getQuestion());
        }

        ChatMessage message = new ChatMessage();
        message.setSessionId(request.getSessionId());
        message.setQuestion(request.getQuestion());
        message.setAnswer((String) result.get("answer"));
        message.setCreatedAt(LocalDateTime.now());
        chatMessageRepository.save(message);

        return result;
    }

    @GetMapping("/history")
    public List<ChatMessage> history(@RequestParam String sessionId) {
        return chatMessageRepository.findBySessionIdOrderByCreatedAtAsc(sessionId);
    }

    private Map<String, Object> handleForecastQuestion(String question) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("history", monthlyHistory());
        payload.put("periods", 3);
        Map forecastResult = mlClientService.getForecast(payload);

        String context = "Forecast for the next 3 months, produced by an XGBoost model trained " +
                "on this company's historical monthly revenue: " + forecastResult;

        String answer = llmService.ask(
            "You are a business intelligence assistant. Explain forecast numbers simply, " +
            "in 3-4 sentences, for a non-technical business owner.",
            question + "\n\n" + context
        );

        Map<String, Object> result = new HashMap<>();
        result.put("type", "forecast");
        result.put("answer", answer);
        result.put("data", forecastResult);
        return result;
    }

    private Map<String, Object> handleWhyQuestion(String question) {
        List<Object[]> monthly = salesRecordRepository.getMonthlyRevenue();

        if (monthly.size() < 2) {
            Map<String, Object> result = new HashMap<>();
            result.put("type", "why");
            result.put("answer", "I need at least two months of data to explain a change. Please upload more historical data.");
            return result;
        }

        String currentMonth = (String) monthly.get(monthly.size() - 1)[0];
        String prevMonth = (String) monthly.get(monthly.size() - 2)[0];

        Map<String, Object> currentByProduct = toMap(salesRecordRepository.getProductRevenueForMonth(currentMonth));
        Map<String, Object> prevByProduct = toMap(salesRecordRepository.getProductRevenueForMonth(prevMonth));

        Map<String, Object> payload = new HashMap<>();
        payload.put("current", currentByProduct);
        payload.put("previous", prevByProduct);
        Map rootCauseResult = mlClientService.getRootCause(payload);

        String context = "Revenue by product, current month (" + currentMonth + ") vs previous month (" +
                prevMonth + "), sorted by biggest change: " + rootCauseResult;

        String answer = llmService.ask(
            "You are a business intelligence assistant. Explain WHY a metric changed using the " +
            "breakdown data given, then give 2-3 short, concrete recommendations.",
            question + "\n\n" + context
        );

        Map<String, Object> result = new HashMap<>();
        result.put("type", "why");
        result.put("answer", answer);
        result.put("data", rootCauseResult);
        return result;
    }

    private Map<String, Object> handleGeneralQuestion(String question) {
        List<String> chunks = ragService.searchRelevantChunks(question, 4);
        String context = String.join("\n---\n", chunks);

        String answer = llmService.ask(
            "You are a business intelligence assistant for InsightX. Use the given context from " +
            "the company's uploaded documents to answer. If the context is empty or irrelevant, " +
            "answer generally and say you don't have specific data on that.",
            question + "\n\nContext:\n" + context
        );

        Map<String, Object> result = new HashMap<>();
        result.put("type", "general");
        result.put("answer", answer);
        return result;
    }

    private List<Map<String, Object>> monthlyHistory() {
        List<Object[]> monthly = salesRecordRepository.getMonthlyRevenue();
        List<Map<String, Object>> history = new ArrayList<>();
        for (Object[] row : monthly) {
            Map<String, Object> point = new HashMap<>();
            point.put("date", row[0]);
            point.put("value", ((Number) row[1]).doubleValue());
            history.add(point);
        }
        return history;
    }

    private Map<String, Object> toMap(List<Object[]> rows) {
        Map<String, Object> map = new HashMap<>();
        for (Object[] row : rows) {
            map.put((String) row[0], ((Number) row[1]).doubleValue());
        }
        return map;
    }

    private boolean containsAny(String text, String... keywords) {
        for (String k : keywords) {
            if (text.contains(k)) return true;
        }
        return false;
    }
}
