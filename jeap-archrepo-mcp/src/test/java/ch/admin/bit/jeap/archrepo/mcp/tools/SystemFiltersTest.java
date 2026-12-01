package ch.admin.bit.jeap.archrepo.mcp.tools;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SystemFiltersTest {

    private final TestLandscape landscape = new TestLandscape();

    @Test
    void withoutFilters_everySystemMatches() {
        SystemFilters none = new SystemFilters(null, null, null);

        assertThat(landscape.model.getSystems()).allMatch(none::matches);
    }

    @Test
    void query_matchesNameAliasOrDescription_ignoringCase() {
        assertThat(new SystemFilters("WV", null, null).matches(landscape.wvs)).as("name").isTrue();
        assertThat(new SystemFilters("neu", null, null).matches(landscape.wvs)).as("alias").isTrue();
        assertThat(new SystemFilters("verkehr", null, null).matches(landscape.wvs)).as("description").isTrue();
        assertThat(new SystemFilters("customs", null, null).matches(landscape.wvs)).isFalse();
    }

    @Test
    void team_matchesTheDefaultOwnerOrTheTeamOfADeployedComponent() {
        assertThat(new SystemFilters(null, "blue", null).matches(landscape.wvs)).as("default owner").isTrue();
        assertThat(new SystemFilters(null, "team red", null).matches(landscape.wvs)).as("component team").isTrue();
        assertThat(new SystemFilters(null, "blue", null).matches(landscape.zoll)).as("no owner at all").isFalse();
    }

    @Test
    void team_ignoresTheTeamOfAnUndeployedComponent() {
        assertThat(new SystemFilters(null, "legacy", null).matches(landscape.wvs)).isFalse();
    }

    @Test
    void componentName_matchesDeployedComponentsOnly() {
        assertThat(new SystemFilters(null, null, "ORDER").matches(landscape.wvs)).isTrue();
        assertThat(new SystemFilters(null, null, "legacy").matches(landscape.wvs)).isFalse();
        assertThat(new SystemFilters(null, null, "order").matches(landscape.xenon)).as("no components").isFalse();
    }

    @Test
    void allGivenFiltersMustMatch() {
        assertThat(new SystemFilters("wvs", "blue", "ui").matches(landscape.wvs)).isTrue();
        assertThat(new SystemFilters("wvs", "blue", "gateway").matches(landscape.wvs)).isFalse();
    }
}
