// Copyright 2026 ReStudio contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.codeInsight.documentation.render

import com.intellij.ide.ApplicationInitializedListener
import com.intellij.ide.util.PropertiesComponent
import com.intellij.openapi.editor.ex.EditorSettingsExternalizable

private const val APPLIED_KEY = "restudio.rendered.doc.default.applied"

/**
 * Turns on "Render documentation comments" one time, for a new user and for an existing user.
 *
 * Upstream has the option off, and the settings file does not show whether a user turned it off. So this listener changes the option
 * only at the first start. A user can turn it off later in Editor | General | Appearance.
 */
internal class ReStudioRenderedDocDefault : ApplicationInitializedListener {
  override suspend fun execute() {
    val properties = PropertiesComponent.getInstance()
    if (properties.getBoolean(APPLIED_KEY)) return
    properties.setValue(APPLIED_KEY, true)
    EditorSettingsExternalizable.getInstance().isDocCommentRenderingEnabled = true
  }
}
