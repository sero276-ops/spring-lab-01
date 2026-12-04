package kz.iitu.springlab.catalog;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The body of POST and PUT /api/books; the constraints are checked by @Valid in the controller. */
public record BookRequest(
        @NotBlank(message = "must not be blank") @Size(max = 200) String title,
        @NotBlank(message = "must not be blank") @Size(max = 120) String author,
        @Min(value = 1450, message = "must be 1450 or later") @Max(value = 2100, message = "must be 2100 or earlier") int year) {
}
