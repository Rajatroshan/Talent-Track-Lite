package talenttrack.features.user.repository;

import talenttrack.features.user.model.User;
import org.springframework.data.jpa.domain.Specification;

/**
 * Dynamic query filters for User entity.
 * Combine with .and() for multi-filter queries.
 */
public class UserSpecification {

    private UserSpecification() {}

    public static Specification<User> hasName(String name) {
        return (root, query, cb) ->
                name == null ? null : cb.like(cb.lower(root.get("fullName")), "%" + name.toLowerCase() + "%");
    }

    public static Specification<User> hasEmail(String email) {
        return (root, query, cb) ->
                email == null ? null : cb.like(cb.lower(root.get("email")), "%" + email.toLowerCase() + "%");
    }

    public static Specification<User> hasRole(String role) {
        return (root, query, cb) ->
                role == null ? null : cb.like(cb.lower(root.get("role").get("name")), "%" + role.toLowerCase() + "%");
    }

    public static Specification<User> isActive(Boolean active) {
        return (root, query, cb) ->
                active == null ? null : cb.equal(root.get("active"), active);
    }
}
