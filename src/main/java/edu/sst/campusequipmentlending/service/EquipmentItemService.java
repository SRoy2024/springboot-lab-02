package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.dto.*;
import edu.sst.campusequipmentlending.entity.EquipmentItem;
import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import edu.sst.campusequipmentlending.repository.EquipmentItemRepository;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class EquipmentItemService {
    private final EquipmentItemRepository repository;
    private final LendingDeskProfileRepository profileRepository;

    public EquipmentItemService(EquipmentItemRepository repository,
                                LendingDeskProfileRepository profileRepository) {
        this.repository = repository;
        this.profileRepository = profileRepository;
    }

    @Transactional
    public EquipmentItemResponse create(EquipmentItemCreateRequest request) {
        EquipmentItem item = new EquipmentItem();
        apply(item, request.name(), request.description(), request.ownerId(), request.tags());
        return toResponse(repository.save(item));
    }

    public List<EquipmentItemResponse> findAll() {
        return repository.findAll().stream().map(this::toResponse).toList();
    }

    public EquipmentItemResponse findById(Long id) {
        return toResponse(requireItem(id));
    }

    @Transactional
    public EquipmentItemResponse replace(Long id, EquipmentItemReplaceRequest request) {
        EquipmentItem item = requireItem(id);
        apply(item, request.name(), request.description(), request.ownerId(), request.tags());
        return toResponse(repository.save(item));
    }

    @Transactional
    public EquipmentItemResponse patch(Long id, EquipmentItemPatchRequest request) {
        EquipmentItem item = requireItem(id);
        if (request.name() != null) item.setName(request.name().strip());
        if (request.description() != null) item.setDescription(request.description().strip());
        if (request.ownerId() != null) item.setOwner(requireOwner(request.ownerId()));
        if (request.tags() != null) item.setTags(ApiValues.tags(request.tags()));
        return toResponse(repository.save(item));
    }

    public List<EquipmentItemResponse> searchByTag(String tag) {
        return repository.findDistinctByTag(ApiValues.searchTag(tag)).stream()
                .map(this::toResponse).toList();
    }

    public List<EquipmentItemResponse> findByOwnerId(Long ownerId) {
        requireOwner(ownerId);
        return repository.findByOwner_Id(ownerId).stream().map(this::toResponse).toList();
    }

    private EquipmentItem requireItem(Long id) {
        return repository.findById(ApiValues.validId(id))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Equipment item not found"));
    }

    private LendingDeskProfile requireOwner(Long id) {
        return profileRepository.findById(ApiValues.validId(id))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Owning lending desk not found"));
    }

    private void apply(EquipmentItem item, String name, String description, Long ownerId, Set<String> tags) {
        item.setOwner(requireOwner(ownerId));
        item.setName(name.strip());
        item.setDescription(description.strip());
        item.setTags(ApiValues.tags(tags));
    }

    private EquipmentItemResponse toResponse(EquipmentItem item) {
        return new EquipmentItemResponse(item.getId(), item.getName(), item.getDescription(),
                item.getOwner().getId(), Set.copyOf(item.getTags()));
    }
}
