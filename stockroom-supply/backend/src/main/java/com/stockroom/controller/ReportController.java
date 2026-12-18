package com.stockroom.controller;

import com.stockroom.dto.MonthlyIssueReportResponse;
import com.stockroom.service.IssueRequestService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
public class ReportController {
  private final IssueRequestService issueRequestService;

  public ReportController(IssueRequestService issueRequestService) {
    this.issueRequestService = issueRequestService;
  }

  @GetMapping({"/issued-monthly", "/issue-monthly"})
  public MonthlyIssueReportResponse getMonthlyIssuedReport(
      @RequestParam(required = false) String month) {
    return issueRequestService.getMonthlyIssuedReport(month);
  }
}
