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

import edu.umd.cs.findbugs.annotations.CheckForNull;
import edu.umd.cs.findbugs.annotations.NonNull;
import hudson.Extension;
import hudson.model.Job;
import hudson.plugins.sonar.Messages;
import hudson.plugins.sonar.client.ProjectInformation;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import jenkins.model.details.Detail;
import jenkins.model.details.DetailFactory;

/**
 * Shows the SonarQube analysis of the last completed build in the details of the job page: a link to the SonarQube
 * dashboard named with the quality gate status. When the build analyzed several projects, see
 * {@link QualityGatesDetail}.
 */
public class QualityGateDetail extends Detail {
  private final ProjectInformation project;

  QualityGateDetail(Job<?, ?> job, ProjectInformation project) {
    super(job);
    this.project = project;
  }

  @Override
  public String getIconClassName() {
    return iconClassName(project);
  }

  @Override
  public String getDisplayName() {
    if (project.getStatus() == null) {
      return Messages.SonarAction_Sonar();
    }
    return Messages.QualityGateDetail_DisplayName(statusText(project));
  }

  @Override
  public String getLink() {
    return project.getUrl();
  }

  static String iconClassName(ProjectInformation project) {
    String status = project.getStatus();
    if (status == null) {
      return "symbol-status-nobuilt";
    }
    switch (status.toUpperCase(Locale.US)) {
      case "OK":
        return "symbol-status-blue";
      case "WARN":
        return "symbol-status-yellow";
      case "ERROR":
        return "symbol-status-red";
      default:
        return "symbol-status-nobuilt";
    }
  }

  /**
   * @return the quality gate status, with the server-side processing status unless it succeeded
   */
  static String statusText(ProjectInformation project) {
    String ceStatus = project.getCeStatus();
    if (ceStatus != null && !"success".equals(ceStatus)) {
      return Messages.QualityGateDetail_StatusWithProcessing(project.getBadgeStatus(), ceStatus);
    }
    return project.getBadgeStatus();
  }

  @Extension
  public static final class FactoryImpl extends DetailFactory<Job> {
    @Override
    public Class<Job> type() {
      return Job.class;
    }

    @NonNull
    @Override
    public List<? extends Detail> createFor(@NonNull Job target) {
      List<ProjectInformation> projects = projectsOf(target);
      if (projects.isEmpty()) {
        return List.of();
      }
      if (projects.size() == 1) {
        return List.of(new QualityGateDetail(target, projects.get(0)));
      }
      return List.of(new QualityGatesDetail(target, projects));
    }

    /**
     * @return the projects with their quality gate, or when SonarQube couldn't be reached, the dashboards of the
     *     analyses without a status
     */
    private static List<ProjectInformation> projectsOf(Job<?, ?> job) {
      SonarProjectPageAction page = job.getAction(SonarProjectPageAction.class);
      if (page != null) {
        return page.getProjects();
      }
      List<ProjectInformation> projects = new ArrayList<>();
      for (SonarProjectIconAction action : job.getActions(SonarProjectIconAction.class)) {
        String url = dashboardOf(action);
        if (url != null) {
          ProjectInformation project = new ProjectInformation();
          project.setUrl(url);
          projects.add(project);
        }
      }
      return projects;
    }

    @CheckForNull
    private static String dashboardOf(SonarProjectIconAction action) {
      return action.getBuildInfo() != null ? action.getBuildInfo().getUrl() : null;
    }
  }
}
