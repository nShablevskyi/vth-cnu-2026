package ua.cdu.edu.fotius.fspm.valorant.analytics.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ua.cdu.edu.fotius.fspm.valorant.analytics.application.port.RatingPort;
import ua.cdu.edu.fotius.fspm.valorant.analytics.application.port.RosterPort;
import ua.cdu.edu.fotius.fspm.valorant.analytics.domain.exception.DomainException;
import ua.cdu.edu.fotius.fspm.valorant.analytics.domain.model.Match;
import ua.cdu.edu.fotius.fspm.valorant.analytics.domain.model.PlayerPerformance;
import ua.cdu.edu.fotius.fspm.valorant.analytics.domain.model.RatingChange;
import ua.cdu.edu.fotius.fspm.valorant.analytics.domain.repository.MatchRepository;

/**
 * Unit-тести оркестрації: порти замінені моками, тому перевіряємо саму логіку use case
 * (порядок кроків і компенсацію) без HTTP та PostgreSQL — головна перевага Hexagonal.
 */
class MatchApplicationServiceTest {

    private static final String TOKEN = "Bearer t";

    private MatchRepository repository;
    private RosterPort rosterPort;
    private RatingPort ratingPort;
    private MatchApplicationService service;

    private final SubmitMatchCommand cmd = new SubmitMatchCommand("r-101", "Ascent", true, 5,
        new PlayerPerformance("p-001", 22, 12, 5, 310, false));

    @BeforeEach
    void setUp() {
        repository = mock(MatchRepository.class);
        rosterPort = mock(RosterPort.class);
        ratingPort = mock(RatingPort.class);
        service = new MatchApplicationService(repository, rosterPort, ratingPort);
        when(ratingPort.calculate(any(), anyInt(), any())).thenReturn(new RatingChange(25, "PROMOTED"));
    }

    @Test
    @DisplayName("GIVEN LOCKED roster WHEN submit THEN archive then save, in that order")
    void happyPath() {
        when(rosterPort.getStatus("r-101", TOKEN)).thenReturn("LOCKED");

        Match match = service.submitMatch(cmd, TOKEN);

        assertEquals(25, match.getRatingChange().deltaRR());
        var order = inOrder(rosterPort, repository);
        order.verify(rosterPort).archive("r-101", TOKEN);
        order.verify(repository).save(match);
    }

    @Test
    @DisplayName("GIVEN ARCHIVED roster WHEN submit THEN CONFLICT and nothing saved")
    void archivedRosterConflict() {
        when(rosterPort.getStatus("r-101", TOKEN)).thenReturn("ARCHIVED");

        var ex = assertThrows(DomainException.class, () -> service.submitMatch(cmd, TOKEN));

        assertTrue(ex.getCode().startsWith("CONFLICT"));
        verifyNoInteractions(ratingPort, repository);
    }

    @Test
    @DisplayName("GIVEN DRAFT roster WHEN submit THEN ROSTER_NOT_LOCKED")
    void draftRosterRejected() {
        when(rosterPort.getStatus("r-101", TOKEN)).thenReturn("DRAFT");

        var ex = assertThrows(DomainException.class, () -> service.submitMatch(cmd, TOKEN));

        assertEquals("ROSTER_NOT_LOCKED", ex.getCode());
        verify(rosterPort, never()).archive(any(), any());
    }

    @Test
    @DisplayName("GIVEN DB failure WHEN submit THEN roster unarchived (compensation) and PERSISTENCE error")
    void persistenceFailureCompensates() {
        when(rosterPort.getStatus("r-101", TOKEN)).thenReturn("LOCKED");
        doThrow(new RuntimeException("db down")).when(repository).save(any());

        var ex = assertThrows(DomainException.class, () -> service.submitMatch(cmd, TOKEN));

        assertEquals("PERSISTENCE_FAILED", ex.getCode());
        verify(rosterPort).unarchive("r-101", TOKEN);
    }
}
