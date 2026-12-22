package com.itservicemanagement.controller;

import com.itservicemanagement.entity.TicketHistory;
import com.itservicemanagement.repository.TicketHistoryRepository;
import com.itservicemanagement.service.TicketService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tickets/{id}/history")
public class TicketHistoryController {

    private final TicketService ticketService;
    private final TicketHistoryRepository historyRepository;

    public TicketHistoryController(TicketService ticketService,
                                   TicketHistoryRepository historyRepository) {
        this.ticketService = ticketService;
        this.historyRepository = historyRepository;
    }

    @GetMapping
    public List<TicketHistory> getHistory(@PathVariable Long id,
                                          Authentication authentication) {
        // Throws if this user is not allowed to view the ticket.
        ticketService.getTicket(id, authentication.getName());
        return historyRepository.findByTicketIdOrderByCreatedAtDescIdDesc(id);
    }
}
