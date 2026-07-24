package com.businessbook.backend.adapter.out.search.document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.*;
import org.springframework.data.elasticsearch.core.geo.GeoPoint;

import java.util.List;

/**
 * Elasticsearch document for Organization.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(indexName = "organizations")
public class OrganizationDocument {

    @Id
    private String id;

    @MultiField(mainField = @Field(type = FieldType.Text, analyzer = "french"), otherFields = {
            @InnerField(suffix = "keyword", type = FieldType.Keyword)
    })
    private String longName;

    @Field(type = FieldType.Text, analyzer = "french")
    private String shortName;

    @Field(type = FieldType.Keyword)
    private String slug;

    @Field(type = FieldType.Text, analyzer = "french")
    private String description;

    @Field(type = FieldType.Text, analyzer = "french")
    private String tagline;

    @Field(type = FieldType.Keyword, index = false)
    private String logoUrl;

    @Field(type = FieldType.Keyword)
    private List<String> categories;

    @Field(type = FieldType.Text, analyzer = "french")
    private String keywords;

    @Field(type = FieldType.Keyword)
    private String city;

    @Field(type = FieldType.Text)
    private String neighborhood;

    @GeoPointField
    private GeoPoint location; // lat, lon

    @Field(type = FieldType.Float)
    private Float rating;

    @Field(type = FieldType.Boolean)
    private Boolean isVerified;

    @Field(type = FieldType.Boolean)
    private Boolean isFeatured;

    @Field(type = FieldType.Nested)
    private List<ServiceDocument> services;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ServiceDocument {
        @Field(type = FieldType.Text)
        private String name;

        @Field(type = FieldType.Float)
        private Double priceMin;
    }
}
