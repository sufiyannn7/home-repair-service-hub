package edu.sst.homerepairservicehub.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import edu.sst.homerepairservicehub.validation.TrimmedSize;
import edu.sst.homerepairservicehub.validation.ValidRepairRequestPatch;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

@ValidRepairRequestPatch
public class RepairRequestPatchRequest {

    @TrimmedSize(min = 2, max = 100, message = "Title must be between 2 and 100 characters after trimming")
    private String title;

    @TrimmedSize(min = 5, max = 1000, message = "Description must be between 5 and 1000 characters after trimming")
    private String description;

    @Size(max = 10, message = "At most 10 tags are allowed")
    private List<
            @NotBlank(message = "Tag must not be blank")
            @TrimmedSize(min = 1, max = 40, message = "Each tag must be between 1 and 40 characters after trimming")
            String> tags;

    @Positive(message = "Owner ID must be a positive number")
    private Long ownerId;

    @JsonIgnore
    private boolean titleSet;
    @JsonIgnore
    private boolean descriptionSet;
    @JsonIgnore
    private boolean tagsSet;
    @JsonIgnore
    private boolean ownerIdSet;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
        this.titleSet = true;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
        this.descriptionSet = true;
    }

    public List<String> getTags() {
        return tags;
    }

    public void setTags(List<String> tags) {
        this.tags = tags;
        this.tagsSet = true;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
        this.ownerIdSet = true;
    }

    public boolean isTitleSet() {
        return titleSet;
    }

    public boolean isDescriptionSet() {
        return descriptionSet;
    }

    public boolean isTagsSet() {
        return tagsSet;
    }

    public boolean isOwnerIdSet() {
        return ownerIdSet;
    }
}
