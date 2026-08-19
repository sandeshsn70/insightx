package com.insightx.model;

import jakarta.persistence.*;
import java.time.LocalDate;

// this is where every row from an uploaded CSV/Excel file ends up
@Entity
@Table(name = "sales_records")
public class SalesRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long fileId;
    private LocalDate recordDate;
    private String product;
    private String region;
    private Double revenue;
    private Double cost;
    private Integer quantity;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getFileId() { return fileId; }
    public void setFileId(Long fileId) { this.fileId = fileId; }

    public LocalDate getRecordDate() { return recordDate; }
    public void setRecordDate(LocalDate recordDate) { this.recordDate = recordDate; }

    public String getProduct() { return product; }
    public void setProduct(String product) { this.product = product; }

    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region; }

    public Double getRevenue() { return revenue; }
    public void setRevenue(Double revenue) { this.revenue = revenue; }

    public Double getCost() { return cost; }
    public void setCost(Double cost) { this.cost = cost; }

    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
}
