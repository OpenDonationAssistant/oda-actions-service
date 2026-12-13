package io.github.opendonationassistant.api;

import io.github.opendonationassistant.api.ActionControllerApi.ActionDto;
import io.github.opendonationassistant.commons.Amount;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Post;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.authentication.Authentication;
import io.micronaut.security.rules.SecurityRule;
import io.micronaut.serde.annotation.Serdeable;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.annotation.Nullable;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Controller
public interface UpdateActionsApi {
  @Post("/actions/commands/update-actions")
  @Secured(SecurityRule.IS_AUTHENTICATED)
  @Operation(
    summary = "Update actions",
    description = "Updates name, price and category of existing actions"
  )
  @ApiResponse(
    responseCode = "200",
    description = "Actions successfully updated",
    content = @Content(
      mediaType = "application/json",
      array = @ArraySchema(
        schema = @Schema(implementation = UpdateActionResult.class)
      )
    )
  )
  CompletableFuture<HttpResponse<List<UpdateActionResult>>> updateActions(
    @Valid @Body UpdateActionsCommand command,
    Authentication auth
  );

  @Serdeable
  record UpdateActionsCommand(@Valid @NotNull List<UpdatedAction> actions) {}

  @Serdeable
  record UpdatedAction(
    @NotBlank String id,
    @NotBlank String name,
    @NotNull Amount price,
    @NotBlank String category
  ) {}

  @Serdeable
  record UpdateActionResult(
    Boolean success,
    String message,
    @Nullable ActionDto action
  ) {}
}
