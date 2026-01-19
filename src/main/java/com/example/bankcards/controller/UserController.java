package com.example.bankcards.controller;

import com.example.bankcards.dto.AppError;
import com.example.bankcards.dto.PageResponse;
import com.example.bankcards.dto.UserRequest;
import com.example.bankcards.dto.UserResponse;
import com.example.bankcards.entity.User;
import com.example.bankcards.security.UserService;
import com.example.bankcards.util.ModelDTOConverter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Tag(name = "Users", description = "User operations")
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasRole('ADMIN')")
public class UserController {

    private final UserService userService;

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            operationId = "getUsers",
            summary = "Get users",
            description = """
                    Get a list of users using filters and pagination.
                    Available only to ROLE_ADMIN.
                    """
    )
    @Parameters({
            @Parameter(
                    name = "page",
                    in = ParameterIn.QUERY,
                    description = "Number of the page. Default is 0.",
                    schema = @Schema(type = "integer", format = "int32", defaultValue = "0")
            ),
            @Parameter(
                    name = "size",
                    in = ParameterIn.QUERY,
                    description = "Size of the page. Default is 10.",
                    schema = @Schema(type = "integer", format = "int32", defaultValue = "10")
            ),
            @Parameter(
                    name = "sort",
                    in = ParameterIn.QUERY,
                    description = """
                            Name of the field by which the sorting is going to be applied
                            with an optional direction. Can be used multiple times to
                            apply sorting by multiple fields. Default sorting is by id with
                            ascending direction.
                            Possible options: {id, firstName, lastName, email}
                            """,
                    schema = @Schema(type = "string", example = "id_asc")
            ),
            @Parameter(
                    name = "firstName",
                    in = ParameterIn.QUERY,
                    description = "Filter for the first name field (exact match)",
                    schema = @Schema(type = "string", example = "ROBERT")
            ),
            @Parameter(
                    name = "firstName_like",
                    in = ParameterIn.QUERY,
                    description = "Filter for the first name field (by substring)",
                    schema = @Schema(type = "string", example = "ROB")
            ),
            @Parameter(
                    name = "lastName",
                    in = ParameterIn.QUERY,
                    description = "Filter for the last name field (exact match)",
                    schema = @Schema(type = "string", example = "MARTIN")
            ),
            @Parameter(
                    name = "lastName_like",
                    in = ParameterIn.QUERY,
                    description = "Filter for the last name field (by substring)",
                    schema = @Schema(type = "string", example = "TIN")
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
    public PageResponse<UserResponse> getUsers(
            @RequestParam(defaultValue = "0") @Valid Integer page,
            @RequestParam(defaultValue = "10") @Valid Integer size,
            @RequestParam(required = false) @Valid List<String> sort,

            @Parameter(hidden = true)
            @RequestParam(required = false) @Valid Map<String, String> filters
    ) {
        Page<User> usersPage = userService.getUsers(page, size, sort, filters);
        List<UserResponse> items = ModelDTOConverter.toUserResponseList(usersPage.getContent());
        return new PageResponse<>(
                items,
                page,
                size,
                usersPage.getTotalElements(),
                usersPage.getTotalPages()
        );
    }

    @GetMapping(value = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            operationId = "getUser",
            summary = "Get user",
            description = "Get a user by id. Available only to ROLE_ADMIN."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Successful operation",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = UserResponse.class))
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
                    description = "User not found",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            ),
            @ApiResponse(
                    description = "Unexpected error",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            )
    })
    public UserResponse getUser(
            @Parameter(
                    name = "id",
                    required = true,
                    schema = @Schema(type = "integer", format = "int64", example = "1")
            )
            @PathVariable @Valid Long id
    ) {
        User user = userService.getById(id);
        return ModelDTOConverter.convert(user);
    }

    @DeleteMapping("/{id}")
    @Operation(
            operationId = "deleteUser",
            summary = "Delete user",
            description = "Delete a userd by id. Available only to ROLE_ADMIN."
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
                    description = "User not found",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            ),
            @ApiResponse(
                    description = "Unexpected error",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            )
    })
    public ResponseEntity<?> deleteUser(
            @Parameter(
                    name = "id",
                    required = true,
                    schema = @Schema(type = "integer", format = "int64", example = "1")
            )
            @PathVariable @Valid Long id
    ) {
        userService.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping(
            value = "/{id}",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @Operation(
            operationId = "updateUser",
            summary = "Update user",
            description = "Update a userd by id. Available only to ROLE_ADMIN.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = UserRequest.class)
                    )
            )
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Successful operation",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = UserResponse.class))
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
                    description = "User not found",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Email already taken",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            ),
            @ApiResponse(
                    description = "Unexpected error",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AppError.class))
            )
    })
    public UserResponse updateUser(
            @Parameter(
                    name = "id",
                    required = true,
                    schema = @Schema(type = "integer", format = "int64", example = "1")
            )
            @PathVariable @Valid Long id,
            @NotNull @Valid @org.springframework.web.bind.annotation.RequestBody UserRequest userRequest
    ) {
        User user = userService.updateById(id, userRequest);
        return ModelDTOConverter.convert(user);
    }
}
