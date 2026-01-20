package com.example.bankcards.service;

import com.example.bankcards.dto.BalanceResponse;
import com.example.bankcards.dto.CardRequest;
import com.example.bankcards.dto.TotalBalanceResponse;
import com.example.bankcards.dto.TransferRequest;
import com.example.bankcards.entity.Card;
import com.example.bankcards.entity.CardStatus;
import com.example.bankcards.entity.User;
import com.example.bankcards.exception.CardConflictException;
import com.example.bankcards.exception.TransferException;
import com.example.bankcards.repository.CardRepository;
import com.example.bankcards.security.UserService;
import com.example.bankcards.util.MaskUtil;
import com.example.bankcards.util.ModelDTOConverter;
import lombok.RequiredArgsConstructor;
import lombok.extern.jbosslog.JBossLog;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

@Service
@RequiredArgsConstructor
@JBossLog
public class CardService {

    private final CardRepository cardRepository;
    private final UserService userService;
    private final BlockRequestTicketService blockRequestTicketService;

    private Card findById(Long id) {
        return cardRepository.findById(id).orElseThrow(() -> {
            log.infof("card.findById notFound cardId=%d", id);
            return new NoSuchElementException("Card with id " + id + " not found.");
        });
    }

    @Transactional
    public Card getCard(Long id, Authentication authentication) {
        log.debugf("card.get attempt cardId=%d user=%s", id, MaskUtil.maskEmail(authenticationName(authentication)));

        Card card = findById(id);
        if (checkOwnershipMismatch(card, authentication)) {
            log.warnf("card.get denied cardId=%d user=%s owner=%s",
                    id,
                    MaskUtil.maskEmail(authenticationName(authentication)),
                    MaskUtil.maskEmail(card.getUser() != null ? card.getUser().getEmail() : null));
            throw new AccessDeniedException("You don't have access to card with id " + id);
        }

        log.debugf("card.get success cardId=%d status=%s last4=%s",
                id, card.getStatus(), safeLast4(card));
        return card;
    }

    @Transactional
    public Card createCard(CardRequest cardRequest) {
        Long userId = cardRequest.userId();
        log.infof("card.create attempt userId=%s last4=%s", userId, MaskUtil.last4FromNumber(cardRequest.number()));

        User user = userService.getById(userId);

        if (cardRepository.existsByNumber(cardRequest.number())) {
            log.warnf("card.create conflict: number already exists last4=%s userId=%s",
                    MaskUtil.last4FromNumber(cardRequest.number()), userId);
            throw new CardConflictException("Card with number " + cardRequest.number() + " already exists.");
        }

        Card card = ModelDTOConverter.convert(cardRequest);
        card.setUser(user);
        Card saved = cardRepository.save(card);

        log.infof("card.create success cardId=%d userId=%s status=%s last4=%s",
                saved.getId(),
                userId,
                saved.getStatus(),
                safeLast4(saved));

        return saved;
    }

    @Transactional
    public Card updateCard(Long id, CardRequest cardRequest) {
        log.infof("card.update attempt cardId=%d userId=%s last4=%s",
                id, cardRequest.userId(), MaskUtil.last4FromNumber(cardRequest.number()));

        Card card = findById(id);
        User user = userService.getById(cardRequest.userId());

        if (cardRepository.existsByNumberAndIdNot(cardRequest.number(), id)) {
            log.warnf("card.update conflict: number already exists cardId=%d last4=%s",
                    id, MaskUtil.last4FromNumber(cardRequest.number()));
            throw new CardConflictException("Card with number " + cardRequest.number() + " already exists.");
        }

        card.setUser(user);
        card.setNumber(cardRequest.number());
        card.setCardholderName(cardRequest.cardholderName());
        short year = cardRequest.expirationYear();
        short month = cardRequest.expirationMonth();
        card.setExpirationYear(year);
        card.setExpirationMonth(month);

        CardStatus oldStatus = card.getStatus();
        if (card.getStatus() == CardStatus.ACTIVE && isExpired(year, month)) {
            card.setStatus(CardStatus.EXPIRED);
        } else if (card.getStatus() == CardStatus.EXPIRED && !isExpired(year, month)) {
            card.setStatus(CardStatus.ACTIVE);
        }

        Card saved = cardRepository.save(card);

        log.infof("card.update success cardId=%d userId=%s status=%s->%s last4=%s exp=%02d/%d",
                saved.getId(),
                cardRequest.userId(),
                oldStatus,
                saved.getStatus(),
                safeLast4(saved),
                (int) month, (int) year);

        return saved;
    }

    private boolean isExpired(int year, int month) {
        int currentYear = Calendar.getInstance().get(Calendar.YEAR);
        int currentMonth = Calendar.getInstance().get(Calendar.MONTH);
        return (currentYear > year) || (currentYear == year && currentMonth > month);
    }

    @Transactional
    public void deleteCard(Long id) {
        log.infof("card.delete attempt cardId=%d", id);

        if (cardRepository.existsById(id)) {
            cardRepository.deleteById(id);
            log.infof("card.delete success cardId=%d", id);
        } else {
            log.infof("card.delete notFound cardId=%d", id);
            throw new NoSuchElementException(String.format("Card with id %d not found", id));
        }
    }

    @Transactional
    public Card activateCard(Long id) {
        log.infof("card.activate attempt cardId=%d", id);

        Card card = findById(id);
        if (card.getStatus() != CardStatus.CREATED) {
            log.warnf("card.activate conflict cardId=%d status=%s", id, card.getStatus());
            throw new CardConflictException("Card with id " + id + " has already been activated.");
        }

        CardStatus newStatus = isExpired(card.getExpirationYear(), card.getExpirationMonth())
                ? CardStatus.EXPIRED
                : CardStatus.ACTIVE;

        card.setStatus(newStatus);
        Card saved = cardRepository.save(card);

        log.infof("card.activate success cardId=%d newStatus=%s last4=%s",
                id, saved.getStatus(), safeLast4(saved));

        return saved;
    }

    @Transactional
    public void requestCardBlocking(Long id, Authentication authentication) {
        log.infof("card.blockRequest attempt cardId=%d user=%s", id, MaskUtil.maskEmail(authenticationName(authentication)));

        Card card = findById(id);
        if (checkOwnershipMismatch(card, authentication)) {
            log.warnf("card.blockRequest denied cardId=%d user=%s owner=%s",
                    id,
                    MaskUtil.maskEmail(authenticationName(authentication)),
                    MaskUtil.maskEmail(card.getUser() != null ? card.getUser().getEmail() : null));
            throw new AccessDeniedException("You don't have access to card with id " + id);
        }

        if (card.getStatus() == CardStatus.BLOCKED) {
            log.warnf("card.blockRequest conflict: already blocked cardId=%d last4=%s",
                    id, safeLast4(card));
            throw new CardConflictException("Card with id " + id + " is already blocked.");
        }

        blockRequestTicketService.createBlockRequest(card);
        log.infof("card.blockRequest success cardId=%d last4=%s", id, safeLast4(card));
    }

    private boolean checkOwnershipMismatch(Card card, Authentication authentication) {
        String ownerEmail = card.getUser().getEmail();
        List<String> roles = authentication.getAuthorities()
                .stream().map(GrantedAuthority::getAuthority).toList();
        return !ownerEmail.equals(authentication.getName()) && !roles.contains("ROLE_ADMIN");
    }

    @Transactional
    public BalanceResponse getCardBalance(Long id, Authentication authentication) {
        log.debugf("card.balance.get attempt cardId=%d user=%s", id, MaskUtil.maskEmail(authenticationName(authentication)));

        Card card = findById(id);
        if (!card.getUser().getEmail().equals(authentication.getName())) {
            log.warnf("card.balance.get denied cardId=%d user=%s owner=%s",
                    id,
                    MaskUtil.maskEmail(authenticationName(authentication)),
                    MaskUtil.maskEmail(card.getUser() != null ? card.getUser().getEmail() : null));
            throw new AccessDeniedException("You are not allowed to see the balance of card with id " + id);
        }

        log.debugf("card.balance.get success cardId=%d last4=%s", id, safeLast4(card));
        return new BalanceResponse(maskedNumber(card), card.getBalance());
    }

    private List<BalanceResponse> getCardBalances(Authentication authentication) {
        String email = authenticationName(authentication);
        log.debugf("card.balance.getTotal attempt user=%s", MaskUtil.maskEmail(email));

        Collection<Card> cards = cardRepository.findCardsByUser_Email(email);
        if (cards.isEmpty()) {
            log.infof("card.balance.getTotal notFound user=%s", MaskUtil.maskEmail(email));
            throw new NoSuchElementException("Not found any cards owned by user.");
        }

        log.debugf("card.balance.getTotal success user=%s cards=%d", MaskUtil.maskEmail(email), cards.size());

        List<BalanceResponse> balances = new ArrayList<>();
        cards.forEach(card -> balances.add(new BalanceResponse(maskedNumber(card), card.getBalance())));
        return balances;
    }

    @Transactional
    public TotalBalanceResponse getTotalBalance(Authentication authentication) {
        List<BalanceResponse> balances = getCardBalances(authentication);
        BigDecimal totalBalance = balances.stream()
                .map(BalanceResponse::balance)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new TotalBalanceResponse(balances, totalBalance);
    }

    @Transactional
    public Map<String, BalanceResponse> transfer(TransferRequest request, Authentication authentication) {
        String email = authenticationName(authentication);
        Long fromId = request.fromId();
        Long toId = request.toId();

        log.infof("card.transfer attempt user=%s fromId=%d toId=%d", MaskUtil.maskEmail(email), fromId, toId);

        Card fromCard = findById(fromId);
        Card toCard = findById(toId);

        performTransferChecks(email, fromCard, toCard, request.amount());

        fromCard.setBalance(fromCard.getBalance().subtract(request.amount()));
        toCard.setBalance(toCard.getBalance().add(request.amount()));

        cardRepository.save(fromCard);
        cardRepository.save(toCard);

        BalanceResponse from = new BalanceResponse(maskedNumber(fromCard), fromCard.getBalance());
        BalanceResponse to = new BalanceResponse(maskedNumber(toCard), toCard.getBalance());

        log.infof("card.transfer success user=%s fromId=%d(last4=%s) toId=%d(last4=%s)",
                MaskUtil.maskEmail(email),
                fromId, safeLast4(fromCard),
                toId, safeLast4(toCard));

        return Map.of("fromCard", from, "toCard", to);
    }

    private void performTransferChecks(String email, Card fromCard, Card toCard, BigDecimal amount) {
        Long fromId = fromCard.getId();
        Long toId = toCard.getId();
        boolean ownsFrom = fromCard.getUser().getEmail().equals(email);
        boolean ownsTo = toCard.getUser().getEmail().equals(email);
        if (!ownsFrom || !ownsTo) {
            log.warnf("card.transfer denied user=%s ownsFrom=%s ownsTo=%s fromId=%d toId=%d",
                    MaskUtil.maskEmail(email), ownsFrom, ownsTo, fromId, toId);
            throw new AccessDeniedException("Transfers are allowed only between owned cards.");
        }

        if (fromCard.getStatus() != CardStatus.ACTIVE || toCard.getStatus() != CardStatus.ACTIVE) {
            log.warnf("card.transfer failed: inactive card(s) user=%s fromId=%d(%s) toId=%d(%s)",
                    MaskUtil.maskEmail(email), fromId, fromCard.getStatus(), toId, toCard.getStatus());
            throw new TransferException("One or both cards are not active.");
        }

        if (fromCard.getBalance().compareTo(amount) < 0) {
            log.warnf("card.transfer failed: insufficient balance user=%s fromId=%d", MaskUtil.maskEmail(email), fromId);
            throw new TransferException("Insufficient balance.");
        }
    }

    private String maskedNumber(Card card) {
        return "**** **** **** " + card.getLast4();
    }

    private static String authenticationName(Authentication authentication) {
        return authentication != null ? authentication.getName() : null;
    }

    private static String safeLast4(Card card) {
        if (card == null) return null;
        try {
            return card.getLast4();
        } catch (Exception e) {
            return null;
        }
    }

}
