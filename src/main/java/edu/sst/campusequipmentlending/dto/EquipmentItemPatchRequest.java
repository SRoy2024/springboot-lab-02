package edu.sst.campusequipmentlending.dto;

import java.util.Set;
import jakarta.validation.constraints.*;

public record EquipmentItemPatchRequest(
        @Pattern(regexp = "(?s).*\\S.*") @Size(max = 255) String name,
        @Pattern(regexp = "(?s).*\\S.*") @Size(max = 2000) String description,
        @Positive Long ownerId,
        Set<@NotBlank @Size(max = 100) String> tags
) {}
