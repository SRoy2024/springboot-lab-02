package edu.sst.campusequipmentlending.dto;

import java.util.Set;
import jakarta.validation.constraints.*;

public record LendingDeskProfilePatchRequest(
        @Pattern(regexp = "(?s).*\\S.*") @Size(max = 255) String name,
        @Pattern(regexp = "(?s).*\\S.*") @Size(max = 2000) String description,
        @Pattern(regexp = "(?s).*\\S.*") @Email @Size(max = 255) String email,
        Set<@NotBlank @Size(max = 100) String> tags
) {}
