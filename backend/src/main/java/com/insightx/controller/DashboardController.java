package com.insightx.controller;

import com.insightx.repository.SalesRecordRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    @Autowired
    private SalesRecordRepository salesRecordRepository;

    @GetMapping("/summary")
    public Map<String, Object> summary() {
        List<Object[]> monthly = salesRecordRepository.getMonthlyRevenue();

        List<Map<String, Object>> monthlyTrend = new ArrayList<>();
        double totalRevenue = 0;
        for (Object[] row : monthly) {
            String month = (String) row[0];
            double total = ((Number) row[1]).doubleValue();
            totalRevenue += total;

            Map<String, Object> point = new HashMap<>();
            point.put("month", month);
            point.put("revenue", total);
            monthlyTrend.add(point);
        }

        double growth = 0;
        if (monthlyTrend.size() >= 2) {
            double last = (double) monthlyTrend.get(monthlyTrend.size() - 1).get("revenue");
            double prev = (double) monthlyTrend.get(monthlyTrend.size() - 2).get("revenue");
            growth = prev == 0 ? 0 : ((last - prev) / prev) * 100;
        }

        List<Map<String, Object>> topProducts = new ArrayList<>();
        for (Object[] row : salesRecordRepository.getTopProducts()) {
            Map<String, Object> p = new HashMap<>();
            p.put("product", row[0]);
            p.put("revenue", ((Number) row[1]).doubleValue());
            topProducts.add(p);
        }

        List<Map<String, Object>> byRegion = new ArrayList<>();
        for (Object[] row : salesRecordRepository.getRevenueByRegion()) {
            Map<String, Object> r = new HashMap<>();
            r.put("region", row[0]);
            r.put("revenue", ((Number) row[1]).doubleValue());
            byRegion.add(r);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("totalRevenue", totalRevenue);
        result.put("monthOverMonthGrowth", Math.round(growth * 100.0) / 100.0);
        result.put("monthlyTrend", monthlyTrend);
        result.put("topProducts", topProducts);
        result.put("revenueByRegion", byRegion);
        return result;
    }
}
