package com.businessbook.backend.adapter.out.persistence.favorite;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.domain.Persistable;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("favorite")
public class FavoriteEntity implements Persistable<UUID> {
    @Id
    private UUID id;
    private UUID actorId;
    private String favoritableType;
    private UUID favoritableId;
    private String notes;
    @CreatedDate
    private Instant createdAt;

    @Transient
    @Builder.Default
    private boolean newFavorite = false;

    @Override
    public boolean isNew() {
        return newFavorite || id == null;
    }
}
