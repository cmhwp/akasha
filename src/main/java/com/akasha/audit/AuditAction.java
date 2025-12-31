package com.akasha.audit;

public final class AuditAction {

    private AuditAction() {}

    public static final String TEAM_INVITE_MEMBER = "TEAM_INVITE_MEMBER";
    public static final String TEAM_REMOVE_MEMBER = "TEAM_REMOVE_MEMBER";
    public static final String TEAM_UPDATE_MEMBER_ROLE = "TEAM_UPDATE_MEMBER_ROLE";

    public static final String DOC_DELETE = "DOC_DELETE";
    public static final String DOC_RESTORE = "DOC_RESTORE";
    public static final String DOC_PURGE = "DOC_PURGE";
    public static final String DOC_PUBLISH = "DOC_PUBLISH";

    public static final String DOC_PERMISSION_ADD = "DOC_PERMISSION_ADD";
    public static final String DOC_PERMISSION_UPDATE = "DOC_PERMISSION_UPDATE";
    public static final String DOC_PERMISSION_REMOVE = "DOC_PERMISSION_REMOVE";
}

