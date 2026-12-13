package io.github.opendonationassistant.commands;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import io.github.opendonationassistant.api.EnableActionsApi.EnableActionsCommand;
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
public class EnableActionsTest {

  ActionRepository repository = mock(ActionRepository.class);
  EnableActions controller = new EnableActions(repository);

  @Test
  public void testEnableByIdsDoesNotQueryAllActions(
    @Given Authentication auth
  ) throws Exception {
    var action = togglableAction();
    when(repository.findByIdAndRecipientId("id1", "testuser"))
      .thenReturn(Optional.of(action));

    var response = controller
      .execute(new EnableActionsCommand(null, null, null, List.of("id1")), auth)
      .get();

    assertEquals(200, response.code());
    verify(action).enable();
  }

  @Test
  public void testEnableByRepeatedIdTogglesOnce(
    @Given Authentication auth
  ) throws Exception {
    var action = togglableAction();
    when(repository.findByIdAndRecipientId("id1", "testuser"))
      .thenReturn(Optional.of(action));

    var response = controller
      .execute(
        new EnableActionsCommand(null, null, null, List.of("id1", "id1")),
        auth
      )
      .get();

    assertEquals(200, response.code());
    verify(action, times(1)).enable();
  }

  @Test
  public void testEnableWithEmptyIdsTogglesNothing(
    @Given Authentication auth
  ) throws Exception {
    var response = controller
      .execute(new EnableActionsCommand(null, null, null, List.of()), auth)
      .get();

    assertEquals(200, response.code());
    assertTrue(response.getBody().orElseThrow().ids().isEmpty());
    verify(repository, never()).findByIdAndRecipientId(any(), any());
    verify(repository, never()).findAll(any());
  }

  @Test
  public void testEnableWithIdsIgnoresFilters(
    @Given Authentication auth
  ) throws Exception {
    var action = togglableAction();
    when(repository.findByIdAndRecipientId("id1", "testuser"))
      .thenReturn(Optional.of(action));

    var response = controller
      .execute(
        new EnableActionsCommand("category", null, null, List.of("id1")),
        auth
      )
      .get();

    assertEquals(200, response.code());
    verify(action).enable();
    verify(repository, never()).findAll(any());
  }

  @Test
  public void testEnableByCategoryUsesFilterSpec(
    @Given Authentication auth
  ) throws Exception {
    var action = togglableAction();
    when(repository.findAll(any())).thenReturn(List.of(action));

    var response = controller
      .execute(new EnableActionsCommand("category", null, null, null), auth)
      .get();

    assertEquals(200, response.code());
    verify(repository).findAll(any());
    verify(action).enable();
    verify(repository, never()).findByIdAndRecipientId(any(), any());
  }

  @Test
  public void testEnableWithoutPreferredUsernameIsUnauthorized() {
    var auth = Authentication.build("user", Map.of());

    var response = controller
      .execute(new EnableActionsCommand(null, null, null, List.of("id1")), auth)
      .join();

    assertEquals(401, response.code());
    verify(repository, never()).findByIdAndRecipientId(any(), any());
    verify(repository, never()).findAll(any());
  }

  private Action togglableAction() {
    var action = mock(Action.class);
    when(action.enable()).thenReturn(CompletableFuture.completedFuture(null));
    return action;
  }
}
