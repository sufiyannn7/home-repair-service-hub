package edu.sst.homerepairservicehub.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import edu.sst.homerepairservicehub.validation.TrimmedSize;
import edu.sst.homerepairservicehub.validation.ValidCustomerProfilePatch;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

@ValidCustomerProfilePatch
public class CustomerProfilePatchRequest {

    @TrimmedSize(min = 2, max = 100, message = "Name must be between 2 and 100 characters after trimming")
    private String name;

    @Email(message = "Email must be valid")
    @Size(max = 254, message = "Email must be at most 254 characters")
    private String email;

    @TrimmedSize(min = 5, max = 1000, message = "Service area description must be between 5 and 1000 characters after trimming")
    private String serviceArea;

    @Size(max = 10, message = "At most 10 tags are allowed")
    private List<
            @NotBlank(message = "Tag must not be blank")
            @TrimmedSize(min = 1, max = 40, message = "Each tag must be between 1 and 40 characters after trimming")
            String> tags;

    @JsonIgnore
    private boolean nameSet;
    @JsonIgnore
    private boolean emailSet;
    @JsonIgnore
    private boolean serviceAreaSet;
    @JsonIgnore
    private boolean tagsSet;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
        this.nameSet = true;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
        this.emailSet = true;
    }

    public String getServiceArea() {
        return serviceArea;
    }

    public void setServiceArea(String serviceArea) {
        this.serviceArea = serviceArea;
        this.serviceAreaSet = true;
    }

    public List<String> getTags() {
        return tags;
    }

    public void setTags(List<String> tags) {
        this.tags = tags;
        this.tagsSet = true;
    }

    public boolean isNameSet() {
        return nameSet;
    }

    public boolean isEmailSet() {
        return emailSet;
    }

    public boolean isServiceAreaSet() {
        return serviceAreaSet;
    }

    public boolean isTagsSet() {
        return tagsSet;
    }
}
