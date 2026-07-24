package com.businessbook.backend.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * Request DTO for replying to an inquiry.
 */
@Data
public class ReplyInquiryRequest {

    @NotBlank(message = "Reply message is required")
    private String replyMessage;
}
