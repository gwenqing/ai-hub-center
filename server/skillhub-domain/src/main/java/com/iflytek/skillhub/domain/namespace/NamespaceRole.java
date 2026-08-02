package com.iflytek.skillhub.domain.namespace;

public enum NamespaceRole {
    OWNER,
    ADMIN,
    MEMBER,
    /** 只读/安装权限，DEPARTMENT/PROJECT namespace 的成员由外部同步写入时可使用此角色。 */
    VIEWER
}
