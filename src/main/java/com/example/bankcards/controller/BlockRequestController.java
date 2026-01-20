package com.example.bankcards.controller;

import com.example.bankcards.dto.AppError;
import com.example.bankcards.dto.PageResponse;
import com.example.bankcards.entity.BlockRequestTicket;
import com.example.bankcards.service.BlockRequestTicketService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/block-requests")
@RequiredArgsConstructor
@Tag(name = "Block requests", description = "Block request operations")
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasRole('ADMIN')")
public class BlockRequestController {

    private final BlockRequestTicketService blockRequestTicketService;

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            operationId = "getBlockRequests",
            summary = "Get block requests",
            description = """
                    Get a list of bank card blocking requests.
                    Available only to ROLE_ADMIN.
                    """
    )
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
                    responseCode = "401",
                    description = "User unauthorized",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Insufficient privileges",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class)
                    )
            ),
            @ApiResponse(
                    description = "Unexpected error",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class)
                    )
            )
    })
    public PageResponse<BlockRequestTicket> getBlockRequests(
            @Parameter(
                    name = "pending",
                    description = "Whether or not to show only pending requests. Default is true",
                    schema = @Schema(type = "boolean", defaultValue = "true")
            )
            @RequestParam(defaultValue = "true") @Valid Boolean pending,

            @Parameter(
                    name = "page",
                    description = "Number of the page. Default is 0.",
                    schema = @Schema(type = "integer", format = "int32", defaultValue = "0")
            )
            @RequestParam(defaultValue = "0") @Valid Integer page,

            @Parameter(
                    name = "size",
                    description = "Size of the page. Default is 10.",
                    schema = @Schema(type = "integer", format = "int32", defaultValue = "10")
            )
            @RequestParam(defaultValue = "10") @Valid Integer size
    ) {
        Page<BlockRequestTicket> blockRequestsPage =
                blockRequestTicketService.getBlockRequestTickets(page, size, pending);

        List<BlockRequestTicket> items = blockRequestsPage.getContent();
        return new PageResponse<>(
                items,
                page,
                size,
                blockRequestsPage.getTotalElements(),
                blockRequestsPage.getTotalPages()
        );
    }

    @GetMapping(value = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            operationId = "getBlockRequest",
            summary = "Get block request",
            description = """
                    Get a bank card blocking request by id.
                    Available only to ROLE_ADMIN.
                    """
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Successful operation",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = BlockRequestTicket.class)
                    )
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
                    description = "Block request not found",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            ),
            @ApiResponse(
                    description = "Unexpected error",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            )
    })
    public BlockRequestTicket getBlockRequest(
            @Parameter(
                    name = "id",
                    required = true,
                    schema = @Schema(type = "integer", format = "int64")
            )
            @PathVariable @Valid Long id
    ) {
        return blockRequestTicketService.getById(id);
    }

    @PostMapping(value = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            operationId = "approveBlockRequest",
            summary = "Approve block request",
            description = """
                    Approve a bank card blocking request by id.
                    Available only to ROLE_ADMIN.
                    """
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Successful operation",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = BlockRequestTicket.class))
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
                    description = "Block request not found",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Request already resolved",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            ),
            @ApiResponse(
                    description = "Unexpected error",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            )
    })
    public BlockRequestTicket approveBlockRequest(
            @Parameter(name = "id", required = true, schema = @Schema(type = "integer", format = "int64"))
            @PathVariable @Valid Long id
    ) {
        return blockRequestTicketService.approveById(id);
    }

    @DeleteMapping(value = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            operationId = "rejectBlockRequest",
            summary = "Reject block request",
            description = """
                    Reject a bank card blocking request by id.
                    Available only to ROLE_ADMIN.
                    """
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Successful operation",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = BlockRequestTicket.class))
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
                    description = "Block request not found",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Request already resolved",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            ),
            @ApiResponse(
                    description = "Unexpected error",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            )
    })
    public BlockRequestTicket rejectBlockRequest(
            @Parameter(name = "id", required = true, schema = @Schema(type = "integer", format = "int64"))
            @PathVariable @Valid Long id
    ) {
        return blockRequestTicketService.rejectById(id);
    }
}
