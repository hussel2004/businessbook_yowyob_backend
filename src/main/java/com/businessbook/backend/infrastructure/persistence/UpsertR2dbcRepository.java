package com.businessbook.backend.infrastructure.persistence;

import org.springframework.dao.TransientDataAccessResourceException;
import org.springframework.data.r2dbc.convert.R2dbcConverter;
import org.springframework.data.r2dbc.core.R2dbcEntityOperations;
import org.springframework.data.r2dbc.repository.support.SimpleR2dbcRepository;
import org.springframework.data.relational.repository.query.RelationalEntityInformation;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

/**
 * Base commune de tous les dépôts : {@code save} met à jour la ligne si elle existe, l'insère sinon.
 *
 * <p>Le comportement par défaut de Spring Data considère qu'une entité portant déjà un identifiant
 * est existante. Or les services de ce projet génèrent l'UUID avant l'enregistrement : la création
 * échouait donc (« Row with Id … does not exist ») pour toutes les entités sans {@code Persistable},
 * et la modification échouait pour celles qui se déclaraient toujours nouvelles.
 */
public class UpsertR2dbcRepository<T, ID> extends SimpleR2dbcRepository<T, ID> {

    private final RelationalEntityInformation<T, ID> information;
    private final R2dbcEntityOperations operations;

    public UpsertR2dbcRepository(RelationalEntityInformation<T, ID> information,
                                 R2dbcEntityOperations operations, R2dbcConverter converter) {
        super(information, operations, converter);
        this.information = information;
        this.operations = operations;
    }

    @Override
    @Transactional
    public <S extends T> Mono<S> save(S entity) {
        if (information.getId(entity) == null) {
            return operations.insert(entity);
        }
        // update() ne provoque aucune erreur SQL quand la ligne est absente : la transaction reste valide.
        return operations.update(entity)
                .onErrorResume(TransientDataAccessResourceException.class, absente -> operations.insert(entity));
    }
}
