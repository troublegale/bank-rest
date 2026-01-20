package com.example.bankcards.service;

import com.example.bankcards.entity.BlockRequestTicket;
import com.example.bankcards.entity.BlockTicketStatus;
import com.example.bankcards.entity.Card;
import com.example.bankcards.entity.CardStatus;
import com.example.bankcards.exception.InvalidSearchQueryException;
import com.example.bankcards.exception.TicketConflictException;
import com.example.bankcards.repository.BlockRequestTicketRepository;
import com.example.bankcards.repository.CardRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.jbosslog.JBossLog;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.NoSuchElementException;

@Service
@RequiredArgsConstructor
@JBossLog
public class BlockRequestTicketService {

    private final BlockRequestTicketRepository blockRequestTicketRepo;
    private final CardRepository cardRepository;

    @Transactional
    public BlockRequestTicket getById(Long id) {
        log.debugf("blockRequest.getById attempt id=%d", id);

        BlockRequestTicket ticket = blockRequestTicketRepo.findById(id).orElseThrow(() -> {
            log.infof("blockRequest.getById notFound id=%d", id);
            return new NoSuchElementException("BlockRequest with id " + id + " not found");
        });

        log.debugf("blockRequest.getById success id=%d status=%s cardId=%s",
                id,
                ticket.getStatus(),
                ticket.getCard() != null ? ticket.getCard().getId() : null);

        return ticket;
    }

    @Transactional
    public BlockRequestTicket approveById(Long id) {
        log.infof("blockRequest.approve attempt id=%d", id);

        BlockRequestTicket ticket = getById(id);
        if (ticket.getStatus() != BlockTicketStatus.PENDING) {
            log.warnf("blockRequest.approve conflict id=%d status=%s", id, ticket.getStatus());
            throw new TicketConflictException("BlockRequest with id " + id + " is already resolved");
        }

        ticket.setStatus(BlockTicketStatus.APPROVED);

        Card card = ticket.getCard();
        Long cardId = card != null ? card.getId() : null;
        if (card != null) {
            card.setStatus(CardStatus.BLOCKED);
            cardRepository.save(card);
        }

        BlockRequestTicket saved = blockRequestTicketRepo.save(ticket);

        log.infof("blockRequest.approve success id=%d cardId=%s newStatus=%s cardStatus=%s",
                id,
                cardId,
                saved.getStatus(),
                card != null ? card.getStatus() : null);

        return saved;
    }

    @Transactional
    public BlockRequestTicket rejectById(Long id) {
        log.infof("blockRequest.reject attempt id=%d", id);

        BlockRequestTicket ticket = getById(id);
        if (ticket.getStatus() != BlockTicketStatus.PENDING) {
            log.warnf("blockRequest.reject conflict id=%d status=%s", id, ticket.getStatus());
            throw new TicketConflictException("BlockRequest with id " + id + " is already resolved");
        }

        ticket.setStatus(BlockTicketStatus.REJECTED);
        BlockRequestTicket saved = blockRequestTicketRepo.save(ticket);

        log.infof("blockRequest.reject success id=%d newStatus=%s", id, saved.getStatus());

        return saved;
    }

    @Transactional
    public Page<BlockRequestTicket> getBlockRequestTickets(Integer page, Integer size, Boolean pending) {
        log.debugf("blockRequest.list attempt page=%d size=%d pending=%s", page, size, pending);

        try {
            Sort sort = Sort.by(Sort.Direction.ASC, "id");
            Pageable pageable = PageRequest.of(page, size, sort);

            Specification<BlockRequestTicket> spec = Specification.unrestricted();
            if (Boolean.TRUE.equals(pending)) {
                spec = spec.and((root, query, cb) ->
                        cb.equal(root.get("status"), BlockTicketStatus.PENDING));
            }

            Page<BlockRequestTicket> result = blockRequestTicketRepo.findAll(spec, pageable);

            log.debugf("blockRequest.list success page=%d size=%d pending=%s returned=%d totalElements=%d totalPages=%d",
                    page, size, pending,
                    result.getNumberOfElements(),
                    result.getTotalElements(),
                    result.getTotalPages());

            return result;
        } catch (Exception e) {
            log.warnf("blockRequest.list failed: invalid query params (page=%s, size=%s, pending=%s)",
                    page, size, pending);
            log.debug("blockRequest.list exception", e);

            throw new InvalidSearchQueryException("Invalid filters or sorting parameters");
        }
    }

    @Transactional
    public void createBlockRequest(Card card) {
        Long cardId = card != null ? card.getId() : null;
        log.infof("blockRequest.create attempt cardId=%s", cardId);

        if (card == null || cardId == null) {
            log.warn("blockRequest.create failed: card is null or cardId is null");
            throw new IllegalArgumentException("Card must not be null");
        }

        if (blockRequestTicketRepo.existsByCard(card)) {
            log.warnf("blockRequest.create conflict: already requested cardId=%d", cardId);
            throw new TicketConflictException("Blocking for card with id " + cardId + " was already requested.");
        }

        BlockRequestTicket ticket = BlockRequestTicket.builder()
                .card(card)
                .timestamp(LocalDateTime.now())
                .status(BlockTicketStatus.PENDING)
                .build();

        blockRequestTicketRepo.save(ticket);

        log.infof("blockRequest.create success cardId=%d status=%s", cardId, ticket.getStatus());
    }
}

