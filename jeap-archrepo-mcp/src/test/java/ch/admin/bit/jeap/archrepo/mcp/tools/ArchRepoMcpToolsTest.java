package ch.admin.bit.jeap.archrepo.mcp.tools;

import ch.admin.bit.jeap.mcp.McpToolException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.transaction.TransactionTimedOutException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ArchRepoMcpToolsTest {

    private final ArchitectureQueries queries = mock(ArchitectureQueries.class);
    private final ArchRepoMcpTools tools = new ArchRepoMcpTools(queries);

    @Test
    void findSystems_passesTheTrimmedFilters_andTheDefaultPage() {
        tools.findSystems(" wvs ", "", null, null, null);

        verify(queries).findSystems(new SystemFilters("wvs", null, null), 0, ArchRepoMcpTools.FIND_SYSTEMS_DEFAULT_LIMIT);
    }

    @Test
    void findSystems_validatesThePageBeforeReadingAnything() {
        assertInvalid(() -> tools.findSystems(null, null, null, -1, null));
        assertInvalid(() -> tools.findSystems(null, null, null, null, ArchRepoMcpTools.FIND_SYSTEMS_MAX_LIMIT + 1));
        verifyNoInteractions(queries);
    }

    @Test
    void getSystem_requiresTheSystem() {
        assertInvalid(() -> tools.getSystem("  "));
        verifyNoInteractions(queries);
    }

    @Test
    void getComponent_requiresTheComponent_andTreatsABlankSystemAsAbsent() {
        assertInvalid(() -> tools.getComponent(null, "wvs"));

        tools.getComponent(" wvs-ui ", " ");

        verify(queries).getComponent("wvs-ui", null);
    }

    @Test
    void aQueryCancelledAtItsTimeout_isReportedAsTimeout() {
        when(queries.getSystem(anyString())).thenThrow(new QueryTimeoutException("cancelled"));
        when(queries.getComponent(anyString(), any())).thenThrow(new TransactionTimedOutException("timed out"));

        assertError(() -> tools.getSystem("wvs"), "TIMEOUT");
        assertError(() -> tools.getComponent("wvs-ui", null), "TIMEOUT");
    }

    @Test
    void anUnavailableDatabase_isReportedAsSourceUnavailable() {
        when(queries.getSystem(anyString())).thenThrow(new DataAccessResourceFailureException("down"));
        when(queries.findSystems(any(), anyLong(), anyInt())).thenThrow(new CannotCreateTransactionException("no connection"));

        assertError(() -> tools.getSystem("wvs"), "SOURCE_UNAVAILABLE");
        assertError(() -> tools.findSystems(null, null, null, null, null), "SOURCE_UNAVAILABLE");
    }

    @Test
    void businessErrorsOfTheQueries_passThrough() {
        when(queries.getSystem(anyString())).thenThrow(new McpToolException(ToolErrorCodes.SYSTEM_NOT_FOUND, "No system"));

        assertError(() -> tools.getSystem("wvs"), "SYSTEM_NOT_FOUND");
    }

    private static void assertInvalid(Runnable call) {
        assertError(call, "INVALID_PARAMETER");
    }

    private static void assertError(Runnable call, String code) {
        assertThatThrownBy(call::run)
                .isInstanceOfSatisfying(McpToolException.class, e -> assertThat(e.getCode()).isEqualTo(code));
    }
}
