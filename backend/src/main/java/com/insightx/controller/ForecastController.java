package com.insightx.controller;

import com.insightx.repository.SalesRecordRepository;
import com.insightx.service.MlClientService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/forecast")
public class ForecastController {

    @Autowired
    private SalesRecordRepository salesRecordRepository;

    @Autowired
    private MlClientService mlClientService;

    @GetMapping
    public Map getForecast(@RequestParam(defaultValue = "3") int periods) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("history", monthlyHistory());
        payload.put("periods", periods);
        return mlClientService.getForecast(payload);
    }

    @GetMapping("/anomalies")
    public Map getAnomalies() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("history", monthlyHistory());
        return mlClientService.getAnomalies(payload);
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
}
