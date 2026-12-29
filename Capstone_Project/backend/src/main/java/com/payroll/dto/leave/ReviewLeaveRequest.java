package com.payroll.dto.leave;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ReviewLeaveRequest {

    @NotNull(message = "Approval decision is required")
    private Boolean approve;

    @Size(max = 255, message = "Comment must not exceed 255 characters")
    private String comment;

    public Boolean getApprove() { return approve; }
    public void setApprove(Boolean approve) { this.approve = approve; }
    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
}
