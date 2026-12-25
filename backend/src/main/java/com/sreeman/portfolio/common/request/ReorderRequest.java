package com.sreeman.portfolio.common.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Full ordered list of ids; position in the list becomes display_order. */
public record ReorderRequest(@NotEmpty @Size(max = 500) List<@NotNull Long> ids) {
}
