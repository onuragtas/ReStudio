// Copyright 2026 ReStudio contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.ide.plugins

import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.extensions.PluginId
import com.intellij.openapi.util.BuildNumber
import com.intellij.platform.pluginSystem.testFramework.PluginSetTestBuilder
import com.intellij.platform.pluginSystem.testFramework.PseudoProductTestPluginInitContext
import com.intellij.platform.productMode.ProductMode
import com.intellij.platform.testFramework.plugins.installAt
import com.intellij.platform.testFramework.plugins.plugin
import com.intellij.testFramework.TestLoggerFactory
import com.intellij.testFramework.rules.InMemoryFsExtension
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

/** The choice between a plugin from the `plugin.path` property and an installed copy with the same ID. */
internal class ReStudioPluginPathSelectionTest {
  init {
    Logger.setFactory(TestLoggerFactory::class.java)
    Logger.setUnitTestMode()
    PluginManagerCore.isUnitTestMode = true
  }

  @RegisterExtension
  @JvmField
  val inMemoryFs = InMemoryFsExtension()

  private val previous: String? = System.getProperty(PROPERTY)
  private var runs = 0

  @AfterEach
  fun restoreProperty() {
    if (previous == null) System.clearProperty(PROPERTY) else System.setProperty(PROPERTY, previous)
  }

  @Test
  fun `a newer installed plugin wins with the property`() {
    System.setProperty(PROPERTY, "true")
    assertThat(selectedVersion(installed = "0.2.51", fromPath = "0.2.50")).isEqualTo("0.2.51")
  }

  @Test
  fun `an older installed plugin loses with the property`() {
    System.setProperty(PROPERTY, "true")
    assertThat(selectedVersion(installed = "0.2.49", fromPath = "0.2.50")).isEqualTo("0.2.50")
  }

  @Test
  fun `the plugin from the path wins at the same version`() {
    System.setProperty(PROPERTY, "true")
    assertThat(selectedVersion(installed = "0.2.50", fromPath = "0.2.50", pathFirst = true)).isEqualTo("0.2.50")
    assertThat(selectedPath(installed = "0.2.50", fromPath = "0.2.50")).contains("/ide/")
  }

  @Test
  fun `the plugin from the path always wins without the property`() {
    System.clearProperty(PROPERTY)
    assertThat(selectedVersion(installed = "0.2.51", fromPath = "0.2.50")).isEqualTo("0.2.50")
  }

  @Test
  fun `the order of the lists does not change the choice`() {
    System.setProperty(PROPERTY, "true")
    assertThat(selectedVersion(installed = "0.2.51", fromPath = "0.2.50", pathFirst = true)).isEqualTo("0.2.51")
    assertThat(selectedVersion(installed = "0.2.49", fromPath = "0.2.50", pathFirst = true)).isEqualTo("0.2.50")
  }

  private fun selectedVersion(installed: String, fromPath: String, pathFirst: Boolean = false): String? =
    select(installed, fromPath, pathFirst).version

  private fun selectedPath(installed: String, fromPath: String): String =
    select(installed, fromPath, pathFirst = false).pluginPath.toString()

  private fun select(installed: String, fromPath: String, pathFirst: Boolean): PluginMainDescriptor {
    // Each call uses its own directories, because one test can select more than once.
    val root = inMemoryFs.fs.getPath("/").resolve("run${++runs}")
    val installedDir = root.resolve("config/plugins")
    val pathDir = root.resolve("ide/restudio-plugins")
    plugin(ID) { version = installed }.installAt(installedDir)
    plugin(ID) { version = fromPath }.installAt(pathDir)
    val installedList = DiscoveredPluginsList(PluginSetTestBuilder.fromPath(installedDir).discoverPlugins().second.pluginLists[0].plugins,
                                              PluginsSourceContext.Custom)
    val pathList = DiscoveredPluginsList(PluginSetTestBuilder.fromPath(pathDir).discoverPlugins().second.pluginLists[0].plugins,
                                         PluginsSourceContext.SystemPropertyProvided)
    val lists = if (pathFirst) listOf(pathList, installedList) else listOf(installedList, pathList)
    val context = object : PseudoProductTestPluginInitContext() {
      override val productBuildNumber: BuildNumber = BuildNumber.fromString("263.0")!!
      override val essentialPlugins: Set<PluginId> = emptySet()
      override fun isPluginDisabled(id: PluginId): Boolean = false
      override val explicitPluginSubsetToLoad: Set<PluginId>? = null
      override val disablePluginLoadingCompletely: Boolean = false
      override val checkEssentialPlugins: Boolean = false
      override val productMode: ProductMode = ProductMode.MONOLITH
      override val environmentConfiguredModules: Map<PluginModuleId, PluginInitializationContext.EnvironmentConfiguredModuleData> = emptyMap()
      override val expiredPlugins: Set<PluginId> = emptySet()
      override fun runConfigurationDuringStartup(candidateSubset: UnambiguousPluginSet) = Unit
    }
    val result = context.computeTargetState(PluginsDiscoveryResult.build(lists), isStartupInit = false, parentActivity = null)
    return result.candidateSubset.plugins.single()
  }

  private companion object {
    const val PROPERTY = "restudio.plugin.path.updates"
    const val ID = "dev.restudio.core"
  }
}
