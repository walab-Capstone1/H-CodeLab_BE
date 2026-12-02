package com.project.handongjudge.notice.controller;

import com.project.handongjudge.notice.dto.SystemNoticeRequestDto;
import com.project.handongjudge.notice.dto.SystemNoticeResponseDto;
import com.project.handongjudge.notice.service.SystemNoticeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/system-notices")
@RequiredArgsConstructor
@Slf4j
public class SystemNoticeController {

    private final SystemNoticeService systemNoticeService;

    /**
     * 시스템 전체 공지사항 생성 (SUPER_ADMIN만)
     */
    @PostMapping
    public ResponseEntity<SystemNoticeResponseDto> createSystemNotice(
            @RequestBody SystemNoticeRequestDto requestDto,
            Authentication authentication) {
        Long userId = extractUserId(authentication);
        SystemNoticeResponseDto response = systemNoticeService.createSystemNotice(requestDto, userId);
        return ResponseEntity.ok(response);
    }

    /**
     * 활성화된 시스템 전체 공지사항 목록 조회 (모든 사용자)
     */
    @GetMapping("/active")
    public ResponseEntity<List<SystemNoticeResponseDto>> getActiveSystemNotices() {
        List<SystemNoticeResponseDto> notices = systemNoticeService.getActiveSystemNotices();
        return ResponseEntity.ok(notices);
    }

    /**
     * 모든 시스템 전체 공지사항 목록 조회 (SUPER_ADMIN만)
     */
    @GetMapping
    public ResponseEntity<List<SystemNoticeResponseDto>> getAllSystemNotices(
            Authentication authentication) {
        Long userId = extractUserId(authentication);
        List<SystemNoticeResponseDto> notices = systemNoticeService.getAllSystemNotices(userId);
        return ResponseEntity.ok(notices);
    }

    /**
     * 시스템 전체 공지사항 수정 (SUPER_ADMIN만)
     */
    @PutMapping("/{noticeId}")
    public ResponseEntity<SystemNoticeResponseDto> updateSystemNotice(
            @PathVariable Long noticeId,
            @RequestBody SystemNoticeRequestDto requestDto,
            Authentication authentication) {
        Long userId = extractUserId(authentication);
        SystemNoticeResponseDto response = systemNoticeService.updateSystemNotice(noticeId, requestDto, userId);
        return ResponseEntity.ok(response);
    }

    /**
     * 시스템 전체 공지사항 삭제 (SUPER_ADMIN만)
     */
    @DeleteMapping("/{noticeId}")
    public ResponseEntity<Void> deleteSystemNotice(
            @PathVariable Long noticeId,
            Authentication authentication) {
        Long userId = extractUserId(authentication);
        systemNoticeService.deleteSystemNotice(noticeId, userId);
        return ResponseEntity.ok().build();
    }

    /**
     * 시스템 전체 공지사항 활성화/비활성화 (SUPER_ADMIN만)
     */
    @PatchMapping("/{noticeId}/active")
    public ResponseEntity<SystemNoticeResponseDto> toggleSystemNoticeActive(
            @PathVariable Long noticeId,
            @RequestBody Map<String, Boolean> request,
            Authentication authentication) {
        Long userId = extractUserId(authentication);
        Boolean active = request != null ? request.get("active") : null;
        SystemNoticeResponseDto response = systemNoticeService.toggleSystemNoticeActive(noticeId, active, userId);
        return ResponseEntity.ok(response);
    }

    private Long extractUserId(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new InsufficientAuthenticationException("인증 정보가 없습니다");
        }
        String principal = authentication.getName();
        if (principal == null || principal.isBlank() || "anonymousUser".equals(principal)) {
            throw new InsufficientAuthenticationException("인증 정보가 없습니다");
        }
        try {
            return Long.parseLong(principal);
        } catch (NumberFormatException e) {
            throw new InsufficientAuthenticationException("유효하지 않은 인증 정보입니다");
        }
    }
}

