package yunyu.jxforum.digital.admin.support;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import yunyu.jxforum.common.exception.BizException;

class AdminPermissionCatalogTest {

    @Test
    void catalogContainsKnownPermissionWithChineseName() {
        assertTrue(AdminPermissionCatalog.options().stream()
                .anyMatch(option -> option.key().equals("post:audit")
                        && option.name().equals("审核与处置帖子")));
    }

    @Test
    void catalogKeysAreUnique() {
        long uniqueKeys = AdminPermissionCatalog.options().stream()
                .map(option -> option.key())
                .distinct()
                .count();
        assertEquals(AdminPermissionCatalog.options().size(), uniqueKeys);
    }

    @Test
    void acceptsKnownAssignablePermissions() {
        assertDoesNotThrow(() -> AdminPermissionCatalog.validate(
                List.of("dashboard", "post:audit", "role:list"), false));
    }

    @Test
    void rejectsUnknownAndWildcardForNormalRoles() {
        assertThrows(BizException.class,
                () -> AdminPermissionCatalog.validate(List.of("forum:post:audit"), false));
        assertThrows(BizException.class,
                () -> AdminPermissionCatalog.validate(List.of("*"), false));
    }

    @Test
    void allowsWildcardOnlyForProtectedSuperRoleFlow() {
        assertDoesNotThrow(() -> AdminPermissionCatalog.validate(List.of("*"), true));
    }
}
