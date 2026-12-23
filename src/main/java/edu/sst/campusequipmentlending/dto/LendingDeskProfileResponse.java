package edu.sst.campusequipmentlending.dto;

import java.util.Set;

public record LendingDeskProfileResponse(
        Long id,
        String name,
        String description,
        String email,
        Set<String> tags
) {}
