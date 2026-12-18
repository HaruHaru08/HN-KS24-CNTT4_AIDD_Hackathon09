package com.stockroom.repository;

import com.stockroom.model.IssueQuantityHistory;
import com.stockroom.model.IssueRequest;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IssueQuantityHistoryRepository extends JpaRepository<IssueQuantityHistory, Long> {
    List<IssueQuantityHistory> findAllByIssueRequestOrderByIdAsc(IssueRequest issueRequest);
}
