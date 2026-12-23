package edu.sst.campusequipmentlending.dto;

import java.util.Set;
import jakarta.validation.constraints.*;

public record EquipmentItemReplaceRequest(
        @NotBlank @Size(max = 255) String name,
        @NotBlank @Size(max = 2000) String description,
        @NotNull @Positive Long ownerId,
        @NotNull Set<@NotBlank @Size(max = 100) String> tags
) {}
