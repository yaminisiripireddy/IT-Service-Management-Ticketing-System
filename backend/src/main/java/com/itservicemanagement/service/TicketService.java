package com.itservicemanagement.service;

import com.itservicemanagement.dto.CommentRequest;
import com.itservicemanagement.dto.CommentResponse;
import com.itservicemanagement.dto.TicketRequest;
import com.itservicemanagement.dto.TicketResponse;
import com.itservicemanagement.entity.Ticket;
import com.itservicemanagement.entity.TicketComment;
import com.itservicemanagement.entity.User;
import com.itservicemanagement.enums.Role;
import com.itservicemanagement.enums.TicketPriority;
import com.itservicemanagement.enums.TicketStatus;
import com.itservicemanagement.repository.TicketCommentRepository;
import com.itservicemanagement.repository.TicketRepository;
import com.itservicemanagement.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TicketService {

    private final TicketRepository ticketRepository;
    private final TicketCommentRepository commentRepository;
    private final UserRepository userRepository;

    public TicketService(
            TicketRepository ticketRepository,
            TicketCommentRepository commentRepository,
            UserRepository userRepository) {

        this.ticketRepository = ticketRepository;
        this.commentRepository = commentRepository;
        this.userRepository = userRepository;
    }

    // =========================================================
    // CREATE TICKET
    //
    // Employee only.
    // Controller also protects this endpoint.
    // Service checks again for defense in depth.
    // =========================================================

    @Transactional
    public TicketResponse createTicket(
            TicketRequest request,
            String email) {

        User user = getUser(email);

        if (user.getRole() != Role.EMPLOYEE) {
            throw new IllegalArgumentException(
                    "Only employees can create tickets"
            );
        }

        Ticket ticket = Ticket.builder()
                .title(request.title())
                .description(request.description())
                .priority(
                        request.priority() == null
                                ? TicketPriority.MEDIUM
                                : request.priority()
                )
                .status(TicketStatus.OPEN)
                .createdBy(user)
                .build();

        Ticket savedTicket = ticketRepository.save(ticket);

        return toResponse(savedTicket);
    }

    // =========================================================
    // GET TICKETS
    //
    // Employee      -> own tickets
    // Support Agent -> assigned tickets
    // Admin         -> all tickets
    // =========================================================

    @Transactional(readOnly = true)
    public List<TicketResponse> getTickets(String email) {

        User user = getUser(email);

        List<Ticket> tickets;

        if (user.getRole() == Role.EMPLOYEE) {

            tickets = ticketRepository.findByCreatedById(
                    user.getId()
            );

        } else if (user.getRole() == Role.SUPPORT_AGENT) {

            tickets = ticketRepository.findByAssignedToId(
                    user.getId()
            );

        } else if (user.getRole() == Role.ADMIN) {

            tickets = ticketRepository.findAll();

        } else {

            throw new IllegalArgumentException(
                    "Invalid user role"
            );
        }

        return tickets.stream()
                .map(this::toResponse)
                .toList();
    }

    // =========================================================
    // GET SINGLE TICKET
    // =========================================================

    @Transactional(readOnly = true)
    public TicketResponse getTicket(
            Long id,
            String email) {

        Ticket ticket = getTicketEntity(id);
        User user = getUser(email);

        checkViewAccess(ticket, user);

        return toResponse(ticket);
    }

    // =========================================================
    // UPDATE TICKET DETAILS
    //
    // Employee -> own ticket
    // Admin    -> any ticket
    //
    // Support Agent cannot edit ticket details.
    // =========================================================

    @Transactional
    public TicketResponse updateTicket(
            Long id,
            TicketRequest request,
            String email) {

        Ticket ticket = getTicketEntity(id);
        User user = getUser(email);

        if (user.getRole() != Role.EMPLOYEE &&
                user.getRole() != Role.ADMIN) {

            throw new IllegalArgumentException(
                    "Support agents cannot edit ticket details"
            );
        }

        checkTicketAccess(ticket, user);

        if (request.title() != null &&
                !request.title().isBlank()) {

            ticket.setTitle(request.title().trim());
        }

        if (request.description() != null &&
                !request.description().isBlank()) {

            ticket.setDescription(
                    request.description().trim()
            );
        }

        if (request.priority() != null) {

            ticket.setPriority(request.priority());
        }

        return toResponse(
                ticketRepository.save(ticket)
        );
    }

    // =========================================================
    // UPDATE STATUS
    //
    // Support Agent -> assigned ticket
    // Admin         -> any ticket
    //
    // Support Agent workflow:
    //
    // OPEN -> IN_PROGRESS
    // IN_PROGRESS -> RESOLVED
    //
    // CLOSED is handled by closeTicket().
    // =========================================================

    @Transactional
    public TicketResponse updateStatus(
            Long id,
            TicketStatus newStatus,
            String email) {

        Ticket ticket = getTicketEntity(id);
        User user = getUser(email);

        if (user.getRole() != Role.SUPPORT_AGENT &&
                user.getRole() != Role.ADMIN) {

            throw new IllegalArgumentException(
                    "Only support agents and admins can update ticket status"
            );
        }

        checkTicketAccess(ticket, user);

        if (newStatus == null) {
            throw new IllegalArgumentException(
                    "Ticket status cannot be empty"
            );
        }

        if (user.getRole() == Role.SUPPORT_AGENT) {

            validateSupportAgentStatusTransition(
                    ticket.getStatus(),
                    newStatus
            );
        }

        ticket.setStatus(newStatus);

        return toResponse(
                ticketRepository.save(ticket)
        );
    }

    // =========================================================
    // SUPPORT AGENT STATUS WORKFLOW
    // =========================================================

    private void validateSupportAgentStatusTransition(
            TicketStatus currentStatus,
            TicketStatus newStatus) {

        if (currentStatus == TicketStatus.OPEN &&
                newStatus == TicketStatus.IN_PROGRESS) {

            return;
        }

        if (currentStatus == TicketStatus.IN_PROGRESS &&
                newStatus == TicketStatus.RESOLVED) {

            return;
        }

        throw new IllegalArgumentException(
                "Invalid status transition. " +
                "Support agents must follow OPEN -> IN_PROGRESS -> RESOLVED"
        );
    }

    // =========================================================
    // CLOSE TICKET
    //
    // Support Agent -> assigned ticket
    // Admin         -> any ticket
    //
    // Only RESOLVED tickets can be closed.
    // =========================================================

    @Transactional
    public TicketResponse closeTicket(
            Long id,
            String email) {

        Ticket ticket = getTicketEntity(id);
        User user = getUser(email);

        if (user.getRole() != Role.SUPPORT_AGENT &&
                user.getRole() != Role.ADMIN) {

            throw new IllegalArgumentException(
                    "Only support agents and admins can close tickets"
            );
        }

        checkTicketAccess(ticket, user);

        if (ticket.getStatus() != TicketStatus.RESOLVED) {

            throw new IllegalArgumentException(
                    "Only resolved tickets can be closed"
            );
        }

        ticket.setStatus(TicketStatus.CLOSED);

        return toResponse(
                ticketRepository.save(ticket)
        );
    }

    // =========================================================
    // UPDATE PRIORITY
    //
    // Employee -> own ticket
    // Admin    -> any ticket
    //
    // Support Agent cannot change priority.
    // =========================================================

    @Transactional
    public TicketResponse updatePriority(
            Long id,
            TicketPriority priority,
            String email) {

        Ticket ticket = getTicketEntity(id);
        User user = getUser(email);

        if (priority == null) {
            throw new IllegalArgumentException(
                    "Ticket priority cannot be empty"
            );
        }

        if (user.getRole() != Role.EMPLOYEE &&
                user.getRole() != Role.ADMIN) {

            throw new IllegalArgumentException(
                    "Only employees and admins can change ticket priority"
            );
        }

        checkTicketAccess(ticket, user);

        ticket.setPriority(priority);

        return toResponse(
                ticketRepository.save(ticket)
        );
    }

    // =========================================================
    // ASSIGN TICKET
    //
    // ADMIN ONLY
    //
    // Service also validates the selected user.
    // =========================================================

    @Transactional
    public TicketResponse assignTicket(
            Long ticketId,
            Long userId) {

        Ticket ticket = getTicketEntity(ticketId);

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new RuntimeException(
                                "User not found"
                        )
                );

        if (user.getRole() != Role.SUPPORT_AGENT) {

            throw new IllegalArgumentException(
                    "Ticket can only be assigned to a support agent"
            );
        }

        ticket.setAssignedTo(user);

        return toResponse(
                ticketRepository.save(ticket)
        );
    }

    // =========================================================
    // DELETE TICKET
    // =========================================================

    @Transactional
    public void deleteTicket(Long id) {

        Ticket ticket = getTicketEntity(id);

        ticketRepository.delete(ticket);
    }

    // =========================================================
    // ADD COMMENT
    //
    // Employee      -> own ticket
    // Support Agent -> assigned ticket
    // Admin         -> any ticket
    // =========================================================

    @Transactional
    public CommentResponse addComment(
            Long ticketId,
            CommentRequest request,
            String email) {

        Ticket ticket = getTicketEntity(ticketId);
        User user = getUser(email);

        checkViewAccess(ticket, user);

        TicketComment comment = TicketComment.builder()
                .ticket(ticket)
                .user(user)
                .comment(request.comment())
                .build();

        TicketComment saved =
                commentRepository.save(comment);

        return toCommentResponse(saved);
    }

    // =========================================================
    // GET COMMENTS
    //
    // Employee      -> own ticket
    // Support Agent -> assigned ticket
    // Admin         -> any ticket
    // =========================================================

    @Transactional(readOnly = true)
    public List<CommentResponse> getComments(
            Long ticketId,
            String email) {

        Ticket ticket = getTicketEntity(ticketId);
        User user = getUser(email);

        checkViewAccess(ticket, user);

        return commentRepository
                .findByTicketIdOrderByCreatedAtAsc(ticketId)
                .stream()
                .map(this::toCommentResponse)
                .toList();
    }

    // =========================================================
    // VIEW ACCESS
    //
    // Employee      -> own ticket
    // Support Agent -> assigned ticket
    // Admin         -> any ticket
    // =========================================================

    private void checkViewAccess(
            Ticket ticket,
            User user) {

        if (user.getRole() == Role.ADMIN) {
            return;
        }

        if (user.getRole() == Role.EMPLOYEE) {

            if (!ticket.getCreatedBy()
                    .getId()
                    .equals(user.getId())) {

                throw new IllegalArgumentException(
                        "You are not allowed to view this ticket"
                );
            }

            return;
        }

        if (user.getRole() == Role.SUPPORT_AGENT) {

            if (ticket.getAssignedTo() == null ||
                    !ticket.getAssignedTo()
                            .getId()
                            .equals(user.getId())) {

                throw new IllegalArgumentException(
                        "You are not allowed to view this ticket"
                );
            }

            return;
        }

        throw new IllegalArgumentException(
                "You are not allowed to view this ticket"
        );
    }

    // =========================================================
    // MODIFY ACCESS
    //
    // Employee      -> own ticket
    // Support Agent -> assigned ticket
    // Admin         -> any ticket
    // =========================================================

    private void checkTicketAccess(
            Ticket ticket,
            User user) {

        if (user.getRole() == Role.ADMIN) {
            return;
        }

        if (user.getRole() == Role.EMPLOYEE) {

            if (!ticket.getCreatedBy()
                    .getId()
                    .equals(user.getId())) {

                throw new IllegalArgumentException(
                        "You can only modify your own tickets"
                );
            }

            return;
        }

        if (user.getRole() == Role.SUPPORT_AGENT) {

            if (ticket.getAssignedTo() == null ||
                    !ticket.getAssignedTo()
                            .getId()
                            .equals(user.getId())) {

                throw new IllegalArgumentException(
                        "You can only modify tickets assigned to you"
                );
            }

            return;
        }

        throw new IllegalArgumentException(
                "You are not allowed to modify this ticket"
        );
    }

    // =========================================================
    // HELPERS
    // =========================================================

    private Ticket getTicketEntity(Long id) {

        return ticketRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Ticket not found"
                        )
                );
    }

    private User getUser(String email) {

        return userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new RuntimeException(
                                "User not found"
                        )
                );
    }

    // =========================================================
    // TICKET RESPONSE
    // =========================================================

    private TicketResponse toResponse(
            Ticket ticket) {

        return new TicketResponse(
                ticket.getId(),
                ticket.getTitle(),
                ticket.getDescription(),
                ticket.getStatus().name(),
                ticket.getPriority().name(),

                ticket.getCreatedBy().getId(),
                ticket.getCreatedBy().getName(),

                ticket.getAssignedTo() != null
                        ? ticket.getAssignedTo().getId()
                        : null,

                ticket.getAssignedTo() != null
                        ? ticket.getAssignedTo().getName()
                        : null,

                ticket.getCreatedAt(),
                ticket.getUpdatedAt()
        );
    }

    // =========================================================
    // COMMENT RESPONSE
    // =========================================================

    private CommentResponse toCommentResponse(
            TicketComment comment) {

        return new CommentResponse(
                comment.getId(),
                comment.getTicket().getId(),
                comment.getUser().getId(),
                comment.getUser().getName(),
                comment.getUser().getRole().name(),
                comment.getComment(),
                comment.getCreatedAt()
        );
    }
}