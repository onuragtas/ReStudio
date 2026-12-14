// Copyright 2026 ReStudio contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.codeInsight.documentation.render

import com.intellij.diff.DiffContentFactory
import com.intellij.diff.DiffContext
import com.intellij.diff.DiffExtension
import com.intellij.diff.requests.SimpleDiffRequest
import com.intellij.diff.tools.fragmented.UnifiedDiffViewer
import com.intellij.diff.tools.simple.SimpleDiffViewer
import com.intellij.diff.tools.util.base.DiffViewerBase
import com.intellij.diff.tools.util.base.TextDiffSettingsHolder.TextDiffSettings
import com.intellij.diff.util.Side
import com.intellij.ide.highlighter.JavaFileType
import com.intellij.openapi.application.impl.NonBlockingReadActionImpl
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.editor.CustomFoldRegion
import com.intellij.openapi.editor.FoldRegion
import com.intellij.openapi.editor.ex.EditorEx
import com.intellij.openapi.editor.ex.EditorSettingsExternalizable
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Disposer
import com.intellij.testFramework.EditorTestUtil
import com.intellij.testFramework.LightPlatformCodeInsightTestCase
import com.intellij.testFramework.PlatformTestUtil
import com.intellij.util.ui.UIUtil

class ReStudioDiffDocRenderTest : LightPlatformCodeInsightTestCase() {
  private var storedSetting = false

  override fun setUp() {
    super.setUp()
    storedSetting = EditorSettingsExternalizable.getInstance().isDocCommentRenderingEnabled
    EditorSettingsExternalizable.getInstance().isDocCommentRenderingEnabled = true
  }

  override fun tearDown() {
    try {
      EditorSettingsExternalizable.getInstance().isDocCommentRenderingEnabled = storedSetting
    }
    finally {
      super.tearDown()
    }
  }

  private val before = """
    class C {
      int first1;
      int first2;
      int first3;
      /**
       * Same text.
       * Second line.
       */
      int a;

      /** Old text. */
      int b;
    }
  """.trimIndent()
  private val after = before.replace("Old text", "New text").replace("int a;", "int a;\n  int added;")

  fun `test an unchanged comment is rendered and a changed comment is text`() {
    sideBySide(before, after) { viewer ->
      for (side in Side.entries) assertEquals(listOf("Same text."), rendered(viewer.getEditor(side)))
      assertEquals(2, DocRenderItemManager.getInstance().getItems(viewer.getEditor(Side.RIGHT))!!.size)
      assertAligned(viewer, "int b;")
    }
  }

  fun `test the unified viewer`() {
    unified(before, after) { viewer -> assertEquals(listOf("Same text."), rendered(viewer.editor)) }
  }

  fun `test a comment becomes text when the user changes it`() {
    sideBySide(before, after) { viewer ->
      val document = viewer.getEditor(Side.RIGHT).document
      WriteCommandAction.runWriteCommandAction(project) {
        val offset = document.text.indexOf("Second line")
        document.replaceString(offset, offset + 6, "Other")
      }
      viewer.rediff(true)
      wait(viewer)
      for (side in Side.entries) assertEmpty(rendered(viewer.getEditor(side)))
    }
  }

  fun `test a comment that is rendered on one side keeps the sides aligned`() {
    sideBySide(before, after) { viewer ->
      val right = viewer.getEditor(Side.RIGHT)
      val changed = DocRenderItemManager.getInstance().getItems(right)!!.single { it.foldRegion == null }
      changed.toggle()
      wait(viewer)
      assertEquals(2, rendered(right).size)
      viewer.rediff(true)
      wait(viewer)
      assertEquals("the toggled comment stays rendered", 2, rendered(right).size)
      assertAligned(viewer, "int b;")
    }
  }

  fun `test the collapsed unchanged lines stay when a comment crosses their border`() {
    val fields = (1..40).joinToString("\n") { "  int f$it;" }
    val comment = "  /**\n" + (1..12).joinToString("\n") { "   * Line $it." } + "\n   */\n  int c;\n"
    val text = "class C {\n$fields\n$comment  int last;\n}"
    sideBySide(text, text.replace("last", "final1"), context = 4) { viewer ->
      repeat(2) {
        for (side in Side.entries) {
          assertEmpty(rendered(viewer.getEditor(side)))
          assertTrue("the unchanged lines are collapsed", regions(viewer.getEditor(side)).any { !it.isExpanded })
        }
        viewer.rediff(true)
        wait(viewer)
      }
      val left = viewer.getEditor(Side.LEFT)
      left.foldingModel.runBatchFoldingOperation { regions(left).forEach { it.isExpanded = true } }
      wait(viewer)
      for (side in Side.entries) assertEquals(listOf("Line 1."), rendered(viewer.getEditor(side)))
      assertAligned(viewer, "int ")
      viewer.rediff(true)
      wait(viewer)
      for (side in Side.entries) assertEquals("after the next diff", listOf("Line 1."), rendered(viewer.getEditor(side)))
      viewer.textSettings.isExpandByDefault = false
      viewer.foldingModel.expandAll(false)
      viewer.rediff(true)
      wait(viewer)
      for (side in Side.entries) {
        assertEmpty("the collapsed lines win again", rendered(viewer.getEditor(side)))
        assertTrue(regions(viewer.getEditor(side)).any { !it.isExpanded })
      }
    }
  }

  fun `test the setting turns the rendering off and on`() {
    sideBySide(before, after) { viewer ->
      EditorSettingsExternalizable.getInstance().isDocCommentRenderingEnabled = false
      wait(viewer)
      assertEmpty(rendered(viewer.getEditor(Side.LEFT)))
      EditorSettingsExternalizable.getInstance().isDocCommentRenderingEnabled = true
      wait(viewer)
      assertEquals(1, rendered(viewer.getEditor(Side.LEFT)).size)
    }
  }

  private fun regions(editor: EditorEx): List<FoldRegion> = editor.foldingModel.allFoldRegions.toList()

  /** The first lines of the comments that the editor shows as rendered. */
  private fun rendered(editor: EditorEx): List<String> = regions(editor).filter { it is CustomFoldRegion && it.isValid }.map {
    it.editor.document.getText(it.textRange).lines().map { line -> line.trim(' ', '*', '/') }.first(String::isNotEmpty)
  }

  private fun assertAligned(viewer: SimpleDiffViewer, text: String) {
    val (left, right) = Side.entries.map { side ->
      val editor = viewer.getEditor(side)
      editor.offsetToXY(editor.document.text.indexOf(text)).y
    }
    assertEquals("the line '$text' is at the same height", left, right)
  }

  private fun sideBySide(left: String, right: String, context: Int = 20, body: (SimpleDiffViewer) -> Unit) =
    withViewer(left, right, { diffContext, request -> SimpleDiffViewer(diffContext, request) }, { listOf(it.getEditor(Side.LEFT), it.getEditor(Side.RIGHT)) }, context, body)

  private fun unified(left: String, right: String, body: (UnifiedDiffViewer) -> Unit) =
    withViewer(left, right, { diffContext, request -> UnifiedDiffViewer(diffContext, request) }, { listOf(it.editor) }, 20, body)

  private fun <T : DiffViewerBase> withViewer(
    left: String, right: String, create: (DiffContext, SimpleDiffRequest) -> T, editors: (T) -> List<EditorEx>, context: Int, body: (T) -> Unit,
  ) {
    val factory = DiffContentFactory.getInstance()
    val contents = listOf(left, right).map { factory.create(project, it, JavaFileType.INSTANCE) }
    contents[1].document.setReadOnly(false)
    val diffContext = TestContext(project)
    diffContext.putUserData(TextDiffSettings.KEY, TextDiffSettings().apply {
      isExpandByDefault = false
      contextRange = context
      isEnableAligningChangesMode = true
    })
    val request = SimpleDiffRequest(null, contents[0], contents[1], null, null)
    val viewer = create(diffContext, request)
    try {
      DiffExtension.EP_NAME.extensionList.single { it.javaClass.simpleName == "ReStudioDiffDocRender" }.onViewerCreated(viewer, diffContext, request)
      viewer.init()
      for (editor in editors(viewer)) EditorTestUtil.setEditorVisibleSize(editor, 100, 40)
      viewer.rediff(true)
      wait(viewer)
      body(viewer)
    }
    finally {
      Disposer.dispose(viewer)
    }
  }

  private fun wait(viewer: DiffViewerBase) {
    repeat(2) {
      UIUtil.dispatchAllInvocationEvents()
      PlatformTestUtil.waitWithEventsDispatching("The rediff did not finish", { !viewer.hasPendingRediff() }, 10)
      NonBlockingReadActionImpl.waitForAsyncTaskCompletion()
      UIUtil.dispatchAllInvocationEvents()
    }
  }

  private class TestContext(private val project: Project) : DiffContext() {
    override fun getProject(): Project = project
    override fun isWindowFocused(): Boolean = true
    override fun isFocusedInWindow(): Boolean = true
    override fun requestFocusInWindow() {}
  }
}
