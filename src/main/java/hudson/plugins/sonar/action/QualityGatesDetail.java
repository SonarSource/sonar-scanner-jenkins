/*
 * SonarQube Scanner for Jenkins
 * Copyright (C) 2007-2025 SonarSource Sàrl
 * mailto:info AT sonarsource DOT com
 *
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with this program; if not, write to the Free Software Foundation,
 * Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301, USA.
 */
package hudson.plugins.sonar.action;

import hudson.model.Job;
import hudson.plugins.sonar.Messages;
import hudson.plugins.sonar.client.ProjectInformation;
import java.util.List;
import jenkins.model.details.Detail;
import org.kohsuke.accmod.Restricted;
import org.kohsuke.accmod.restrictions.NoExternalUse;

/**
 * Shows the SonarQube analyses of the last completed build in the details of the job page when it analyzed several
 * projects: one entry opening a dialog that lists each project with its quality gate status and dashboard.
 */
public class QualityGatesDetail extends Detail {
  private final List<ProjectInformation> projects;

  QualityGatesDetail(Job<?, ?> job, List<ProjectInformation> projects) {
    super(job);
    this.projects = List.copyOf(projects);
  }

  /**
   * @return the icon of the worst quality gate status
   */
  @Override
  public String getIconClassName() {
    String worst = "symbol-status-blue";
    for (ProjectInformation project : projects) {
      String icon = QualityGateDetail.iconClassName(project);
      if (rank(icon) > rank(worst)) {
        worst = icon;
      }
    }
    return worst;
  }

  private static int rank(String icon) {
    return List.of("symbol-status-blue", "symbol-status-nobuilt", "symbol-status-yellow", "symbol-status-red").indexOf(icon);
  }

  @Override
  public String getDisplayName() {
    return Messages.QualityGatesDetail_DisplayName(projects.size());
  }

  @Restricted(NoExternalUse.class)
  public List<ProjectInformation> getProjects() {
    return projects;
  }

  @Restricted(NoExternalUse.class)
  public String getIconClassName(ProjectInformation project) {
    return QualityGateDetail.iconClassName(project);
  }

  @Restricted(NoExternalUse.class)
  public String getStatusText(ProjectInformation project) {
    return QualityGateDetail.statusText(project);
  }
}
