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

import edu.umd.cs.findbugs.annotations.NonNull;
import hudson.Extension;
import hudson.model.Job;
import hudson.plugins.sonar.Messages;
import hudson.plugins.sonar.client.ProjectInformation;
import java.util.List;
import java.util.Locale;
import jenkins.model.details.Detail;
import jenkins.model.details.DetailFactory;

/**
 * Shows the quality gate status of the SonarQube projects analyzed by the last completed build in the details of the
 * job page.
 */
public class QualityGateDetail extends Detail {
  private final ProjectInformation project;

  QualityGateDetail(Job<?, ?> job, ProjectInformation project) {
    super(job);
    this.project = project;
  }

  @Override
  public String getIconClassName() {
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

  @Override
  public String getDisplayName() {
    String ceStatus = project.getCeStatus();
    if (ceStatus != null && !"success".equals(ceStatus)) {
      return Messages.QualityGateDetail_DisplayNameWithProcessing(project.getProjectName(), project.getBadgeStatus(), ceStatus);
    }
    return Messages.QualityGateDetail_DisplayName(project.getProjectName(), project.getBadgeStatus());
  }

  @Override
  public String getLink() {
    return project.getUrl();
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
      SonarProjectPageAction action = target.getAction(SonarProjectPageAction.class);
      if (action == null) {
        return List.of();
      }
      return action.getProjects().stream().map(project -> new QualityGateDetail(target, project)).toList();
    }
  }
}
