package io.github.opendonationassistant.commands;

import io.github.opendonationassistant.api.ActionControllerApi.ActionDto;
import io.github.opendonationassistant.api.UpdateActionsApi;
import io.github.opendonationassistant.commons.logging.ODALogger;
import io.github.opendonationassistant.commons.micronaut.BaseController;
import io.github.opendonationassistant.repository.ActionRepository;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.annotation.Controller;
import io.micronaut.security.authentication.Authentication;
import io.micronaut.validation.Validated;
import jakarta.inject.Inject;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

@Controller
@Validated
public class UpdateActions extends BaseController implements UpdateActionsApi {

  private final ODALogger log = new ODALogger(this);
  private final ActionRepository repository;

  @Inject
  public UpdateActions(ActionRepository repository) {
    this.repository = repository;
  }

  @Override
  public CompletableFuture<
    HttpResponse<List<UpdateActionsApi.UpdateActionResult>>
  > updateActions(
    UpdateActionsApi.UpdateActionsCommand command,
    Authentication auth
  ) {
    Optional<String> ownerIdOpt = getOwnerId(auth);
    if (ownerIdOpt.isEmpty()) {
      return CompletableFuture.completedFuture(HttpResponse.unauthorized());
    }
    String ownerId = ownerIdOpt.get();
    log.info(
      "Received UpdateActionsCommand",
      Map.of("command", command, "recipientId", ownerId)
    );
    return command
      .actions()
      .stream()
      .map(action -> update(ownerId, action))
      .reduce(
        CompletableFuture.completedFuture(
          new ArrayList<UpdateActionsApi.UpdateActionResult>()
        ),
        (f1, f2) ->
          f1.thenCombine(f2, (results, updated) -> {
            results.addAll(updated);
            return results;
          })
      )
      .thenApply(results -> HttpResponse.ok(results));
  }

  private CompletableFuture<List<UpdateActionsApi.UpdateActionResult>> update(
    String ownerId,
    UpdateActionsApi.UpdatedAction action
  ) {
    return repository
      .findByIdAndRecipientId(action.id(), ownerId)
      .map(found ->
        found
          .update(action.name(), action.price(), action.category())
          .thenApply(updated ->
            List.of(
              new UpdateActionsApi.UpdateActionResult(
                true,
                "",
                ActionDto.from(updated.data())
              )
            )
          )
      )
      .orElseGet(() ->
        CompletableFuture.completedFuture(
          List.of(
            new UpdateActionsApi.UpdateActionResult(
              false,
              "Action not found",
              null
            )
          )
        )
      );
  }
}
