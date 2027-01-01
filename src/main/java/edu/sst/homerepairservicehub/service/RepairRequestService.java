package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.RepairRequestCreateRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestPageResponse;
import edu.sst.homerepairservicehub.dto.RepairRequestPatchRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestReplaceRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestResponse;
import edu.sst.homerepairservicehub.exception.CustomerProfileNotFoundException;
import edu.sst.homerepairservicehub.exception.InvalidRequestException;
import edu.sst.homerepairservicehub.exception.RepairRequestNotFoundException;
import edu.sst.homerepairservicehub.model.CustomerProfile;
import edu.sst.homerepairservicehub.model.RepairRequest;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import edu.sst.homerepairservicehub.repository.RepairRequestRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class RepairRequestService {

    private final RepairRequestRepository repairRequestRepository;
    private final CustomerProfileRepository customerProfileRepository;

    public RepairRequestService(
            RepairRequestRepository repairRequestRepository,
            CustomerProfileRepository customerProfileRepository) {
        this.repairRequestRepository = repairRequestRepository;
        this.customerProfileRepository = customerProfileRepository;
    }

    @Transactional
    public RepairRequestResponse create(RepairRequestCreateRequest request) {
        if (request == null) {
            throw new InvalidRequestException("Request body must not be null");
        }
        validatePositiveId(request.getOwnerId(), "ownerId");

        CustomerProfile owner = customerProfileRepository.findById(request.getOwnerId())
                .orElseThrow(() -> new CustomerProfileNotFoundException(request.getOwnerId()));

        RepairRequest listing = new RepairRequest(
                request.getTitle().trim(),
                request.getDescription().trim(),
                cleanTags(request.getTags()),
                owner
        );

        return toResponse(repairRequestRepository.save(listing));
    }

    @Transactional(readOnly = true)
    public RepairRequestPageResponse findAll(int page, int size) {
        Pageable pageable = buildPageable(page, size);
        Page<RepairRequest> result = repairRequestRepository.findAll(pageable);
        return toPageResponse(result);
    }

    @Transactional(readOnly = true)
    public RepairRequestResponse findById(Long id) {
        validatePositiveId(id, "id");
        RepairRequest listing = repairRequestRepository.findById(id)
                .orElseThrow(() -> new RepairRequestNotFoundException(id));
        return toResponse(listing);
    }

    @Transactional
    public RepairRequestResponse replace(Long id, RepairRequestReplaceRequest request) {
        validatePositiveId(id, "id");
        if (request == null) {
            throw new InvalidRequestException("Request body must not be null");
        }
        validatePositiveId(request.getOwnerId(), "ownerId");

        RepairRequest listing = repairRequestRepository.findById(id)
                .orElseThrow(() -> new RepairRequestNotFoundException(id));

        CustomerProfile owner = customerProfileRepository.findById(request.getOwnerId())
                .orElseThrow(() -> new CustomerProfileNotFoundException(request.getOwnerId()));

        listing.setTitle(request.getTitle().trim());
        listing.setDescription(request.getDescription().trim());
        listing.setTags(cleanTags(request.getTags()));
        listing.setOwner(owner);

        return toResponse(repairRequestRepository.save(listing));
    }

    @Transactional
    public RepairRequestResponse patch(Long id, RepairRequestPatchRequest request) {
        validatePositiveId(id, "id");
        if (request == null) {
            throw new InvalidRequestException("Request body must not be null");
        }

        RepairRequest listing = repairRequestRepository.findById(id)
                .orElseThrow(() -> new RepairRequestNotFoundException(id));

        if (request.isTitleSet()) {
            listing.setTitle(request.getTitle().trim());
        }
        if (request.isDescriptionSet()) {
            listing.setDescription(request.getDescription().trim());
        }
        if (request.isTagsSet()) {
            listing.setTags(cleanTags(request.getTags()));
        }
        if (request.isOwnerIdSet()) {
            validatePositiveId(request.getOwnerId(), "ownerId");
            CustomerProfile owner = customerProfileRepository.findById(request.getOwnerId())
                    .orElseThrow(() -> new CustomerProfileNotFoundException(request.getOwnerId()));
            listing.setOwner(owner);
        }

        return toResponse(repairRequestRepository.save(listing));
    }

    @Transactional(readOnly = true)
    public RepairRequestPageResponse searchByTag(String tag, int page, int size) {
        if (tag == null || tag.isBlank() || tag.trim().length() > 40) {
            throw new InvalidRequestException("Tag must be nonblank and between 1 and 40 characters after trimming");
        }
        Pageable pageable = buildPageable(page, size);
        Page<RepairRequest> result = repairRequestRepository.findDistinctByTag(tag.trim(), pageable);
        return toPageResponse(result);
    }

    @Transactional(readOnly = true)
    public RepairRequestPageResponse findByOwnerId(Long ownerId, int page, int size) {
        validatePositiveId(ownerId, "ownerId");
        Pageable pageable = buildPageable(page, size);

        if (!customerProfileRepository.existsById(ownerId)) {
            throw new CustomerProfileNotFoundException(ownerId);
        }

        Page<RepairRequest> result = repairRequestRepository.findByOwner_Id(ownerId, pageable);
        return toPageResponse(result);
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

    private RepairRequestResponse toResponse(RepairRequest listing) {
        return new RepairRequestResponse(
                listing.getId(),
                listing.getTitle(),
                listing.getDescription(),
                List.copyOf(listing.getTags()),
                listing.getOwner().getId()
        );
    }

    private RepairRequestPageResponse toPageResponse(Page<RepairRequest> pageResult) {
        List<RepairRequestResponse> content = pageResult.getContent()
                .stream()
                .map(this::toResponse)
                .toList();
        boolean noMatches = pageResult.getTotalElements() == 0;
        return new RepairRequestPageResponse(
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
