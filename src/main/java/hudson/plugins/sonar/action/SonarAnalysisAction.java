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
import edu.umd.cs.findbugs.annotations.Nullable;
import hudson.model.InvisibleAction;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.Set;
import org.kohsuke.stapler.export.Exported;
import org.kohsuke.stapler.export.ExportedBean;

/**
 * Persists in a build SonarQube related information.
 */
@ExportedBean(defaultVisibility = 2)
public class SonarAnalysisAction extends InvisibleAction {
  private static final Set<String> ALLOWED_URL_SCHEMES = Set.of("http", "https");

  private final String installationName;
  private final String installationUrl;
  private final String credentialsId;
  private String ceTaskId;
  // Dashboard URL
  private String url;
  private String serverUrl;
  private boolean isNew;
  private boolean isSkipped;

  public SonarAnalysisAction(String installationName, @Nullable String credentialId, @Nullable String installationUrl) {
    this.installationName = installationName;
    this.installationUrl  = installationUrl;
    this.credentialsId = credentialId;
    this.url = null;
    this.ceTaskId = null;
    this.isNew = true;
    this.isSkipped = false;
    this.serverUrl = null;
  }

  public SonarAnalysisAction(SonarAnalysisAction copy) {
    this.installationName = copy.installationName;
    this.installationUrl = copy.installationUrl;
    this.credentialsId = copy.credentialsId;
    this.url = copy.url;
    this.serverUrl = copy.serverUrl;
    this.ceTaskId = null;
    this.isNew = false;
    this.isSkipped = false;
  }

  public void setNew(boolean isNew) {
    this.isNew = isNew;
  }

  @CheckForNull
  @Exported
  public String getCeTaskId() {
    return ceTaskId;
  }

  public void setCeTaskId(String ceTaskId) {
    this.ceTaskId = ceTaskId;
  }

  @CheckForNull
  @Exported
  public String getServerUrl() {
    return serverUrl;
  }

  public void setServerUrl(String serverUrl) {
    this.serverUrl = serverUrl;
  }

  @Exported
  public boolean isNew() {
    return isNew;
  }

  public void setSkipped(boolean isSkipped) {
    this.isSkipped = isSkipped;
  }

  @Exported
  public boolean isSkipped() {
    return isSkipped;
  }

  public void setUrl(String url) {
    this.url = url;
  }

  @CheckForNull
  @Exported(name = "sonarqubeDashboardUrl")
  public String getUrl() {
    return sanitizeDashboardUrl(url);
  }

  @CheckForNull
  private static String sanitizeDashboardUrl(@Nullable String url) {
    if (url == null || url.isBlank()) {
      return null;
    }
    try {
      URI parsed = new URI(url);
      String scheme = parsed.getScheme();
      if (parsed.isAbsolute() && scheme != null && ALLOWED_URL_SCHEMES.contains(scheme.toLowerCase(Locale.ROOT))) {
        return url;
      }
    } catch (URISyntaxException e) {
      // fall through to rejection
    }
    return null;
  }

  @Exported
  public String getInstallationName() {
    return installationName;
  }

  @Exported
  public String getInstallationUrl() {
    return installationUrl != null ? installationUrl : serverUrl;
  }

  @CheckForNull
  @Exported
  public String getCredentialsId() {
    return credentialsId;
  }
}
