package com.example.resumeats.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.web.server.ResponseStatusException;

import com.example.resumeats.Entity.Candidate;
import com.example.resumeats.Entity.JobPosting;
import com.example.resumeats.Entity.MatchResult;
import com.example.resumeats.Entity.Skill;
import com.example.resumeats.dto.MatchResultResponse;
import com.example.resumeats.repository.CandidateRepository;
import com.example.resumeats.repository.JobPostingRepository;
import com.example.resumeats.repository.MatchResultRepository;

class MatchScoringServiceTests {

	private final CandidateRepository candidates = mock(CandidateRepository.class);
	private final JobPostingRepository jobs = mock(JobPostingRepository.class);
	private final MatchResultRepository matches = mock(MatchResultRepository.class);
	private final MatchScoringService service = new MatchScoringService(candidates, jobs, matches);

	private final String code = SecretCodes.create();
	private final Candidate cv = new Candidate();

	@BeforeEach
	void saveACvAndAJob() {
		Skill java = new Skill();
		java.setName("Java");
		cv.setSkills(Set.of(java));
		cv.setCvCodeHash(SecretCodes.hash(code));
		JobPosting job = new JobPosting();
		job.setRequiredSkills(Set.of(java));
		when(candidates.findById(5L)).thenReturn(Optional.of(cv));
		when(jobs.findById(5L)).thenReturn(Optional.of(job));
		when(matches.save(any())).thenAnswer(call -> call.getArgument(0));
	}

	@Test
	void theVisitorWhoUploadedTheCvCanCheckIt() {
		MatchResultResponse match = service.calculateMatch(5L, 5L, code);

		assertThat(match.getMatchScore()).isEqualTo(100);
		assertThat(match.getDeleteCode()).isNotBlank();
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = { "", "guess" })
	void aStrangerCannotCheckIt(String guess) {
		assertThatThrownBy(() -> service.calculateMatch(5L, 5L, guess))
				.isInstanceOf(ResponseStatusException.class).hasMessageContaining("Candidate not found");
		verifyNoInteractions(jobs, matches);
	}

	@Test
	void aCvSavedBeforeCodesExistedCannotBeChecked() {
		cv.setCvCodeHash(null);

		assertThatThrownBy(() -> service.calculateMatch(5L, 5L, code)).hasMessageContaining("Candidate not found");
	}

	private MatchResult checkFor(long jobId) {
		JobPosting job = new JobPosting();
		job.setId(jobId);
		MatchResult check = new MatchResult();
		check.setJobPosting(job);
		return check;
	}

	@Test
	void deletesACvWithItsChecksAndTheJobsNobodyElseUses() {
		List<MatchResult> checks = List.of(checkFor(7), checkFor(8));
		when(matches.findByCandidate_Id(5L)).thenReturn(checks);
		when(matches.countByJobPosting_Id(8L)).thenReturn(1L);

		assertThat(service.deleteCv(5L, code)).isTrue();

		verify(matches).deleteAll(checks);
		verify(candidates).delete(cv);
		verify(jobs).deleteById(7L);
		verify(jobs, never()).deleteById(8L);
	}

	@Test
	void deletesACvWhoseCheckNeverFinished() {
		assertThat(service.deleteCv(5L, code)).isTrue();

		verify(candidates).delete(cv);
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = { "", "guess" })
	void aStrangerCannotDeleteIt(String guess) {
		assertThat(service.deleteCv(5L, guess)).isFalse();
		assertThat(service.deleteCv(6L, code)).isFalse();

		verify(candidates, never()).delete(any());
		verifyNoInteractions(jobs, matches);
	}
}
