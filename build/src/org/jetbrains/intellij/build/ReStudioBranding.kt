// Copyright 2026 ReStudio contributors. Use of this source code is governed by the Apache 2.0 license.
package org.jetbrains.intellij.build

import org.jetbrains.annotations.ApiStatus
import org.jetbrains.jps.model.JpsProject
import org.w3c.dom.Element
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import javax.xml.parsers.DocumentBuilderFactory

/**
 * The names, paths and URLs of the ReStudio distribution. [IdeaCommunityProperties] and its customizers read them.
 * `community-resources/resources/idea/IdeaApplicationInfo.xml` holds the names that the IDE shows.
 */
@ApiStatus.Internal
object ReStudioBranding {
  const val FULL_NAME: String = "ReStudio"

  /** The root directory name of the Linux archive and the Windows installation directory. */
  const val DIRECTORY_NAME: String = "ReStudio"

  const val MAC_BUNDLE_IDENTIFIER: String = "io.github.onuragtas.restudio"

  const val URL_SCHEME: String = "restudio"

  /**
   * The base name of the launchers: `bin/restudio.sh` and `Contents/MacOS/restudio`.
   * The launchers read the `RESTUDIO_PROPERTIES`, `RESTUDIO_VM_OPTIONS` and `RESTUDIO_JDK` environment variables.
   * The `script` attribute in `IdeaApplicationInfo.xml` must have the same value.
   */
  const val LAUNCHER_NAME: String = "restudio"

  const val RELEASES_URL: String = "https://github.com/onuragtas/ReStudio/releases"

  /**
   * The update metadata. The release workflow replaces this file in the `update-metadata` release.
   * A `latest` link does not work, because GitHub does not count a prerelease as the latest release.
   */
  const val UPDATES_URL: String = "$RELEASES_URL/download/update-metadata/updates.xml"

  /**
   * The VM options that the launchers add.
   * - `idea.updates.url`: the IDE reads the ReStudio update metadata, not the JetBrains metadata.
   * - `ide.updates.check.interval.minutes`: an open IDE checks for updates each hour. The default is one day.
   * - `promo.ignore.suggested.ide`: the editor does not suggest a JetBrains IDE for a file type.
   * - `idea.ultimate.features.hints.enabled`: no IntelliJ IDEA Ultimate promotions, for example the locked Spring
   *   generator in New Project and the Database, Kubernetes and Profiler pages in the settings (`java/java-promo`).
   */
  val VM_OPTIONS: List<String> = listOf(
    "-Didea.updates.url=$UPDATES_URL",
    "-Dide.updates.check.interval.minutes=60",
    "-Dpromo.ignore.suggested.ide=true",
    "-Didea.ultimate.features.hints.enabled=false",
  )

  /** `fork/branding/make-images.swift` makes the files in this directory. */
  fun imagesDirectory(communityHome: Path): Path = communityHome.resolve("fork/branding/images")

  /**
   * The system property with the ReStudio version, for example `0.2.9`. The release workflow sets it from the tag.
   * A build without it shows the platform version of `IdeaApplicationInfo.xml`, for example `2026.3`.
   */
  const val VERSION_PROPERTY: String = "restudio.version"

  /**
   * Makes the IDE show the ReStudio version instead of the platform version: in About, on the welcome screen, in the
   * update dialog, in `product-info.json` and in `Info.plist`.
   *
   * Only the `full` format of the `version` element changes. A format without placeholders is the version text itself.
   * The major and minor versions stay as they are in `IdeaApplicationInfo.xml`. The build checks them against the build
   * number, and [systemSelector] uses them, so the config directory does not change. Each other value comes from the
   * XML file, because the override replaces each attribute that it names.
   */
  @Suppress("DEPRECATION")
  fun applicationInfoOverride(project: JpsProject, productProperties: ProductProperties): ProductProperties.ApplicationInfoOverrides? {
    val version = System.getProperty(VERSION_PROPERTY)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    require(Regex("\\d+\\.\\d+\\.\\d+").matches(version)) { "$VERSION_PROPERTY must be like 0.2.9, not '$version'" }
    val root = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }.newDocumentBuilder()
      .parse(findApplicationInfoInSources(project, productProperties).toFile()).documentElement
    fun element(name: String): Element = root.getElementsByTagNameNS("*", name).item(0) as Element
    fun Element.attribute(name: String): String? = getAttribute(name).takeIf { hasAttribute(name) }
    val names = element("names")
    val versionTag = element("version")
    return ProductProperties.ApplicationInfoOverrides(
      fullProductName = names.attribute("fullname") ?: FULL_NAME,
      editionName = names.attribute("edition"),
      motto = names.attribute("motto"),
      eap = versionTag.attribute("eap"),
      majorVersion = versionTag.attribute("major"),
      minorVersion = versionTag.attribute("minor"),
      microVersion = versionTag.attribute("micro"),
      patchVersion = versionTag.attribute("patch"),
      fullVersionFormat = version,
      versionSuffix = versionTag.attribute("suffix"),
      majorReleaseDate = element("build").attribute("majorReleaseDate"),
    )
  }

  /** The paths selector. It names the config, system and log directories, apart from the JetBrains IDEs. */
  fun systemSelector(appInfo: ApplicationInfoProperties): String = "ReStudio${appInfo.majorVersion}.${appInfo.minorVersionMainPart}"

  fun baseArtifactName(buildNumber: String): String = "ReStudio-$buildNumber"

  /**
   * Replaces `LICENSE.txt` and `NOTICE.txt` in the IDE home with the files in `fork/legal`.
   * The root `LICENSE.txt` holds the JetBrains terms for the JetBrains builds. These terms do not apply to ReStudio.
   */
  fun copyLegalFiles(communityHome: Path, targetDir: Path) {
    for (name in listOf("LICENSE.txt", "NOTICE.txt")) {
      Files.copy(communityHome.resolve("fork/legal/$name"), targetDir.resolve(name), StandardCopyOption.REPLACE_EXISTING)
    }
  }
}
