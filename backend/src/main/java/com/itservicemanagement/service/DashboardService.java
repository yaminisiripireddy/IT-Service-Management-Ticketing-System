package com.itservicemanagement.service;

import com.itservicemanagement.dto.TicketResponse;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class DashboardService {

    private final TicketService ticketService;

    public DashboardService(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    // Counts only the tickets this user is allowed to see.
    public Map<String, Long> getStatistics(String email) {
        List<TicketResponse> tickets = ticketService.getTickets(email);

        Map<String, Long> statistics = new LinkedHashMap<>();
        statistics.put("totalTickets", (long) tickets.size());
        statistics.put("openTickets", countStatus(tickets, "OPEN"));
        statistics.put("inProgressTickets", countStatus(tickets, "IN_PROGRESS"));
        statistics.put("resolvedTickets", countStatus(tickets, "RESOLVED"));
        statistics.put("closedTickets", countStatus(tickets, "CLOSED"));
        statistics.put("criticalTickets", tickets.stream()
                .filter(t -> "CRITICAL".equals(t.priority()))
                .count());
        return statistics;
    }

    private long countStatus(List<TicketResponse> tickets, String status) {
        return tickets.stream()
                .filter(t -> status.equals(t.status()))
                .count();
    }
}