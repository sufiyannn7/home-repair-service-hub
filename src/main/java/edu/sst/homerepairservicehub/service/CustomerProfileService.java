package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.CustomerProfileCreateRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfilePageResponse;
import edu.sst.homerepairservicehub.dto.CustomerProfilePatchRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileReplaceRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileResponse;
import edu.sst.homerepairservicehub.exception.CustomerProfileNotFoundException;
import edu.sst.homerepairservicehub.exception.DuplicateCustomerProfileEmailException;
import edu.sst.homerepairservicehub.exception.InvalidRequestException;
import edu.sst.homerepairservicehub.model.CustomerProfile;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class CustomerProfileService {

    private final CustomerProfileRepository customerProfileRepository;

    public CustomerProfileService(CustomerProfileRepository customerProfileRepository) {
        this.customerProfileRepository = customerProfileRepository;
    }

    @Transactional
    public CustomerProfileResponse create(CustomerProfileCreateRequest request) {
        if (request == null) {
            throw new InvalidRequestException("Request body must not be null");
        }

        String trimmedEmail = request.getEmail().trim();
        ensureEmailAvailable(trimmedEmail, null);

        CustomerProfile profile = new CustomerProfile(
                request.getName().trim(),
                trimmedEmail,
                request.getServiceArea().trim(),
                cleanTags(request.getTags())
        );

        CustomerProfile saved = saveHandlingDuplicate(profile);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public CustomerProfilePageResponse findAll(int page, int size) {
        Pageable pageable = buildPageable(page, size);
        Page<CustomerProfile> result = customerProfileRepository.findAll(pageable);
        return toPageResponse(result);
    }

    @Transactional(readOnly = true)
    public CustomerProfileResponse findById(Long id) {
        validatePositiveId(id, "id");
        CustomerProfile profile = customerProfileRepository.findById(id)
                .orElseThrow(() -> new CustomerProfileNotFoundException(id));
        return toResponse(profile);
    }

    @Transactional
    public CustomerProfileResponse replace(Long id, CustomerProfileReplaceRequest request) {
        validatePositiveId(id, "id");
        if (request == null) {
            throw new InvalidRequestException("Request body must not be null");
        }

        CustomerProfile profile = customerProfileRepository.findById(id)
                .orElseThrow(() -> new CustomerProfileNotFoundException(id));

        String trimmedEmail = request.getEmail().trim();
        ensureEmailAvailable(trimmedEmail, id);

        profile.setName(request.getName().trim());
        profile.setEmail(trimmedEmail);
        profile.setServiceArea(request.getServiceArea().trim());
        profile.setTags(cleanTags(request.getTags()));

        CustomerProfile saved = saveHandlingDuplicate(profile);
        return toResponse(saved);
    }

    @Transactional
    public CustomerProfileResponse patch(Long id, CustomerProfilePatchRequest request) {
        validatePositiveId(id, "id");
        if (request == null) {
            throw new InvalidRequestException("Request body must not be null");
        }

        CustomerProfile profile = customerProfileRepository.findById(id)
                .orElseThrow(() -> new CustomerProfileNotFoundException(id));

        if (request.isNameSet()) {
            profile.setName(request.getName().trim());
        }
        if (request.isEmailSet()) {
            String trimmedEmail = request.getEmail().trim();
            ensureEmailAvailable(trimmedEmail, id);
            profile.setEmail(trimmedEmail);
        }
        if (request.isServiceAreaSet()) {
            profile.setServiceArea(request.getServiceArea().trim());
        }
        if (request.isTagsSet()) {
            profile.setTags(cleanTags(request.getTags()));
        }

        CustomerProfile saved = saveHandlingDuplicate(profile);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public CustomerProfilePageResponse searchByTag(String tag, int page, int size) {
        if (tag == null || tag.isBlank() || tag.trim().length() > 40) {
            throw new InvalidRequestException("Tag must be nonblank and between 1 and 40 characters after trimming");
        }
        Pageable pageable = buildPageable(page, size);
        Page<CustomerProfile> result = customerProfileRepository.findDistinctByTag(tag.trim(), pageable);
        return toPageResponse(result);
    }

    private void ensureEmailAvailable(String email, Long currentProfileId) {
        customerProfileRepository.findByEmailIgnoreCase(email).ifPresent(existing -> {
            if (currentProfileId == null || !existing.getId().equals(currentProfileId)) {
                throw new DuplicateCustomerProfileEmailException(email);
            }
        });
    }

    private CustomerProfile saveHandlingDuplicate(CustomerProfile profile) {
        try {
            return customerProfileRepository.saveAndFlush(profile);
        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateCustomerProfileEmailException(profile.getEmail());
        }
    }

    private List<String> cleanTags(List<String> tags) {
        if (tags == null) {
            throw new InvalidRequestException("Tags must not be null");
        }
        List<String> cleaned = new ArrayList<>(tags.size());
        for (String tag : tags) {
            if (tag == null || tag.isBlank() || tag.trim().length() > 40) {
                throw new InvalidRequestException("Each tag must be nonblank and between 1 and 40 characters");
            }
            cleaned.add(tag.trim());
        }
        return cleaned;
    }

    private Pageable buildPageable(int page, int size) {
        if (page < 0) {
            throw new InvalidRequestException("Page index must be 0 or greater");
        }
        if (size < 1 || size > 100) {
            throw new InvalidRequestException("Page size must be between 1 and 100");
        }
        return PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));
    }

    private void validatePositiveId(Long id, String fieldName) {
        if (id == null || id <= 0) {
            throw new InvalidRequestException(fieldName + " must be a positive number");
        }
    }

    private CustomerProfileResponse toResponse(CustomerProfile profile) {
        return new CustomerProfileResponse(
                profile.getId(),
                profile.getName(),
                profile.getEmail(),
                profile.getServiceArea(),
                List.copyOf(profile.getTags())
        );
    }

    private CustomerProfilePageResponse toPageResponse(Page<CustomerProfile> pageResult) {
        List<CustomerProfileResponse> content = pageResult.getContent()
                .stream()
                .map(this::toResponse)
                .toList();
        boolean noMatches = pageResult.getTotalElements() == 0;
        return new CustomerProfilePageResponse(
                content,
                pageResult.getNumber(),
                pageResult.getSize(),
                pageResult.getTotalElements(),
                pageResult.getTotalPages(),
                noMatches || pageResult.isFirst(),
                noMatches || pageResult.isLast()
        );
    }
}
