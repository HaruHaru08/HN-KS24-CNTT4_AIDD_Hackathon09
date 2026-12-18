package com.stockroom.controller;

import com.stockroom.dto.CreateIssueRequest;
import com.stockroom.dto.IncreaseQuantityRequest;
import com.stockroom.dto.IssueDeliveryRequest;
import com.stockroom.model.IssueRequest;
import com.stockroom.service.IssueRequestService;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/requests")
public class IssueRequestController {
  private final IssueRequestService issueRequestService;

  public IssueRequestController(IssueRequestService issueRequestService) {
    this.issueRequestService = issueRequestService;
  }

  @GetMapping
  public Map<String, List<IssueRequest>> listRequests(
      @RequestParam(required = false) String status,
      @RequestParam(required = false) String month) {
    return Map.of("requests", issueRequestService.listRequests(status, month));
  }

  @PostMapping("/{id}/approve")
  public IssueRequest approveRequest(@PathVariable Long id) {
    return issueRequestService.approveRequest(id);
  }

  @PostMapping
  public ResponseEntity<Map<String, IssueRequest>> createRequest(@RequestBody CreateIssueRequest request) {
    IssueRequest created = issueRequestService.createRequest(request);
    return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("request", created));
  }

  @PostMapping("/{id}/increase")
  public Map<String, Object> increaseQuantity(@PathVariable Long id,
      @RequestBody(required = false) IncreaseQuantityRequest payload) {
    return issueRequestService.increaseQuantity(id, payload);
  }

  @GetMapping("/{id}/history")
  public Map<String, Object> getQuantityHistory(@PathVariable Long id) {
    return issueRequestService.getQuantityHistory(id);
  }

  @PostMapping("/{id}/issue")
  public IssueRequest issueRequest(@PathVariable Long id,
      @RequestBody(required = false) IssueDeliveryRequest payload) {
    return issueRequestService.issueRequest(id, payload);
  }
}
