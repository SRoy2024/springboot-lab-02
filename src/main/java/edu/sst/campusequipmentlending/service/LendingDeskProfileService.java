package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.dto.*;
import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class LendingDeskProfileService {
    private final LendingDeskProfileRepository repository;

    public LendingDeskProfileService(LendingDeskProfileRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public LendingDeskProfileResponse create(LendingDeskProfileCreateRequest request) {
        LendingDeskProfile profile = new LendingDeskProfile();
        apply(profile, request.name(), request.description(), request.email(), request.tags());
        return save(profile);
    }

    public List<LendingDeskProfileResponse> findAll() {
        return repository.findAll().stream().map(this::toResponse).toList();
    }

    public LendingDeskProfileResponse findById(Long id) {
        return toResponse(requireProfile(id));
    }

    @Transactional
    public LendingDeskProfileResponse replace(Long id, LendingDeskProfileReplaceRequest request) {
        LendingDeskProfile profile = requireProfile(id);
        apply(profile, request.name(), request.description(), request.email(), request.tags());
        return save(profile);
    }

    @Transactional
    public LendingDeskProfileResponse patch(Long id, LendingDeskProfilePatchRequest request) {
        LendingDeskProfile profile = requireProfile(id);
        if (request.name() != null) profile.setName(request.name().strip());
        if (request.description() != null) profile.setDescription(request.description().strip());
        if (request.email() != null) changeEmail(profile, request.email());
        if (request.tags() != null) profile.setTags(ApiValues.tags(request.tags()));
        return save(profile);
    }

    public List<LendingDeskProfileResponse> searchByTag(String tag) {
        return repository.findDistinctByTag(ApiValues.searchTag(tag)).stream()
                .map(this::toResponse).toList();
    }

    private LendingDeskProfile requireProfile(Long id) {
        return repository.findById(ApiValues.validId(id))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Lending desk profile not found"));
    }

    private void apply(LendingDeskProfile profile, String name, String description,
                       String email, Set<String> tags) {
        profile.setName(name.strip());
        profile.setDescription(description.strip());
        changeEmail(profile, email);
        profile.setTags(ApiValues.tags(tags));
    }

    private void changeEmail(LendingDeskProfile profile, String email) {
        String normalized = ApiValues.email(email);
        repository.findByEmailIgnoreCase(normalized).ifPresent(existing -> {
            if (!existing.getId().equals(profile.getId())) {
                throw duplicateEmail();
            }
        });
        profile.setEmail(normalized);
    }

    private ResponseStatusException duplicateEmail() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "Contact email already exists");
    }

    private LendingDeskProfileResponse save(LendingDeskProfile profile) {
        try {
            LendingDeskProfile saved = repository.save(profile);
            repository.flush();
            return toResponse(saved);
        } catch (DataIntegrityViolationException ex) {
            // The unique column also protects against concurrent duplicate writes.
            String state = "";
            for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
                if (cause instanceof java.sql.SQLException sql) {
                    state = sql.getSQLState();
                    break;
                }
            }
            if ("23505".equals(state)) throw duplicateEmail();
            throw ex;
        }
    }

    private LendingDeskProfileResponse toResponse(LendingDeskProfile profile) {
        return new LendingDeskProfileResponse(profile.getId(), profile.getName(),
                profile.getDescription(), profile.getEmail(), Set.copyOf(profile.getTags()));
    }
}
