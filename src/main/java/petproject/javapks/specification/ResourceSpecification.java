package petproject.javapks.specification;

import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import petproject.javapks.dto.request.resource.ResourceFilterRequest;
import petproject.javapks.model.Resource;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ResourceSpecification {

    public static Specification<Resource> withFilters(ResourceFilterRequest filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (filter == null) {
                return cb.conjunction();
            }

            if (filter.title() != null && !filter.title().isBlank()) {
                predicates.add(cb.like(
                        cb.lower(root.get("title")),
                        "%" + filter.title().toLowerCase() + "%"));
            }

            if (filter.description() != null && !filter.description().isBlank()) {
                predicates.add(cb.like(
                        cb.lower(root.get("description")),
                        "%" + filter.description().toLowerCase() + "%"));
            }

            if (filter.createdAt() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), filter.createdAt()));
            }

            if (filter.updatedAt() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("updatedAt"), filter.updatedAt()));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    /**
     * Keyset-курсор для DESC-пагинации (createdAt DESC, uuid ASC как тайбрейкер):
     * строки, идущие в порядке чтения строго после строки-курсора:
     * {@code createdAt < afterCreatedAt OR (createdAt = afterCreatedAt AND uuid > afterUuid)}.
     * В отличие от OFFSET не смещается при вставке/удалении строк между запросами страниц.
     */
    public static Specification<Resource> afterCursor(LocalDateTime afterCreatedAt, UUID afterUuid) {
        return (root, query, cb) -> cb.or(
                cb.lessThan(root.get("createdAt"), afterCreatedAt),
                cb.and(
                        cb.equal(root.get("createdAt"), afterCreatedAt),
                        cb.greaterThan(root.get("uuid"), afterUuid)
                )
        );
    }
}
