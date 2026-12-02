package com.project.handongjudge.community.repository;

import com.project.handongjudge.community.entity.Question;
import com.project.handongjudge.section.entity.Section;
import com.project.handongjudge.section.repository.SectionRepository;
import com.project.handongjudge.user.entity.User;
import com.project.handongjudge.user.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.url=jdbc:h2:mem:testdb;MODE=MySQL;NON_KEYWORDS=YEAR;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect"
})
class QuestionRepositoryPaginationTest {

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private SectionRepository sectionRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    @DisplayName("학생 조회 시 타인 비공개 글을 제외하고 전체 페이지 수와 페이지 크기가 정확히 계산된다")
    void findVisibleBySection_paginatesAndCountsAccurately() {
        User studentA = userRepository.save(User.builder()
                .email("studentA@test.com")
                .name("학생A")
                .build());
        User studentB = userRepository.save(User.builder()
                .email("studentB@test.com")
                .name("학생B")
                .build());

        Section section = sectionRepository.save(Section.builder()
                .sectionNumber(1)
                .year(2026)
                .semester("SPRING")
                .active(true)
                .build());

        // 공개 글 22개 + 학생A 비공개 글 3개 + 학생B 비공개 글 5개 = 총 30개
        // 학생A에게 보여야 하는 글: 22 + 3 = 25개 (20개씩 2페이지)
        for (int i = 1; i <= 22; i++) {
            questionRepository.save(Question.builder()
                    .section(section)
                    .author(studentB)
                    .title("공개 질문 " + i)
                    .content("내용 " + i)
                    .isPublic(true)
                    .isAnonymous(false)
                    .isPinned(i == 1)
                    .status(i <= 10 ? Question.QuestionStatus.RESOLVED : Question.QuestionStatus.PENDING)
                    .authorDisplayName("학생B")
                    .build());
        }
        for (int i = 1; i <= 3; i++) {
            questionRepository.save(Question.builder()
                    .section(section)
                    .author(studentA)
                    .title("내 비공개 질문 " + i)
                    .content("비공개 내용 " + i)
                    .isPublic(false)
                    .isAnonymous(false)
                    .isPinned(false)
                    .status(Question.QuestionStatus.PENDING)
                    .authorDisplayName("학생A")
                    .build());
        }
        for (int i = 1; i <= 5; i++) {
            questionRepository.save(Question.builder()
                    .section(section)
                    .author(studentB)
                    .title("타인 비공개 질문 " + i)
                    .content("타인 비공개 내용 " + i)
                    .isPublic(false)
                    .isAnonymous(false)
                    .isPinned(false)
                    .status(Question.QuestionStatus.PENDING)
                    .authorDisplayName("학생B")
                    .build());
        }

        // QuestionController의 @PageableDefault와 동일한 Pageable
        Pageable page0 = PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "createdAt"));
        Pageable page1 = PageRequest.of(1, 20, Sort.by(Sort.Direction.DESC, "createdAt"));

        Page<Question> studentPage0 = questionRepository.findVisibleBySection(section, studentA.getId(), page0);
        Page<Question> studentPage1 = questionRepository.findVisibleBySection(section, studentA.getId(), page1);

        assertThat(studentPage0.getTotalElements()).isEqualTo(25);
        assertThat(studentPage0.getTotalPages()).isEqualTo(2);
        assertThat(studentPage0.getContent()).hasSize(20);
        assertThat(studentPage0.getContent().get(0).getIsPinned()).isTrue();
        assertThat(studentPage0.getContent())
                .allMatch(q -> Boolean.TRUE.equals(q.getIsPublic()) || q.getAuthor().getId().equals(studentA.getId()));

        assertThat(studentPage1.getTotalElements()).isEqualTo(25);
        assertThat(studentPage1.getTotalPages()).isEqualTo(2);
        assertThat(studentPage1.getContent()).hasSize(5);
        assertThat(studentPage1.getContent())
                .allMatch(q -> Boolean.TRUE.equals(q.getIsPublic()) || q.getAuthor().getId().equals(studentA.getId()));

        // 상태 필터(PENDING): 공개 12개 + 학생A 비공개 3개 = 15개
        Page<Question> pendingPage = questionRepository.findVisibleBySectionAndStatus(
                section, Question.QuestionStatus.PENDING, studentA.getId(), page0);
        assertThat(pendingPage.getTotalElements()).isEqualTo(15);
        assertThat(pendingPage.getTotalPages()).isEqualTo(1);

        // 검색("질문"): 공개 22개 + 학생A 비공개 3개 = 25개 (2페이지)
        Page<Question> searchPage0 = questionRepository.searchVisibleByKeyword(section, studentA.getId(), "질문", page0);
        assertThat(searchPage0.getTotalElements()).isEqualTo(25);
        assertThat(searchPage0.getTotalPages()).isEqualTo(2);
        assertThat(searchPage0.getContent()).hasSize(20);
        assertThat(searchPage0.getContent())
                .noneMatch(q -> q.getTitle().startsWith("타인 비공개"));

        // 교수용 전체 조회: 30개 (2페이지)
        Page<Question> instructorPage0 = questionRepository.findBySectionOrderByIsPinnedDescCreatedAtDesc(section, page0);
        assertThat(instructorPage0.getTotalElements()).isEqualTo(30);
        assertThat(instructorPage0.getTotalPages()).isEqualTo(2);
    }
}
