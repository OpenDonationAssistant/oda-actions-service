package io.github.opendonationassistant.repository;

import io.github.opendonationassistant.commons.Amount;
import io.micronaut.data.annotation.Id;
import io.micronaut.data.annotation.MappedEntity;
import io.micronaut.data.annotation.MappedProperty;
import io.micronaut.data.model.DataType;
import io.micronaut.serde.annotation.Serdeable;
import java.util.Map;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

@Serdeable
@MappedEntity("action")
public record ActionData(
  @Id String id,
  @NonNull String recipientId,
  @Nullable String category,
  @NonNull String provider,
  @NonNull String name,
  @NonNull Amount amount,
  @Nullable String game,
  Boolean enabled,
  @MappedProperty(type = DataType.JSON) @NonNull Map<String, Object> payload
) {
  public ActionData withEnabled(Boolean enabled) {
    return new ActionData(
      id,
      recipientId,
      category,
      provider,
      name,
      amount,
      game,
      enabled,
      payload
    );
  }

  public ActionData withDetails(
    String name,
    Amount amount,
    @Nullable String category
  ) {
    return new ActionData(
      id,
      recipientId,
      category,
      provider,
      name,
      amount,
      game,
      enabled,
      payload
    );
  }
}
