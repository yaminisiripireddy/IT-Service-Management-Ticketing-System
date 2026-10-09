
package com.itservicemanagement.controller;
import com.itservicemanagement.dto.CommentRequest;
import com.itservicemanagement.dto.CommentResponse;
import com.itservicemanagement.dto.TicketRequest;
import com.itservicemanagement.dto.TicketResponse;
import com.itservicemanagement.enums.TicketPriority;
import com.itservicemanagement.enums.TicketStatus;
import com.itservicemanagement.service.TicketService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController
@RequestMapping("/api/tickets")
public class TicketController {
    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    // =========================================================
    // CREATE TICKET
    // Employee, Support Agent, and Admin
    // =========================================================

    @PostMapping
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'SUPPORT_AGENT', 'ADMIN')")
    public ResponseEntity<TicketResponse> createTicket(
            @Valid @RequestBody TicketRequest request,
            Authentication authentication) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                        ticketService.createTicket(
                                request,
                                authentication.getName()
                        )
                );
    }

    // =========================================================
    // GET TICKETS
    // Employee      -> own tickets
    // Support Agent -> assigned tickets
    // Admin         -> all tickets
    // =========================================================

    @GetMapping
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'SUPPORT_AGENT', 'ADMIN')")
    public ResponseEntity<List<TicketResponse>> getTickets(
            Authentication authentication) {

        return ResponseEntity.ok(
                ticketService.getTickets(
                        authentication.getName()
                )
        );
    }

    // =========================================================
    // GET SINGLE TICKET
    // =========================================================

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'SUPPORT_AGENT', 'ADMIN')")
    public ResponseEntity<TicketResponse> getTicket(
            @PathVariable Long id,
            Authentication authentication) {

        return ResponseEntity.ok(
                ticketService.getTicket(
                        id,
                        authentication.getName()
                )
        );
    }

    // =========================================================
    // UPDATE TICKET DETAILS
    // Employee and Admin
    // =========================================================

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'ADMIN')")
    public ResponseEntity<TicketResponse> updateTicket(
            @PathVariable Long id,
            @Valid @RequestBody TicketRequest request,
            Authentication authentication) {

        return ResponseEntity.ok(
                ticketService.updateTicket(
                        id,
                        request,
                        authentication.getName()
                )
        );
    }

    // =========================================================
    // UPDATE TICKET STATUS
    // Support Agent and Admin
    // =========================================================

    @PutMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('SUPPORT_AGENT', 'ADMIN')")
    public ResponseEntity<TicketResponse> updateStatus(
            @PathVariable Long id,
            @RequestParam TicketStatus status,
            Authentication authentication) {

        return ResponseEntity.ok(
                ticketService.updateStatus(
                        id,
                        status,
                        authentication.getName()
                )
        );
    }

    // =========================================================
    // CLOSE TICKET
    // Support Agent and Admin
    // =========================================================

    @PutMapping("/{id}/close")
    @PreAuthorize("hasAnyRole('SUPPORT_AGENT', 'ADMIN')")
    public ResponseEntity<TicketResponse> closeTicket(
            @PathVariable Long id,
            Authentication authentication) {

        return ResponseEntity.ok(
                ticketService.closeTicket(
                        id,
                        authentication.getName()
                )
        );
    }

    // =========================================================
    // UPDATE TICKET PRIORITY
    // Employee and Admin
    // =========================================================

    @PutMapping("/{id}/priority")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'ADMIN')")
    public ResponseEntity<TicketResponse> updatePriority(
            @PathVariable Long id,
            @RequestParam TicketPriority priority,
            Authentication authentication) {

        return ResponseEntity.ok(
                ticketService.updatePriority(
                        id,
                        priority,
                        authentication.getName()
                )
        );
    }

    // =========================================================
    // ASSIGN TICKET
    // Admin only
    // =========================================================

    @PutMapping("/{id}/assign")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TicketResponse> assignTicket(
            @PathVariable Long id,
            @RequestParam Long userId) {

        return ResponseEntity.ok(
                ticketService.assignTicket(
                        id,
                        userId
                )
        );
    }

    // =========================================================
    // DELETE TICKET
    // Admin only
    // =========================================================

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteTicket(
            @PathVariable Long id) {

        ticketService.deleteTicket(id);

        return ResponseEntity.noContent().build();
    }

    // =========================================================
    // ADD COMMENT
    // =========================================================

    @PostMapping("/{id}/comments")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'SUPPORT_AGENT', 'ADMIN')")
    public ResponseEntity<CommentResponse> addComment(
            @PathVariable Long id,
            @Valid @RequestBody CommentRequest request,
            Authentication authentication) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                        ticketService.addComment(
                                id,
                                request,
                                authentication.getName()
                        )
                );
    }

    // =========================================================
    // GET COMMENTS
    // =========================================================

    @GetMapping("/{id}/comments")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'SUPPORT_AGENT', 'ADMIN')")
    public ResponseEntity<List<CommentResponse>> getComments(
            @PathVariable Long id,
            Authentication authentication) {

        return ResponseEntity.ok(
                ticketService.getComments(
                        id,
                        authentication.getName()
                )
        );
    }
}
