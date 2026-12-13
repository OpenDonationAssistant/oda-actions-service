package io.github.opendonationassistant.commands;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import io.github.opendonationassistant.api.AddActionApi.AddActionResult;
import io.github.opendonationassistant.api.AddActionApi.AddActionsCommand;
import io.github.opendonationassistant.api.AddActionApi.NewAction;
import io.github.opendonationassistant.repository.Action;
import io.github.opendonationassistant.repository.ActionData;
import io.github.opendonationassistant.repository.ActionRepository;
import io.micronaut.http.HttpResponse;
import io.micronaut.security.authentication.Authentication;
import jakarta.annotation.Nullable;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.instancio.junit.Given;
import org.instancio.junit.InstancioExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(InstancioExtension.class)
public class AddActionTest {

  ActionRepository repository = mock(ActionRepository.class);
  AddAction controller = new AddAction(repository);

  @Test
  public void testAddingActionWithoutProviderUsesDonationListener(
    @Given NewAction generated,
    @Given Authentication auth
  ) throws Exception {
    var newAction = withProvider(generated, null);
    givenCreatedAction(newAction, "DonationListener");

    var response = controller
      .execute(new AddActionsCommand(List.of(newAction)), auth)
      .get();

    verify(repository).create(
      "testuser",
      newAction.category(),
      "DonationListener",
      newAction.name(),
      newAction.price(),
      newAction.game(),
      newAction.payload()
    );
    assertCreatedActions(response, newAction, "DonationListener");
  }

  @Test
  public void testAddingActionWithBlankProviderUsesDonationListener(
    @Given NewAction generated,
    @Given Authentication auth
  ) throws Exception {
    var newAction = withProvider(generated, "  ");
    givenCreatedAction(newAction, "DonationListener");

    var response = controller
      .execute(new AddActionsCommand(List.of(newAction)), auth)
      .get();

    verify(repository).create(
      "testuser",
      newAction.category(),
      "DonationListener",
      newAction.name(),
      newAction.price(),
      newAction.game(),
      newAction.payload()
    );
    assertCreatedActions(response, newAction, "DonationListener");
  }

  @Test
  public void testAddingActionWithPaddedProviderStoresTrimmedValue(
    @Given NewAction generated,
    @Given Authentication auth
  ) throws Exception {
    var newAction = withProvider(generated, " streamer ");
    givenCreatedAction(newAction, "streamer");

    var response = controller
      .execute(new AddActionsCommand(List.of(newAction)), auth)
      .get();

    verify(repository).create(
      "testuser",
      newAction.category(),
      "streamer",
      newAction.name(),
      newAction.price(),
      newAction.game(),
      newAction.payload()
    );
    assertCreatedActions(response, newAction, "streamer");
  }

  @Test
  public void testAddingActionWithStreamerProviderKeepsIt(
    @Given NewAction generated,
    @Given Authentication auth
  ) throws Exception {
    var newAction = withProvider(generated, "streamer");
    givenCreatedAction(newAction, "streamer");

    var response = controller
      .execute(new AddActionsCommand(List.of(newAction)), auth)
      .get();

    verify(repository).create(
      "testuser",
      newAction.category(),
      "streamer",
      newAction.name(),
      newAction.price(),
      newAction.game(),
      newAction.payload()
    );
    assertCreatedActions(response, newAction, "streamer");
  }

  private void givenCreatedAction(NewAction newAction, String provider) {
    var createdAction = mock(Action.class);
    when(createdAction.data()).thenReturn(
      new ActionData(
        "id",
        "testuser",
        newAction.category(),
        provider,
        newAction.name(),
        newAction.price(),
        newAction.game(),
        true,
        newAction.payload()
      )
    );
    when(
      repository.create(any(), any(), any(), any(), any(), any(), any())
    ).thenReturn(CompletableFuture.completedFuture(createdAction));
  }

  private void assertCreatedActions(
    HttpResponse<List<AddActionResult>> response,
    NewAction expected,
    String provider
  ) {
    assertEquals(200, response.code());
    var results = response.getBody().orElseThrow();
    assertEquals(1, results.size());
    assertTrue(results.getFirst().success());
    var action = results.getFirst().action();
    assertEquals("id", action.id());
    assertEquals(expected.name(), action.name());
    assertEquals(expected.category(), action.category());
    assertEquals(expected.price(), action.price());
    assertEquals(expected.game(), action.game());
    assertEquals(provider, action.provider());
    assertEquals(expected.payload(), action.payload());
  }

  private NewAction withProvider(NewAction action, @Nullable String provider) {
    return new NewAction(
      action.name(),
      action.category(),
      action.game(),
      action.price(),
      action.payload(),
      action.parameters(),
      provider
    );
  }
}
