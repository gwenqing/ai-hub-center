package com.iflytek.skillhub.domain.enterprise.external;

public enum SyncMode {
    /** 只同步元数据，安装时从来源平台下载 */
    INDEX_ONLY,
    /** 同步元数据 + Skill ZIP 到本地对象存储 */
    MIRROR,
    /** 本平台发布后推送到目标平台 */
    PUSH
}
