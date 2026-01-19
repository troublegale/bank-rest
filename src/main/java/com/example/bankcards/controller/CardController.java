package com.example.bankcards.controller;

import com.example.bankcards.dto.*;
import com.example.bankcards.entity.Card;
import com.example.bankcards.service.CardService;
import com.example.bankcards.util.ModelDTOConverter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/cards")
@RequiredArgsConstructor
@Tag(name = "Cards", description = "Card operations")
@SecurityRequirement(name = "bearerAuth")
public class CardController {

    private final CardService cardService;

    public record TransferResponse(
            @Schema(implementation = BalanceResponse.class) BalanceResponse fromCard,
            @Schema(implementation = BalanceResponse.class) BalanceResponse toCard
    ) {}

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            operationId = "getCards",
            summary = "Get list of cards",
            description = """
                    Get a list of bank cards using filters and pagination.
                    Users see only their cards. Admins see all cards.
                    """
    )
    @Parameters({
            @Parameter(
                    name = "page", in = ParameterIn.QUERY,
                    description = "Number of the page. Default is 0.",
                    schema = @Schema(type = "integer", format = "int32", defaultValue = "0")
            ),
            @Parameter(
                    name = "size", in = ParameterIn.QUERY,
                    description = "Size of the page. Default is 10.",
                    schema = @Schema(type = "integer", format = "int32", defaultValue = "10")
            ),
            @Parameter(
                    name = "sort", in = ParameterIn.QUERY,
                    description = """
                            Name of the field by which the sorting is going to be applied
                            with an optional direction. Can be used multiple times to
                            apply sorting by multiple fields. Default sorting is by id with
                            ascending direction.
                            Possible options: {id, userId, last4, cardholderName,
                            expirationMonth, expirationYear, status, balance}
                            """,
                    schema = @Schema(type = "string", example = "id_asc")
            ),

            @Parameter(
                    name = "userId", in = ParameterIn.QUERY,
                    schema = @Schema(type = "integer", format = "int64", example = "1")
            ),
            @Parameter(
                    name = "userId_gt", in = ParameterIn.QUERY,
                    description = "Filter for the user id field (greater than)",
                    schema = @Schema(type = "integer", format = "int64", example = "1")
            ),
            @Parameter(
                    name = "userId_lt", in = ParameterIn.QUERY,
                    description = "Filter for the user id field (less than)",
                    schema = @Schema(type = "integer", format = "int64", example = "1")
            ),

            @Parameter(
                    name = "cardholderName", in = ParameterIn.QUERY,
                    description = "Filter for the cardholder name field (exact match).",
                    schema = @Schema(type = "string", example = "ROBERT%20MARTIN")
            ),
            @Parameter(
                    name = "cardholderName_like", in = ParameterIn.QUERY,
                    description = "Filter for the cardholder name field (by substring)",
                    schema = @Schema(type = "string", example = "ROBERT")
            ),

            @Parameter(
                    name = "last4", in = ParameterIn.QUERY,
                    description = "Filter for the last 4 digits of the card number (exact match)",
                    schema = @Schema(type = "string", example = "0123")
            ),
            @Parameter(
                    name = "last4_gt", in = ParameterIn.QUERY,
                    description = "Filter for the last 4 digits of the card number (greater than)",
                    schema = @Schema(type = "string", example = "0123")
            ),
            @Parameter(
                    name = "last4_lt", in = ParameterIn.QUERY,
                    description = "Filter for the last 4 digits of the card number (less than)",
                    schema = @Schema(type = "string", example = "0123")
            ),
            @Parameter(
                    name = "last4_like", in = ParameterIn.QUERY,
                    description = "Filter for the last 4 digits of the card number (by entry)",
                    schema = @Schema(type = "string", example = "07")
            ),

            @Parameter(
                    name = "expirationMonth", in = ParameterIn.QUERY,
                    description = "Filter for the expiration month field (exact match)",
                    schema = @Schema(type = "integer", format = "int16", example = "5")
            ),
            @Parameter(
                    name = "expirationMonth_gt", in = ParameterIn.QUERY,
                    description = "Filter for the expiration month field (greater than)",
                    schema = @Schema(type = "integer", format = "int16", example = "5")
            ),
            @Parameter(
                    name = "expirationMonth_lt", in = ParameterIn.QUERY,
                    description = "Filter for the expiration month field (less than)",
                    schema = @Schema(type = "integer", format = "int16", example = "5")
            ),

            @Parameter(
                    name = "expirationYear", in = ParameterIn.QUERY,
                    description = "Filter for the expiration year field (exact match)",
                    schema = @Schema(type = "integer", format = "int16", example = "2026")
            ),
            @Parameter(
                    name = "expirationYear_gt", in = ParameterIn.QUERY,
                    description = "Filter for the expiration year field (greater than)",
                    schema = @Schema(type = "integer", format = "int16", example = "2026")
            ),
            @Parameter(
                    name = "expirationYear_lt", in = ParameterIn.QUERY,
                    description = "Filter for the expiration year field (less than)",
                    schema = @Schema(type = "integer", format = "int16", example = "2026")
            ),

            @Parameter(
                    name = "status", in = ParameterIn.QUERY,
                    description = "Filter for the card status field",
                    schema = @Schema(
                            type = "string",
                            allowableValues = {"CREATED", "ACTIVE", "BLOCKED", "EXPIRED"}
                    )
            )
    })
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Successful operation",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = PageResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Bad query parameters",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "User unauthorized",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            ),
            @ApiResponse(
                    description = "Unexpected error",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            )
    })
    public PageResponse<Card> getCards(
            @RequestParam(defaultValue = "0") @Valid Integer page,
            @RequestParam(defaultValue = "10") @Valid Integer size,
            @RequestParam(required = false) @Valid List<String> sort,

            @Parameter(hidden = true)
            @RequestParam(required = false) @Valid Map<String, String> filters
    ) {
        return null;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            operationId = "createCard",
            summary = "Create card",
            description = "Create a new bank card. Available only to ROLE_ADMIN.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = CardRequest.class))
            )
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Card created",
                    headers = @Header(
                            name = "Location",
                            description = "URL of the created card",
                            schema = @Schema(type = "string", example = "/cards/1")
                    ),
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = CardResponse.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Bad request body",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "User unauthorized",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Insufficient privileges",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            ),
            @ApiResponse(
                    description = "Unexpected error",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            )
    })
    public ResponseEntity<CardResponse> createCard(@NotNull @Valid @RequestBody CardRequest cardRequest) {
        Card card = cardService.createCard(cardRequest);
        CardResponse body = ModelDTOConverter.convert(card);

        String location = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(card.getId())
                .toUriString();

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .header(HttpHeaders.LOCATION, location)
                .body(body);
    }

    @GetMapping(value = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            operationId = "getCard",
            summary = "Get card",
            description = "Get a bank card by id."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Successful operation",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = CardResponse.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "User unauthorized",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Card is not owned by the user",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Card not found",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            ),
            @ApiResponse(
                    description = "Unexpected error",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            )
    })
    public CardResponse getCard(
            @Parameter(name = "id", required = true,
                    schema = @Schema(type = "integer", format = "int64", example = "1"))
            @PathVariable @Valid Long id,
            Authentication authentication
    ) {
        Card card = cardService.getCard(id, authentication);
        return ModelDTOConverter.convert(card);
    }

    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            operationId = "updateCard",
            summary = "Update card",
            description = "Update a bank card. Available only to ROLE_ADMIN.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = CardRequest.class))
            )
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Card updated",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = CardResponse.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Bad request body",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "User unauthorized",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Insufficient privileges",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Card not found",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            ),
            @ApiResponse(
                    description = "Unexpected error",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            )
    })
    public CardResponse updateCard(
            @Parameter(name = "id", required = true,
                    schema = @Schema(type = "integer", format = "int64", example = "1"))
            @PathVariable @Valid Long id,
            @NotNull @Valid @RequestBody CardRequest cardRequest
    ) {
        Card card = cardService.updateCard(id, cardRequest);
        return ModelDTOConverter.convert(card);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            operationId = "deleteCard",
            summary = "Delete card",
            description = "Delete a bank card by id. Available only to ROLE_ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Successful operation"),
            @ApiResponse(
                    responseCode = "401",
                    description = "User unauthorized",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Insufficient privileges",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Card not found",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            ),
            @ApiResponse(
                    description = "Unexpected error",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            )
    })
    public ResponseEntity<?> deleteCard(
            @Parameter(name = "id", required = true,
                    schema = @Schema(type = "integer", format = "int64", example = "1"))
            @PathVariable @Valid Long id
    ) {
        cardService.deleteCard(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(value = "/{id}/activate", produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            operationId = "activateCard",
            summary = "Activate card",
            description = "Activate a bank card by id. Available only to ROLE_ADMIN."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Successful operation",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = CardResponse.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "User unauthorized",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Insufficient privileges",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Card not found",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Card is already activated or expired",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            ),
            @ApiResponse(
                    description = "Unexpected error",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            )
    })
    public CardResponse activateCard(
            @Parameter(name = "id", required = true,
                    schema = @Schema(type = "integer", format = "int64", example = "1"))
            @PathVariable @Valid Long id
    ) {
        Card card = cardService.activateCard(id);
        return ModelDTOConverter.convert(card);
    }

    @PostMapping("/{id}/block-request")
    @Operation(
            operationId = "cardBlockRequest",
            summary = "Request card blocking",
            description = "Post a ticket with a blocking request for a card by id."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Block request created"),
            @ApiResponse(
                    responseCode = "401",
                    description = "User unauthorized",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Card is not owned by the user",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Card not found",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            ),
            @ApiResponse(
                    description = "Unexpected error",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            )
    })
    public ResponseEntity<?> requestCardBlocking(
            @Parameter(name = "id", required = true,
                    schema = @Schema(type = "integer", format = "int64", example = "1"))
            @PathVariable @Valid Long id,
            Authentication authentication
    ) {
        cardService.requestCardBlocking(id, authentication);
        return ResponseEntity.noContent().build();
    }

    @GetMapping(value = "/{id}/balance", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            operationId = "getBalance",
            summary = "Get card balance",
            description = "Get the balance of the bank card by id."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Successful operation",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = BalanceResponse.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "User unauthorized",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Card is not owned by the user",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Card not found",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            ),
            @ApiResponse(
                    description = "Unexpected error",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            )
    })
    public BalanceResponse getCardBalance(
            @Parameter(name = "id", required = true,
                    schema = @Schema(type = "integer", format = "int64", example = "1"))
            @PathVariable @Valid Long id,
            Authentication authentication
    ) {
        return cardService.getCardBalance(id, authentication);
    }

    @GetMapping(value = "/balance", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            operationId = "getTotalBalance",
            summary = "Get total card balance",
            description = "Get the balance of all bank cards owned by user."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Successful operation",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = TotalBalanceResponse.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "User unauthorized",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "User does not own any cards",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            ),
            @ApiResponse(
                    description = "Unexpected error",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            )
    })
    public TotalBalanceResponse getTotalBalance(Authentication authentication) {
        List<BalanceResponse> balances = cardService.getCardBalances(authentication);
        BigDecimal totalBalance = balances.stream()
                .map(BalanceResponse::balance)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new TotalBalanceResponse(balances, totalBalance);
    }

    @PostMapping(value = "/transfer", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            operationId = "transfer",
            summary = "Transfer between cards",
            description = "Perform a transfer between two owned bank cards.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = TransferRequest.class))
            )
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Successful operation",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = TransferResponse.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Bad request body",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "User unauthorized",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            ),
            @ApiResponse(
                    responseCode = "402",
                    description = "Insufficient balance",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "One or both cards are not owned by the user",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "One or both cards not found",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Same card transfer",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            ),
            @ApiResponse(
                    description = "Unexpected error",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            )
    })
    public TransferResponse transfer(
            @NotNull @RequestBody @Valid TransferRequest transferRequest,
            Authentication authentication
    ) {
        Map<String, BalanceResponse> result = cardService.transfer(transferRequest, authentication);
        return new TransferResponse(result.get("fromCard"), result.get("toCard"));
    }
}
