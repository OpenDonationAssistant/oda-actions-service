package io.github.opendonationassistant.commands;

import io.github.opendonationassistant.api.ActionControllerApi.ActionDto;
import io.github.opendonationassistant.api.AddActionApi;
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
public class AddAction extends BaseController implements AddActionApi {

  private final ODALogger log = new ODALogger(this);
  private final ActionRepository repository;

  @Inject
  public AddAction(ActionRepository repository) {
    this.repository = repository;
  }

  public CompletableFuture<
    HttpResponse<List<AddActionApi.AddActionResult>>
  > execute(AddActionApi.AddActionsCommand command, Authentication auth) {
    var recipientId = getOwnerId(auth);
    if (recipientId.isEmpty()) {
      return CompletableFuture.completedFuture(HttpResponse.unauthorized());
    }
    log.info(
      "Received AddActionsCommand",
      Map.of("command", command, "recipientId", recipientId.get())
    );
    return command
      .actions()
      .stream()
      .map(action ->
        repository
          .create(
            recipientId.get(),
            action.category(),
            Optional.ofNullable(action.provider())
              .map(String::trim)
              .filter(it -> !it.isBlank())
              .orElse("DonationListener"),
            action.name(),
            action.price(),
            action.game(),
            action.payload()
          )
          .thenApply(it -> {
            var list = new ArrayList<AddActionApi.AddActionResult>();
            list.add(
              new AddActionApi.AddActionResult(
                true,
                "",
                ActionDto.from(it.data())
              )
            );
            return list;
          })
      )
      .reduce(
        CompletableFuture.completedFuture(
          new ArrayList<AddActionApi.AddActionResult>()
        ),
        (f1, f2) -> {
          return f1.thenCombine(f2, (l1, l2) -> {
            l1.addAll(l2);
            return l1;
          });
        }
      )
      .thenApply(results -> HttpResponse.ok(results));
  }
}
