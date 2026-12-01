package ch.admin.bit.jeap.archrepo.mcp.tools;

import ch.admin.bit.jeap.archrepo.metamodel.Team;

/**
 * A team owning a system or a component, with the ways to reach it.
 *
 * @param name           name of the team, unique in the model
 * @param contactAddress contact address of the team, e.g. an e-mail address
 * @param jiraLink       link to the team's Jira project or board
 * @param confluenceLink link to the team's Confluence space or page
 */
public record TeamInfo(String name, String contactAddress, String jiraLink, String confluenceLink) {

    static TeamInfo of(Team team) {
        return team == null ? null
                : new TeamInfo(team.getName(), team.getContactAddress(), team.getJiraLink(), team.getConfluenceLink());
    }
}
