package com.itservicemanagement.service;

import com.itservicemanagement.entity.Ticket;
import com.itservicemanagement.entity.TicketHistory;
import com.itservicemanagement.enums.TicketPriority;
import com.itservicemanagement.enums.TicketStatus;
import com.itservicemanagement.repository.TicketHistoryRepository;
import com.itservicemanagement.repository.TicketRepository;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@EnableScheduling
public class SlaService {

    private static final String BREACH = "Missed the SLA deadline";

    private final TicketRepository ticketRepository;
    private final TicketHistoryRepository historyRepository;

    public SlaService(TicketRepository ticketRepository,
                      TicketHistoryRepository historyRepository) {
        this.ticketRepository = ticketRepository;
        this.historyRepository = historyRepository;
    }

    public static LocalDateTime dueAt(LocalDateTime createdAt, TicketPriority priority) {
        int hours = switch (priority) {
            case CRITICAL -> 4;
            case HIGH -> 8;
            case MEDIUM -> 24;
            case LOW -> 72;
        };
        return createdAt.plusHours(hours);
    }

    // Runs every 5 minutes and logs each overdue ticket once.
    @Scheduled(fixedDelay = 300_000)
    public void flagOverdueTickets() {
        LocalDateTime now = LocalDateTime.now();

        for (Ticket ticket : ticketRepository.findAll()) {
            boolean active = ticket.getStatus() == TicketStatus.OPEN
                    || ticket.getStatus() == TicketStatus.IN_PROGRESS;

            if (active
                    && now.isAfter(dueAt(ticket.getCreatedAt(), ticket.getPriority()))
                    && !historyRepository.existsByTicketIdAndAction(ticket.getId(), BREACH)) {
                historyRepository.save(
                        new TicketHistory(ticket.getId(), BREACH, "System"));
            }
        }
    }
}
