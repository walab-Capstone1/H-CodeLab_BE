package com.project.handongjudge.community.service;

import com.project.handongjudge.assignment.repository.AssignmentRepository;
import com.project.handongjudge.community.dto.QuestionListDto;
import com.project.handongjudge.community.entity.Question;
import com.project.handongjudge.community.repository.QuestionLikeRepository;
import com.project.handongjudge.community.repository.QuestionRepository;
import com.project.handongjudge.community.repository.UserNicknameRepository;
import com.project.handongjudge.problem.repository.ProblemRepository;
import com.project.handongjudge.section.entity.Section;
import com.project.handongjudge.section.repository.SectionRepository;
import com.project.handongjudge.section.service.SectionRoleService;
import com.project.handongjudge.user.entity.User;
import com.project.handongjudge.user.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class QuestionServicePaginationTest {

    @Mock
    private QuestionRepository questionRepository;
    @Mock
    private SectionRepository sectionRepository;
    @Mock
    private SectionRoleService sectionRoleService;
    @Mock
    private AssignmentRepository assignmentRepository;
    @Mock
    private ProblemRepository problemRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private UserNicknameRepository userNicknameRepository;
    @Mock
    private QuestionLikeRepository questionLikeRepository;
    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private QuestionService questionService;

    @Test
    @DisplayName("학생 계정 목록 조회 시 DB 가시성 쿼리를 호출하고 전체 totalPages를 유지한다")
    void getQuestionsBySection_studentPreservesTotalPages() {
        Section section = Section.builder().id(10L).build();
        User student = User.builder().id(1L).name("학생").build();
        Pageable pageable = PageRequest.of(0, 20);

        Question q = Question.builder()
                .id(100L)
                .section(section)
                .author(student)
                .title("질문")
                .content("내용")
                .isPublic(true)
                .isAnonymous(false)
                .isPinned(false)
                .status(Question.QuestionStatus.PENDING)
                .authorDisplayName("학생")
                .build();

        Page<Question> repoPage = new PageImpl<>(List.of(q), pageable, 45);

        when(sectionRepository.findById(10L)).thenReturn(Optional.of(section));
        when(userRepository.findById(1L)).thenReturn(Optional.of(student));
        when(sectionRoleService.isManager(1L, 10L)).thenReturn(false);
        when(questionRepository.findVisibleBySection(section, 1L, pageable)).thenReturn(repoPage);

        Page<QuestionListDto> result = questionService.getQuestionsBySection(10L, null, 1L, pageable);

        assertThat(result.getTotalElements()).isEqualTo(45);
        assertThat(result.getTotalPages()).isEqualTo(3);
        verify(questionRepository).findVisibleBySection(section, 1L, pageable);
        verify(questionRepository, never()).findBySectionOrderByIsPinnedDescCreatedAtDesc(any(), any());
    }

    @Test
    @DisplayName("학생 계정 검색 시 DB 가시성 검색 쿼리를 호출하고 전체 totalPages를 유지한다")
    void searchQuestions_studentPreservesTotalPages() {
        Section section = Section.builder().id(10L).build();
        User student = User.builder().id(1L).name("학생").build();
        Pageable pageable = PageRequest.of(0, 20);

        Question q = Question.builder()
                .id(101L)
                .section(section)
                .author(student)
                .title("검색 질문")
                .content("내용")
                .isPublic(false)
                .isAnonymous(false)
                .isPinned(false)
                .status(Question.QuestionStatus.PENDING)
                .authorDisplayName("학생")
                .build();

        Page<Question> repoPage = new PageImpl<>(List.of(q), pageable, 25);

        when(sectionRepository.findById(10L)).thenReturn(Optional.of(section));
        when(userRepository.findById(1L)).thenReturn(Optional.of(student));
        when(sectionRoleService.isManager(1L, 10L)).thenReturn(false);
        when(questionRepository.searchVisibleByKeyword(section, 1L, "검색", pageable)).thenReturn(repoPage);

        Page<QuestionListDto> result = questionService.searchQuestions(10L, "검색", 1L, pageable);

        assertThat(result.getTotalElements()).isEqualTo(25);
        assertThat(result.getTotalPages()).isEqualTo(2);
        verify(questionRepository).searchVisibleByKeyword(section, 1L, "검색", pageable);
        verify(questionRepository, never()).searchByKeyword(any(), any(), any());
    }
}
