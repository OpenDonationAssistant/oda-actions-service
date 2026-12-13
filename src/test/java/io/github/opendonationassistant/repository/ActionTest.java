package io.github.opendonationassistant.repository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import io.github.opendonationassistant.commons.Amount;
import io.github.opendonationassistant.events.config.ConfigCommand;
import io.github.opendonationassistant.events.config.ConfigCommandSender;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

public class ActionTest {

  ActionDataRepository repository = mock(ActionDataRepository.class);
  ConfigCommandSender sender = mock(ConfigCommandSender.class);

  @Test
  public void testUpdatePersistsDetailsAndSendsUpsertAction() {
    var original = new ActionData(
      "id",
      "recipient",
      "category",
      "streamer",
      "name",
      new Amount(100, 0, "RUB"),
      "game",
      true,
      Map.of("key", "value")
    );
    var price = new Amount(250, 50, "RUB");
    var action = new Action(original, repository, sender);
    when(sender.send(any(ConfigCommand.UpsertAction.class))).thenReturn(
      CompletableFuture.completedFuture(null)
    );

    var updated = action.update("new-name", price, "new-category").join();

    assertSame(action, updated);
    var persisted = ArgumentCaptor.forClass(ActionData.class);
    verify(repository).update(persisted.capture());
    var data = persisted.getValue();
    assertEquals("new-name", data.name());
    assertEquals(price, data.amount());
    assertEquals("new-category", data.category());
    assertEquals("id", data.id());
    assertEquals("recipient", data.recipientId());
    assertEquals("streamer", data.provider());
    assertEquals("game", data.game());
    assertTrue(data.enabled());
    assertEquals(original.payload(), data.payload());
    assertEquals(data, action.data());

    var sent = ArgumentCaptor.forClass(ConfigCommand.UpsertAction.class);
    verify(sender).send(sent.capture());
    var command = sent.getValue();
    assertEquals("recipient", command.recipientId());
    assertEquals("id", command.id());
    assertEquals("new-name", command.name());
    assertEquals(price, command.price());
    assertEquals("new-category", command.category());
    assertEquals("game", command.game());
    assertEquals(original.payload(), command.payload());
  }
}
