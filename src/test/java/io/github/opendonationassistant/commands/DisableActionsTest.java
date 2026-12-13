package io.github.opendonationassistant.commands;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import io.github.opendonationassistant.api.DisableActionsApi.DisableActionsCommand;
import io.github.opendonationassistant.repository.Action;
import io.github.opendonationassistant.repository.ActionRepository;
import io.micronaut.security.authentication.Authentication;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import org.instancio.junit.Given;
import org.instancio.junit.InstancioExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(InstancioExtension.class)
public class DisableActionsTest {

  ActionRepository repository = mock(ActionRepository.class);
  DisableActions controller = new DisableActions(repository);

  @Test
  public void testDisableByRepeatedIdTogglesOnce(@Given Authentication auth)
    throws Exception {
    var action = togglableAction();
    when(repository.findByIdAndRecipientId("id1", "testuser")).thenReturn(
      Optional.of(action)
    );

    var response = controller
      .execute(
        new DisableActionsCommand(null, null, null, List.of("id1", "id1")),
        auth
      )
      .get();

    assertEquals(200, response.code());
    verify(action, times(1)).disable();
  }

  @Test
  public void testDisableWithEmptyIdsTogglesNothing(@Given Authentication auth)
    throws Exception {
    var response = controller
      .execute(new DisableActionsCommand(null, null, null, List.of()), auth)
      .get();

    assertEquals(200, response.code());
    assertTrue(response.getBody().orElseThrow().ids().isEmpty());
  }

  @Test
  public void testDisableWithIdsIgnoresFilters(@Given Authentication auth)
    throws Exception {
    var action = togglableAction();
    when(repository.findByIdAndRecipientId("id1", "testuser")).thenReturn(
      Optional.of(action)
    );

    var response = controller
      .execute(
        new DisableActionsCommand(null, "streamer", null, List.of("id1")),
        auth
      )
      .get();

    assertEquals(200, response.code());
    verify(action).disable();
  }

  @Test
  public void testDisableByProviderUsesFilterSpec(@Given Authentication auth)
    throws Exception {
    var action = togglableAction();
    when(repository.findAll(any())).thenReturn(List.of(action));

    var response = controller
      .execute(new DisableActionsCommand(null, "streamer", null, null), auth)
      .get();

    assertEquals(200, response.code());
    verify(repository).findAll(any());
    verify(action).disable();
  }

  @Test
  public void testDisableWithoutPreferredUsernameIsUnauthorized() {
    var auth = Authentication.build("user", Map.of());

    var response = controller
      .execute(
        new DisableActionsCommand(null, null, null, List.of("id1")),
        auth
      )
      .join();

    assertEquals(401, response.code());
    verify(repository, never()).findByIdAndRecipientId(any(), any());
    verify(repository, never()).findAll(any());
  }

  private Action togglableAction() {
    var action = mock(Action.class);
    when(action.disable()).thenReturn(CompletableFuture.completedFuture(null));
    return action;
  }
}
