package com.itservicemanagement.repository;

import com.itservicemanagement.entity.TicketHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TicketHistoryRepository extends JpaRepository<TicketHistory, Long> {

    List<TicketHistory> findByTicketIdOrderByCreatedAtDescIdDesc(Long ticketId);

    boolean existsByTicketIdAndAction(Long ticketId, String action);
}
