package com.stockroom.service;

import com.stockroom.dto.CreateIssueRequest;
import com.stockroom.dto.IssueDeliveryRequest;
import com.stockroom.dto.IncreaseQuantityRequest;
import com.stockroom.dto.MonthlyIssueReportResponse;
import com.stockroom.exception.ApiException;
import com.stockroom.model.DeliveryType;
import com.stockroom.model.IssueQuantityHistory;
import com.stockroom.model.IssueRequest;
import com.stockroom.model.Material;
import com.stockroom.model.MaterialCategory;
import com.stockroom.model.RequestStatus;
import com.stockroom.repository.IssueQuantityHistoryRepository;
import com.stockroom.repository.IssueRequestRepository;
import com.stockroom.repository.MaterialRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class IssueRequestService {
  private static final int MAX_INCREASE_COUNT = 3;
  private static final int MAX_ADDED_UNITS = 60;
  private static final int DELIVERY_FREE_THRESHOLD = 1_500_000;
  private static final int DOOR_DELIVERY_FEE = 30_000;
  private static final int MIN_HANDLING_FEE = 10_000;

  private final IssueRequestRepository issueRequestRepository;
  private final MaterialRepository materialRepository;
  private final IssueQuantityHistoryRepository issueQuantityHistoryRepository;
  private final String configuredToday;

  public IssueRequestService(
      IssueRequestRepository issueRequestRepository,
      MaterialRepository materialRepository,
      IssueQuantityHistoryRepository issueQuantityHistoryRepository,
      @Value("${stockroom.today:2026-12-18}") String configuredToday) {
    this.issueRequestRepository = issueRequestRepository;
    this.materialRepository = materialRepository;
    this.issueQuantityHistoryRepository = issueQuantityHistoryRepository;
    this.configuredToday = configuredToday;
  }

  public LocalDate getToday() {
    return LocalDate.parse(configuredToday);
  }

  public LocalDate parseStrictDate(String rawDate, String fieldName) {
    if (rawDate == null || !rawDate.matches("^\\d{4}-\\d{2}-\\d{2}$")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " must be a valid YYYY-MM-DD date");
    }
    try {
      return LocalDate.parse(rawDate);
    } catch (DateTimeParseException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " is not a valid calendar date");
    }
  }

  public YearMonth parseStrictMonth(String rawMonth, String fieldName) {
    if (rawMonth == null || !rawMonth.matches("^\\d{4}-\\d{2}$")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " must be a valid YYYY-MM month");
    }
    try {
      return YearMonth.parse(rawMonth);
    } catch (DateTimeParseException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " is not a valid month");
    }
  }

  public List<Material> listMaterials() {
    return materialRepository.findAllByOrderByIdAsc();
  }

  public List<IssueRequest> listRequests(String statusFilter, String monthFilter) {
    RequestStatus status = null;
    if (statusFilter != null && !statusFilter.isEmpty()) {
      try {
        status = RequestStatus.valueOf(statusFilter);
      } catch (IllegalArgumentException ex) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid status filter");
      }
    }

    YearMonth month = null;
    if (monthFilter != null && !monthFilter.isEmpty()) {
      month = parseStrictMonth(monthFilter, "month");
    }

    List<IssueRequest> requests = issueRequestRepository.findAllByOrderByIdAsc();
    if (status != null) {
      final RequestStatus targetStatus = status;
      requests = requests.stream().filter(r -> r.getStatus() == targetStatus).toList();
    }
    if (month != null) {
      LocalDate start = month.atDay(1);
      LocalDate end = month.plusMonths(1).atDay(1);
      requests = requests.stream()
          .filter(r -> !r.getNeededDate().isBefore(start) && r.getNeededDate().isBefore(end))
          .toList();
    }
    return requests;
  }

  public IssueRequest createRequest(CreateIssueRequest payload) {
    if (payload == null || payload.getDepartmentName() == null || payload.getDepartmentName().isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "departmentName is required");
    }
    if (payload.getMaterialId() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "materialId is required");
    }
    Material material = materialRepository.findById(payload.getMaterialId())
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Material not found"));
    LocalDate neededDate = parseStrictDate(payload.getNeededDate(), "neededDate");
    if (neededDate.isBefore(getToday())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "neededDate cannot be in the past");
    }
    Integer quantity = payload.getQuantity();
    if (quantity == null || quantity < 1) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "quantity must be a whole number >= 1");
    }
    if (quantity % material.getPackSize() != 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST,
          "quantity must be a multiple of the pack size (" + material.getPackSize() + ")");
    }
    if (quantity > material.getStockQuantity()) {
      throw new ApiException(HttpStatus.CONFLICT, "Not enough stock for this material");
    }

    IssueRequest request = new IssueRequest();
    request.setMaterial(material);
    request.setDepartmentName(payload.getDepartmentName().trim());
    request.setNeededDate(neededDate);
    request.setQuantity(quantity);
    request.setUnitPrice(material.getUnitPrice());
    request.setBaseAmount(quantity * material.getUnitPrice());
    request.setStatus(RequestStatus.PENDING);
    return issueRequestRepository.save(request);
  }

  @Transactional
  public IssueRequest approveRequest(Long requestId) {
    IssueRequest request = issueRequestRepository.findById(requestId)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Request not found"));
    if (request.getStatus() != RequestStatus.PENDING) {
      throw new ApiException(HttpStatus.CONFLICT, "Only PENDING requests can be approved");
    }
    if (request.getNeededDate().isBefore(getToday())) {
      throw new ApiException(HttpStatus.CONFLICT, "The needed date has passed");
    }
    request.setStatus(RequestStatus.APPROVED);
    return issueRequestRepository.save(request);
  }

  @Transactional
  public Map<String, Object> increaseQuantity(Long requestId, IncreaseQuantityRequest payload) {
    IssueRequest request = issueRequestRepository.findByIdForUpdate(requestId)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Request not found"));

    if (payload == null || payload.getNewQuantity() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "newQuantity must be a whole number");
    }

    int newQuantity = payload.getNewQuantity();
    int oldQuantity = request.getQuantity();
    if (newQuantity <= oldQuantity) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "newQuantity must be greater than the current quantity");
    }

    int addedQuantity = newQuantity - oldQuantity;
    if (newQuantity % request.getMaterial().getPackSize() != 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST,
          "newQuantity must be a multiple of the pack size (" + request.getMaterial().getPackSize() + ")");
    }
    if (addedQuantity > MAX_ADDED_UNITS) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Cannot add more than 60 units per increase");
    }
    if (request.getStatus() != RequestStatus.PENDING && request.getStatus() != RequestStatus.APPROVED) {
      throw new ApiException(HttpStatus.CONFLICT, "Only PENDING or APPROVED requests can be increased");
    }
    if (request.getNeededDate().isBefore(getToday())) {
      throw new ApiException(HttpStatus.CONFLICT, "The needed date has passed");
    }
    if (request.getModifyCount() >= MAX_INCREASE_COUNT) {
      throw new ApiException(HttpStatus.CONFLICT, "Maximum increase count reached");
    }

    Material material = materialRepository.findByIdForUpdate(request.getMaterial().getId())
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Material not found"));
    if (newQuantity > material.getStockQuantity()) {
      throw new ApiException(HttpStatus.CONFLICT, "New quantity exceeds available stock");
    }

    int fee = calculateIncreaseFee(request.getUnitPrice(), addedQuantity);
    request.setQuantity(newQuantity);
    request.setModifyCount(request.getModifyCount() + 1);
    request.setAddedAmount(request.getAddedAmount() + fee);
    issueRequestRepository.save(request);

    IssueQuantityHistory history = new IssueQuantityHistory();
    history.setIssueRequest(request);
    history.setOldQuantity(oldQuantity);
    history.setNewQuantity(newQuantity);
    history.setAddedQuantity(addedQuantity);
    history.setFee(fee);
    history.setPerformedDate(getToday());
    issueQuantityHistoryRepository.save(history);

    List<IssueQuantityHistory> allHistory = issueQuantityHistoryRepository.findAllByIssueRequestOrderByIdAsc(request);
    return Map.of("request", request, "fee", fee, "history", allHistory);
  }

  public int calculateIncreaseFee(int unitPrice, int addedQuantity) {
    int n1 = Math.min(addedQuantity, 20);
    int n2 = Math.min(Math.max(addedQuantity - 20, 0), 20);
    int n3 = Math.max(addedQuantity - 40, 0);
    long weightedHundredths = (long) n1 * 100 + (long) n2 * 90 + (long) n3 * 80;
    BigDecimal fee = BigDecimal.valueOf((long) unitPrice)
        .multiply(BigDecimal.valueOf(weightedHundredths))
        .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);
    return fee.intValueExact();
  }

  public Map<String, Object> getQuantityHistory(Long requestId) {
    IssueRequest request = issueRequestRepository.findById(requestId)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Request not found"));
    List<IssueQuantityHistory> history = issueQuantityHistoryRepository.findAllByIssueRequestOrderByIdAsc(request);
    return Map.of("history", history);
  }

  @Transactional
  public IssueRequest issueRequest(Long requestId, IssueDeliveryRequest payload) {
    IssueRequest request = issueRequestRepository.findByIdForUpdate(requestId)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Request not found"));

    DeliveryType deliveryType = DeliveryType.PICKUP;
    if (payload != null && payload.getDeliveryType() != null && !payload.getDeliveryType().isNull()) {
      var node = payload.getDeliveryType();
      if (!node.isTextual()) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid deliveryType");
      }
      String rawDeliveryType = node.textValue();
      if (rawDeliveryType.isEmpty()) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid deliveryType");
      }
      try {
        deliveryType = DeliveryType.valueOf(rawDeliveryType);
      } catch (IllegalArgumentException ex) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid deliveryType");
      }
    }

    if (request.getStatus() != RequestStatus.APPROVED) {
      throw new ApiException(HttpStatus.CONFLICT, "Only APPROVED requests can be issued");
    }

    Material material = materialRepository.findByIdForUpdate(request.getMaterial().getId())
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Material not found"));
    if (request.getQuantity() > material.getStockQuantity()) {
      throw new ApiException(HttpStatus.CONFLICT, "Not enough stock for this material");
    }

    int provisionalAmount = request.getBaseAmount() + request.getAddedAmount();
    int handlingFee = provisionalAmount * 2 / 100;
    handlingFee = handlingFee - (handlingFee % 1000);
    handlingFee = Math.max(handlingFee, MIN_HANDLING_FEE);

    int deliveryFee = 0;
    if (deliveryType == DeliveryType.DOOR && provisionalAmount < DELIVERY_FREE_THRESHOLD) {
      deliveryFee = DOOR_DELIVERY_FEE;
    }

    material.setStockQuantity(material.getStockQuantity() - request.getQuantity());
    materialRepository.save(material);

    request.setDeliveryType(deliveryType);
    request.setHandlingFee(handlingFee);
    request.setDeliveryFee(deliveryFee);
    request.setTotalAmount(provisionalAmount + handlingFee + deliveryFee);
    request.setIssuedDate(getToday());
    request.setStatus(RequestStatus.ISSUED);
    return issueRequestRepository.save(request);
  }

  public MonthlyIssueReportResponse getMonthlyIssuedReport(String rawMonth) {
    YearMonth month = parseStrictMonth(rawMonth, "month");
    LocalDate start = month.atDay(1);
    LocalDate end = month.plusMonths(1).atDay(1);

    List<IssueRequest> issuedRequests = issueRequestRepository
        .findAllByStatusAndIssuedDateGreaterThanEqualAndIssuedDateLessThan(
            RequestStatus.ISSUED, start, end);

    Map<MaterialCategory, int[]> countsByCategory = new java.util.EnumMap<>(MaterialCategory.class);
    Map<MaterialCategory, Long> amountsByCategory = new java.util.EnumMap<>(MaterialCategory.class);
    for (MaterialCategory category : MaterialCategory.values()) {
      countsByCategory.put(category, new int[] {0, 0});
      amountsByCategory.put(category, 0L);
    }

    int totalRequestCount = 0;
    int totalQuantity = 0;
    long totalAmount = 0L;

    for (IssueRequest req : issuedRequests) {
      MaterialCategory category = req.getMaterial().getCategory();
      int[] counts = countsByCategory.get(category);
      counts[0] += 1;
      counts[1] += req.getQuantity();
      amountsByCategory.put(category, amountsByCategory.get(category) + req.getTotalAmount());

      totalRequestCount += 1;
      totalQuantity += req.getQuantity();
      totalAmount += req.getTotalAmount();
    }

    List<MonthlyIssueReportResponse.CategorySummary> categories = new java.util.ArrayList<>();
    for (MaterialCategory category : MaterialCategory.values()) {
      int[] counts = countsByCategory.get(category);
      categories.add(new MonthlyIssueReportResponse.CategorySummary(
          category, counts[0], counts[1], amountsByCategory.get(category)));
    }

    return new MonthlyIssueReportResponse(
        month.toString(), categories, totalRequestCount, totalQuantity, totalAmount);
  }
}
