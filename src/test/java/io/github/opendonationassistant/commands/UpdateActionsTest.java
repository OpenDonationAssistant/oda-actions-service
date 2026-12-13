package io.github.opendonationassistant.commands;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import io.github.opendonationassistant.api.UpdateActionsApi.UpdateActionResult;
import io.github.opendonationassistant.api.UpdateActionsApi.UpdateActionsCommand;
import io.github.opendonationassistant.api.UpdateActionsApi.UpdatedAction;
import io.github.opendonationassistant.repository.Action;
import io.github.opendonationassistant.repository.ActionData;
import io.github.opendonationassistant.repository.ActionRepository;
import io.micronaut.http.HttpResponse;
import io.micronaut.security.authentication.Authentication;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import org.instancio.junit.Given;
import org.instancio.junit.InstancioExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(InstancioExtension.class)
public class UpdateActionsTest {

  ActionRepository repository = mock(ActionRepository.class);
  UpdateActions controller = new UpdateActions(repository);

  @Test
  public void testUpdatingAction(
    @Given Authentication auth,
    @Given UpdatedAction updated
  ) throws Exception {
    var stored = mock(Action.class);
    var refreshed = mock(Action.class);
    when(
      repository.findByIdAndRecipientId(updated.id(), "testuser")
    ).thenReturn(Optional.of(stored));
    when(stored.update(updated.name(), updated.price(), updated.category()))
      .thenReturn(CompletableFuture.completedFuture(refreshed));
    when(refreshed.data()).thenReturn(storedData(updated));

    var response = controller
      .updateActions(new UpdateActionsCommand(List.of(updated)), auth)
      .get();

    verify(stored).update(updated.name(), updated.price(), updated.category());
    var result = singleResult(response);
    assertTrue(result.success());
    assertEquals("", result.message());
    var action = Objects.requireNonNull(result.action());
    assertEquals(updated.id(), action.id());
    assertEquals(updated.name(), action.name());
    assertEquals(updated.price(), action.price());
    assertEquals(updated.category(), action.category());
    assertEquals("streamer", action.provider());
  }

  @Test
  public void testUpdatingUnknownActionReportsFailure(
    @Given Authentication auth,
    @Given UpdatedAction updated
  ) throws Exception {
    when(
      repository.findByIdAndRecipientId(updated.id(), "testuser")
    ).thenReturn(Optional.empty());

    var response = controller
      .updateActions(new UpdateActionsCommand(List.of(updated)), auth)
      .get();

    var result = singleResult(response);
    assertFalse(result.success());
    assertEquals("Action not found", result.message());
    assertNull(result.action());
  }

  @Test
  public void testLookupUsesOwnerIdFromAuthentication(
    @Given UpdatedAction updated
  ) throws Exception {
    var auth = Authentication.build(
      "principal",
      Map.of("preferred_username", "owner")
    );
    when(repository.findByIdAndRecipientId(updated.id(), "owner"))
      .thenReturn(Optional.empty());

    controller.updateActions(new UpdateActionsCommand(List.of(updated)), auth).get();

    verify(repository).findByIdAndRecipientId(updated.id(), "owner");
  }

  @Test
  public void testUpdatingWithoutPreferredUsernameIsUnauthorized(
    @Given UpdatedAction updated
  ) {
    var auth = Authentication.build("user", Map.of());

    var response = controller
      .updateActions(new UpdateActionsCommand(List.of(updated)), auth)
      .join();

    assertEquals(401, response.code());
    verify(repository, never()).findByIdAndRecipientId(any(), any());
  }

  private UpdateActionResult singleResult(
    HttpResponse<List<UpdateActionResult>> response
  ) {
    assertEquals(200, response.code());
    var results = response.getBody().orElseThrow();
    assertEquals(1, results.size());
    return results.getFirst();
  }

  private ActionData storedData(UpdatedAction updated) {
    return new ActionData(
      updated.id(),
      "testuser",
      updated.category(),
      "streamer",
      updated.name(),
      updated.price(),
      "game",
      true,
      Map.of()
    );
  }
}
