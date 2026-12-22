package com.itservicemanagement.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "ticket_history", indexes = @Index(columnList = "ticket_id"))
public class TicketHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ticket_id", nullable = false)
    private Long ticketId;

    @Column(nullable = false)
    private String action;

    @Column(nullable = false)
    private String actorName;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    protected TicketHistory() {
    }

    public TicketHistory(Long ticketId, String action, String actorName) {
        this.ticketId = ticketId;
        this.action = action;
        this.actorName = actorName;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getTicketId() { return ticketId; }
    public String getAction() { return action; }
    public String getActorName() { return actorName; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
