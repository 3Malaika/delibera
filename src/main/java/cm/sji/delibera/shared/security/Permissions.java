package cm.sji.delibera.shared.security;

/**
 * Permission codes from the analysis §4.1 matrix. They are stored as data
 * (Role/Permission tables), never as free-text roles on a business object.
 */
public final class Permissions {

    private Permissions() {
    }

    public static final String USER_READ = "USER_READ";
    public static final String USER_WRITE = "USER_WRITE";
    public static final String ROLE_READ = "ROLE_READ";
    public static final String ASSIGNMENT_READ = "ASSIGNMENT_READ";
    public static final String ASSIGNMENT_WRITE = "ASSIGNMENT_WRITE";

    public static final String REFERENTIAL_READ = "REFERENTIAL_READ";
    public static final String REFERENTIAL_WRITE = "REFERENTIAL_WRITE";

    public static final String RULE_READ = "RULE_READ";
    public static final String RULE_WRITE = "RULE_WRITE";
    public static final String RULE_SIMULATE = "RULE_SIMULATE";
    public static final String RULE_APPROVE = "RULE_APPROVE";

    public static final String IMPORT_READ = "IMPORT_READ";
    public static final String IMPORT_WRITE = "IMPORT_WRITE";
    public static final String IMPORT_VALIDATE = "IMPORT_VALIDATE";

    public static final String AUDIT_READ = "AUDIT_READ";
    public static final String SESSION_READ = "SESSION_READ";
    public static final String DOCUMENT_READ = "DOCUMENT_READ";
    public static final String SYNC_WRITE = "SYNC_WRITE";
}
