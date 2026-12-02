package com.project.handongjudge.notice.service;

import com.project.handongjudge.notice.dto.SystemNoticeRequestDto;
import com.project.handongjudge.notice.dto.SystemNoticeResponseDto;
import com.project.handongjudge.notice.entity.SystemNotice;
import com.project.handongjudge.notice.repository.SystemNoticeRepository;
import com.project.handongjudge.user.entity.User;
import com.project.handongjudge.user.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SystemNoticeServiceTest {

    @Mock
    private SystemNoticeRepository systemNoticeRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private SystemNoticeService systemNoticeService;

    @Test
    @DisplayName("SUPER_ADMIN이 active=false와 priority를 지정해 시스템 공지를 생성할 수 있다")
    void createSystemNotice_respectsActiveAndPriority() {
        User superAdmin = User.builder().id(1L).name("관리자").role(User.Role.SUPER_ADMIN).build();
        when(userRepository.findById(1L)).thenReturn(Optional.of(superAdmin));
        when(systemNoticeRepository.save(any(SystemNotice.class))).thenAnswer(inv -> {
            SystemNotice n = inv.getArgument(0);
            n.setId(100L);
            return n;
        });

        SystemNoticeRequestDto dto = new SystemNoticeRequestDto();
        dto.setTitle("  서버 점검 안내  ");
        dto.setContent("  오늘 밤 11시 점검합니다.  ");
        dto.setPriority(20);
        dto.setActive(false);

        SystemNoticeResponseDto res = systemNoticeService.createSystemNotice(dto, 1L);

        ArgumentCaptor<SystemNotice> captor = ArgumentCaptor.forClass(SystemNotice.class);
        verify(systemNoticeRepository).save(captor.capture());

        assertThat(captor.getValue().getTitle()).isEqualTo("서버 점검 안내");
        assertThat(captor.getValue().getContent()).isEqualTo("오늘 밤 11시 점검합니다.");
        assertThat(captor.getValue().getPriority()).isEqualTo(20);
        assertThat(captor.getValue().getActive()).isFalse();
        assertThat(res.getId()).isEqualTo(100L);
        assertThat(res.getActive()).isFalse();
    }

    @Test
    @DisplayName("제목이나 내용이 비어 있으면 공지 생성이 거절된다")
    void createSystemNotice_rejectsBlankContent() {
        User superAdmin = User.builder().id(1L).name("관리자").role(User.Role.SUPER_ADMIN).build();
        when(userRepository.findById(1L)).thenReturn(Optional.of(superAdmin));

        SystemNoticeRequestDto dto = new SystemNoticeRequestDto();
        dto.setTitle("제목만 있음");
        dto.setContent("   ");

        assertThatThrownBy(() -> systemNoticeService.createSystemNotice(dto, 1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("내용");
    }

    @Test
    @DisplayName("활성화 토글 시 active가 null이면 예외를 던진다")
    void toggleSystemNoticeActive_rejectsNullActive() {
        User superAdmin = User.builder().id(1L).name("관리자").role(User.Role.SUPER_ADMIN).build();
        SystemNotice existing = SystemNotice.builder()
                .id(10L)
                .title("기존 공지")
                .content("기존 내용")
                .active(true)
                .createdBy(superAdmin)
                .build();

        when(systemNoticeRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(userRepository.findById(1L)).thenReturn(Optional.of(superAdmin));

        assertThatThrownBy(() -> systemNoticeService.toggleSystemNoticeActive(10L, null, 1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("active");
    }
}
