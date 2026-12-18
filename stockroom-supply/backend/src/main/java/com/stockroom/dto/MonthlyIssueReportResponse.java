package com.stockroom.dto;

import com.stockroom.model.MaterialCategory;
import java.util.List;

public class MonthlyIssueReportResponse {
  private String month;
  private List<CategorySummary> categories;
  private int totalRequestCount;
  private int totalQuantity;
  private long totalAmount;

  public MonthlyIssueReportResponse(String month, List<CategorySummary> categories,
      int totalRequestCount, int totalQuantity, long totalAmount) {
    this.month = month;
    this.categories = categories;
    this.totalRequestCount = totalRequestCount;
    this.totalQuantity = totalQuantity;
    this.totalAmount = totalAmount;
  }

  public String getMonth() {
    return month;
  }

  public List<CategorySummary> getCategories() {
    return categories;
  }

  public int getTotalRequestCount() {
    return totalRequestCount;
  }

  public int getTotalQuantity() {
    return totalQuantity;
  }

  public long getTotalAmount() {
    return totalAmount;
  }

  public static class CategorySummary {
    private MaterialCategory category;
    private int issuedRequestCount;
    private int issuedQuantity;
    private long totalAmount;

    public CategorySummary(MaterialCategory category, int issuedRequestCount,
        int issuedQuantity, long totalAmount) {
      this.category = category;
      this.issuedRequestCount = issuedRequestCount;
      this.issuedQuantity = issuedQuantity;
      this.totalAmount = totalAmount;
    }

    public MaterialCategory getCategory() {
      return category;
    }

    public int getIssuedRequestCount() {
      return issuedRequestCount;
    }

    public int getIssuedQuantity() {
      return issuedQuantity;
    }

    public long getTotalAmount() {
      return totalAmount;
    }
  }
}
