package edu.sst.campusequipmentlending.dto;

import java.util.Set;

public record EquipmentItemResponse(
        Long id,
        String name,
        String description,
        Long ownerId,
        Set<String> tags
) {}
