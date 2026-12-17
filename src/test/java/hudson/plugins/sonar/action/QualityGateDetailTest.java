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

import static org.assertj.core.api.Assertions.assertThat;

import hudson.model.Action;
import hudson.model.FreeStyleProject;
import hudson.plugins.sonar.client.ProjectInformation;
import java.util.Collection;
import java.util.List;
import jenkins.model.TransientActionFactory;
import org.htmlunit.html.DomElement;
import org.htmlunit.html.HtmlPage;
import org.junit.After;
import org.junit.Rule;
import org.junit.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.TestExtension;

public class QualityGateDetailTest {

  private static final String NEW_JOB_PAGE = "new-job-page.flag.defaultValue";

  @Rule
  public JenkinsRule j = new JenkinsRule();

  @After
  public void clearFlag() {
    System.clearProperty(NEW_JOB_PAGE);
  }

  @Test
  public void newJobPageShowsQualityGatesAsDetails() throws Exception {
    System.setProperty(NEW_JOB_PAGE, "true");
    FreeStyleProject p = j.createFreeStyleProject("analyzed");

    HtmlPage page = goTo(p);

    assertThat(page.getWebResponse().getContentAsString()).doesNotContain("SonarQube Quality Gate");
    DomElement passed = page.querySelector("a.jenkins-details__item[href='https://sonar.example.com/dashboard?id=app']");
    assertThat(passed).isNotNull();
    assertThat(passed.getTextContent()).contains("app quality gate: Passed");
    DomElement failed = page.querySelector("a.jenkins-details__item[href='https://sonar.example.com/dashboard?id=lib']");
    assertThat(failed).isNotNull();
    assertThat(failed.getTextContent()).contains("lib quality gate: Failed (server-side processing: pending)");
  }

  @Test
  public void classicJobPageKeepsTheQualityGateSection() throws Exception {
    FreeStyleProject p = j.createFreeStyleProject("analyzed");

    HtmlPage page = goTo(p);

    assertThat(page.getWebResponse().getContentAsString()).contains("SonarQube Quality Gate");
    DomElement detail = page.querySelector(".jenkins-details__item[href='https://sonar.example.com/dashboard?id=app']");
    assertThat(detail).isNull();
  }

  private HtmlPage goTo(FreeStyleProject p) throws Exception {
    JenkinsRule.WebClient wc = j.createWebClient().withJavaScriptEnabled(false);
    return wc.goTo(p.getUrl());
  }

  private static ProjectInformation project(String name, String status, String ceStatus) {
    ProjectInformation project = new ProjectInformation();
    project.setName(name);
    project.setUrl("https://sonar.example.com/dashboard?id=" + name);
    project.setStatus(status);
    project.setCeStatus(ceStatus);
    return project;
  }

  @TestExtension
  public static class AnalyzedJob extends TransientActionFactory<FreeStyleProject> {
    @Override
    public Class<FreeStyleProject> type() {
      return FreeStyleProject.class;
    }

    @Override
    public Collection<? extends Action> createFor(FreeStyleProject target) {
      if (!target.getName().equals("analyzed")) {
        return List.of();
      }
      return List.of(new SonarProjectPageAction(List.of(project("app", "OK", "success"), project("lib", "ERROR", "pending"))));
    }
  }
}
