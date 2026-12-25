package com.businessbook.backend.adapter.in.web.dto.kernel;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/** Un compte ouvert par une adresse ; les noms de ses entreprises aident à le reconnaître s'il y en a plusieurs. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record KernelContext(String contextId, List<Organization> organizations) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Organization(String displayName) {
    }
}
