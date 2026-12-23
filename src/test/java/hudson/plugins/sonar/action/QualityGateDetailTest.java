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
import java.net.URL;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import jenkins.model.TransientActionFactory;
import org.htmlunit.HttpMethod;
import org.htmlunit.WebRequest;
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
  public void newJobPageShowsOneAnalysisAsLinkNamedWithQualityGate() throws Exception {
    System.setProperty(NEW_JOB_PAGE, "true");
    FreeStyleProject p = j.createFreeStyleProject("app-only");

    HtmlPage page = goTo(p);

    assertThat(page.getWebResponse().getContentAsString()).doesNotContain("SonarQube Quality Gate");
    assertThat(sonarEntries(page)).hasSize(1);
    DomElement detail = page.querySelector("a.jenkins-details__item[href='https://sonar.example.com/dashboard?id=app']");
    assertThat(detail).isNotNull();
    assertThat(detail.getTextContent().strip()).isEqualTo("SonarQube: Passed");
  }

  @Test
  public void newJobPageShowsSeveralAnalysesAsOneDialog() throws Exception {
    System.setProperty(NEW_JOB_PAGE, "true");
    FreeStyleProject p = j.createFreeStyleProject("analyzed");

    JenkinsRule.WebClient wc = j.createWebClient().withJavaScriptEnabled(false);
    HtmlPage page = wc.goTo(p.getUrl());

    assertThat(page.getWebResponse().getContentAsString()).doesNotContain("SonarQube Quality Gate");
    assertThat(sonarEntries(page)).hasSize(1);
    DomElement opener = page.querySelector("button.jenkins-details__item[data-type='dialog-opener']");
    assertThat(opener).isNotNull();
    assertThat(opener.getTextContent().strip()).isEqualTo("2 SonarQube analyses");
    DomElement link = page.querySelector("a.jenkins-details__item[href^='https://sonar.example.com']");
    assertThat(link).isNull();

    String dialog = renderDialog(wc, page, opener.getAttribute("data-dialog-id"));
    assertThat(dialog)
      .contains("href=\"https://sonar.example.com/dashboard?id=app\"", ">Passed<")
      .contains("href=\"https://sonar.example.com/dashboard?id=lib\"", ">Failed (server-side processing: pending)<");
    // the entry shows the worst quality gate
    assertThat(new QualityGatesDetail(p, analyzedProjects()).getIconClassName()).isEqualTo("symbol-status-red");
  }

  @Test
  public void prominentLinkHasNoIconOnTheNewJobPage() {
    SonarAnalysisAction analysis = new SonarAnalysisAction("sonar", null, "https://sonar.example.com");
    analysis.setUrl("https://sonar.example.com/dashboard?id=app");
    SonarProjectIconAction action = new SonarProjectIconAction(analysis);
    assertThat(action.getIconFileName()).isEqualTo("/plugin/sonar/images/SonarQube_Mark.png");

    System.setProperty(NEW_JOB_PAGE, "true");
    assertThat(action.getIconFileName()).isNull();
  }

  @Test
  public void classicJobPageKeepsTheQualityGateSectionAndLinks() throws Exception {
    FreeStyleProject p = j.createFreeStyleProject("analyzed");

    HtmlPage page = goTo(p);

    String html = page.getWebResponse().getContentAsString();
    assertThat(html).contains("SonarQube Quality Gate", "SonarQube_Mark.png");
    DomElement appLink = page.querySelector("a[href='https://sonar.example.com/dashboard?id=app'] img[src$='SonarQube_Mark.png']");
    assertThat(appLink).isNotNull();
    DomElement libLink = page.querySelector("a[href='https://sonar.example.com/dashboard?id=lib'] img[src$='SonarQube_Mark.png']");
    assertThat(libLink).isNotNull();
    assertThat(sonarEntries(page)).isEmpty();
  }

  private HtmlPage goTo(FreeStyleProject p) throws Exception {
    JenkinsRule.WebClient wc = j.createWebClient().withJavaScriptEnabled(false);
    return wc.goTo(p.getUrl());
  }

  private static List<DomElement> sonarEntries(HtmlPage page) {
    List<DomElement> entries = new ArrayList<>();
    for (DomElement item : page.querySelectorAll(".jenkins-details__item").stream().map(DomElement.class::cast).toList()) {
      String text = item.getTextContent();
      if (text.contains("SonarQube") || item.getAttribute("href").contains("sonar.example.com")) {
        entries.add(item);
      }
    }
    return entries;
  }

  /**
   * The dialog body renders on demand, the way the page's script asks for it.
   */
  private String renderDialog(JenkinsRule.WebClient wc, HtmlPage page, String dialogId) throws Exception {
    DomElement template = page.querySelector(".dialog-" + dialogId + "-template");
    assertThat(template).isNotNull();
    WebRequest request = new WebRequest(new URL(j.getURL(), template.getAttribute("data-proxy-url") + "/render"), HttpMethod.POST);
    request.setAdditionalHeader("Content-Type", "application/x-stapler-method-invocation;charset=UTF-8");
    request.setAdditionalHeader("Crumb", template.getAttribute("data-proxy-crumb"));
    request.setRequestBody("[]");
    DomElement head = page.querySelector("head");
    request.setAdditionalHeader(head.getAttribute("data-crumb-header"), head.getAttribute("data-crumb-value"));
    return wc.getPage(request).getWebResponse().getContentAsString();
  }

  private static ProjectInformation project(String name, String status, String ceStatus) {
    ProjectInformation project = new ProjectInformation();
    project.setName(name);
    project.setUrl("https://sonar.example.com/dashboard?id=" + name);
    project.setStatus(status);
    project.setCeStatus(ceStatus);
    return project;
  }

  private static List<ProjectInformation> analyzedProjects() {
    return List.of(project("app", "OK", "success"), project("lib", "ERROR", "pending"));
  }

  private static SonarProjectIconAction link(ProjectInformation project) {
    SonarAnalysisAction analysis = new SonarAnalysisAction("sonar", null, "https://sonar.example.com");
    analysis.setUrl(project.getUrl());
    return new SonarProjectIconAction(analysis);
  }

  @TestExtension
  public static class AnalyzedJob extends TransientActionFactory<FreeStyleProject> {
    @Override
    public Class<FreeStyleProject> type() {
      return FreeStyleProject.class;
    }

    @Override
    public Collection<? extends Action> createFor(FreeStyleProject target) {
      List<ProjectInformation> projects;
      switch (target.getName()) {
        case "analyzed":
          projects = analyzedProjects();
          break;
        case "app-only":
          projects = List.of(project("app", "OK", "success"));
          break;
        default:
          return List.of();
      }
      List<Action> actions = new ArrayList<>();
      projects.forEach(project -> actions.add(link(project)));
      actions.add(new SonarProjectPageAction(projects));
      return actions;
    }
  }
}
