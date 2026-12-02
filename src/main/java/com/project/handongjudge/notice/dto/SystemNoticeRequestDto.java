package com.project.handongjudge.notice.dto;

import lombok.Data;

@Data
public class SystemNoticeRequestDto {
    private String title;
    private String content;
    private Integer priority; // 우선순위 (선택사항, 기본값 0)
    private Boolean active;   // 활성화 여부 (선택사항, 생성 시 기본값 true)
}

