package com.insightx.repository;

import com.insightx.model.SalesRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface SalesRecordRepository extends JpaRepository<SalesRecord, Long> {

    // revenue grouped by month, e.g. "2025-01" -> 45000
    @Query(value = "SELECT to_char(record_date, 'YYYY-MM') as month, SUM(revenue) as total " +
            "FROM sales_records GROUP BY month ORDER BY month", nativeQuery = true)
    List<Object[]> getMonthlyRevenue();

    @Query(value = "SELECT product, SUM(revenue) as total FROM sales_records " +
            "GROUP BY product ORDER BY total DESC LIMIT 5", nativeQuery = true)
    List<Object[]> getTopProducts();

    @Query(value = "SELECT region, SUM(revenue) as total FROM sales_records " +
            "GROUP BY region ORDER BY total DESC", nativeQuery = true)
    List<Object[]> getRevenueByRegion();

    // used by the "why did sales drop" root-cause analysis
    @Query(value = "SELECT product, SUM(revenue) FROM sales_records " +
            "WHERE to_char(record_date,'YYYY-MM') = ?1 GROUP BY product", nativeQuery = true)
    List<Object[]> getProductRevenueForMonth(String month);

    @Query(value = "SELECT region, SUM(revenue) FROM sales_records " +
            "WHERE to_char(record_date,'YYYY-MM') = ?1 GROUP BY region", nativeQuery = true)
    List<Object[]> getRegionRevenueForMonth(String month);
}
