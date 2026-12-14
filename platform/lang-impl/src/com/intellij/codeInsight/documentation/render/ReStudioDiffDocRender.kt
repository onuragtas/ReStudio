// Copyright 2026 ReStudio contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.codeInsight.documentation.render

import com.intellij.diff.DiffContext
import com.intellij.diff.DiffExtension
import com.intellij.diff.FrameDiffTool
import com.intellij.diff.contents.DocumentContent
import com.intellij.diff.requests.DiffRequest
import com.intellij.diff.tools.fragmented.UnifiedDiffViewer
import com.intellij.diff.tools.simple.SimpleDiffViewer
import com.intellij.diff.tools.simple.SimpleOnesideDiffViewer
import com.intellij.diff.tools.simple.SimpleThreesideDiffViewer
import com.intellij.diff.tools.util.base.DiffViewerBase
import com.intellij.diff.tools.util.base.DiffViewerListener
import com.intellij.diff.tools.util.ReStudioDiffFolding
import com.intellij.diff.util.LineRange
import com.intellij.diff.util.Side
import com.intellij.diff.util.ThreeSide
import com.intellij.openapi.application.ModalityState
import com.intellij.openapi.application.ReadAction
import com.intellij.openapi.editor.Document
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.ex.EditorEx
import com.intellij.openapi.editor.ex.EditorSettingsExternalizable
import com.intellij.openapi.editor.ex.util.EditorScrollingPositionKeeper
import com.intellij.openapi.fileTypes.PlainTextFileType
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Key
import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiDocumentManager
import com.intellij.psi.PsiFile
import com.intellij.psi.PsiFileFactory
import com.intellij.util.concurrency.AppExecutorUtil
import com.intellij.util.concurrency.annotations.RequiresEdt
import java.beans.PropertyChangeListener

/**
 * Renders the doc comments in the diff viewers when "Render documentation comments" is on.
 *
 * A comment that a change touches stays as text, because the rendered view would hide the change. The gutter icon still renders it.
 * The merge viewer is not included: the user edits the text there.
 */
internal class ReStudioDiffDocRender : DiffExtension() {
  override fun onViewerCreated(viewer: FrameDiffTool.DiffViewer, context: DiffContext, request: DiffRequest) {
    val project = context.project ?: return
    if (viewer !is DiffViewerBase) return
    val panes = panes(viewer) ?: return
    val updater = Updater(project, viewer, panes)
    for (pane in panes) {
      pane.editor.putUserData(MANAGED, true)
      ReStudioDiffFolding.setRediff(pane.editor) { viewer.scheduleRediff() }
      ReStudioDiffFolding.onExpand(pane.editor, viewer) { updater.update() }
    }
    viewer.addListener(object : DiffViewerListener() {
      override fun onAfterRediff() = updater.update()
    })
    EditorSettingsExternalizable.getInstance().addPropertyChangeListener(PropertyChangeListener { event ->
      if (event.propertyName == EditorSettingsExternalizable.PropNames.PROP_ENABLE_RENDERED_DOC) updater.reset()
    }, viewer)
  }

  private fun panes(viewer: DiffViewerBase): List<Pane>? = when (viewer) {
    is SimpleDiffViewer -> Side.entries.map { side ->
      Pane(viewer.getEditor(side), viewer.getContent(side), { it }) {
        viewer.diffChanges.map { LineRange(it.getStartLine(side), it.getEndLine(side)) }
      }
    }
    is SimpleOnesideDiffViewer -> listOf(Pane(viewer.editor, viewer.content, { it }) { emptyList() })
    // An unchanged comment is the same on the two sides, so the right side is sufficient.
    is UnifiedDiffViewer -> listOf(Pane(viewer.editor, viewer.getContent(Side.RIGHT), { viewer.transferLineToOnesideStrict(Side.RIGHT, it) }) {
      viewer.diffChanges.orEmpty().map { LineRange(it.lineFragment.startLine2, it.lineFragment.endLine2) }
    })
    is SimpleThreesideDiffViewer -> ThreeSide.entries.map { side ->
      Pane(viewer.getEditor(side), viewer.getContent(side), { it }) {
        viewer.changes.map { LineRange(it.getStartLine(side), it.getEndLine(side)) }
      }
    }
    else -> null
  }

  companion object {
    private val MANAGED = Key.create<Boolean>("restudio.diff.doc.render")

    /** Tells whether this class renders the comments of the diff [editor]. */
    @JvmStatic
    fun isManaged(editor: Editor): Boolean = editor.getUserData(MANAGED) == true
  }
}

/**
 * One editor of a diff viewer. [toEditorLine] converts a line of [content] to a line of [editor], or returns -1.
 * [changes] gives the changed lines of [content].
 */
private class Pane(
  val editor: EditorEx,
  val content: DocumentContent,
  val toEditorLine: (Int) -> Int,
  val changes: () -> List<LineRange>,
) {
  /** The items that the diff already handled, and whether a change touched the comment then. */
  var handled: Map<DocRenderItem, Boolean> = emptyMap()
}

private class Updater(private val project: Project, private val viewer: DiffViewerBase, private val panes: List<Pane>) {
  private class Comment(val item: DocRenderPassFactory.Item, val isChanged: Boolean)

  @RequiresEdt
  fun reset() {
    for (pane in panes) {
      pane.handled = emptyMap()
      DocRenderItemManager.getInstance().removeAllItems(pane.editor)
    }
    update()
  }

  @RequiresEdt
  fun update() {
    for (pane in panes) {
      if (!DocRenderManager.isDocRenderingEnabled(pane.editor)) continue
      val stamp = pane.content.document.modificationStamp
      ReadAction.nonBlocking<DocRenderPassFactory.Items> {
        DocRenderPassFactory.calculateItemsToRender(pane.content.document, psiFile(pane.content) ?: return@nonBlocking DocRenderPassFactory.Items(), true)
      }
        .withDocumentsCommitted(project)
        .inSmartMode(project)
        .expireWith(viewer)
        .coalesceBy(this, pane)
        .finishOnUiThread(ModalityState.stateForComponent(viewer.component)) { items ->
          // A document change starts a new rediff, and that calls update() again.
          if (!pane.editor.isDisposed && pane.content.document.modificationStamp == stamp) apply(pane, items)
        }
        .submit(AppExecutorUtil.getAppExecutorService())
    }
  }

  /** The PSI of the old revision has no document, so the comments come from a copy of the text. */
  private fun psiFile(content: DocumentContent): PsiFile? {
    PsiDocumentManager.getInstance(project).getPsiFile(content.document)?.let { return it }
    val type = content.contentType ?: return null
    if (type.isBinary || type === PlainTextFileType.INSTANCE) return null
    val name = content.highlightFile?.name ?: "comments.${type.defaultExtension}"
    return PsiFileFactory.getInstance(project).createFileFromText(name, type, content.document.immutableCharSequence)
  }

  private fun apply(pane: Pane, items: DocRenderPassFactory.Items) {
    if (!DocRenderManager.isDocRenderingEnabled(pane.editor)) return
    val changes = pane.changes()
    val comments = items.mapNotNull { comment(pane, changes, it) }
    val manager = DocRenderItemManager.getInstance()
    manager.setItemsToEditor(pane.editor, DocRenderPassFactory.Items(comments.map { it.item }, false), false)

    val changed = comments.associate { it.item.textRange to it.isChanged }
    val handled = HashMap<DocRenderItem, Boolean>()
    val toggled = ArrayList<DocRenderItemImpl>()
    for (item in manager.getItems(pane.editor).orEmpty()) {
      val isChanged = changed[item.highlighter.textRange] ?: continue
      handled[item] = isChanged
      // The user can toggle a comment with the gutter icon. Keep that state until the diff of the comment changes.
      if (pane.handled[item] == isChanged) continue
      if (item is DocRenderItemImpl && item.isValid && (item.foldRegion == null) != isChanged) toggled.add(item)
    }
    pane.handled = handled
    if (toggled.isEmpty()) return
    EditorScrollingPositionKeeper.perform(pane.editor, false) {
      val tasks = ArrayList<Runnable>()
      for (item in toggled) {
        if (item.foldRegion != null) {
          item.toggle(tasks)
          continue
        }
        var isMarked = false
        tasks.add(Runnable { isMarked = makeRoom(pane.editor, item) })
        item.toggle(tasks)
        tasks.add(Runnable { if (isMarked) item.foldRegion?.let(ReStudioDiffFolding::markTookPlace) })
      }
      pane.editor.foldingModel.runBatchFoldingOperation({ tasks.forEach(Runnable::run) }, true, false)
    }
    // A collapsed diff fold can prevent the rendering. Try again after the user expands it.
    pane.handled = handled.filter { (item, isChanged) -> isChanged || item.foldRegion != null || item !in toggled }
    DocRenderItemUpdater.updateRenderers(toggled, true)
  }

  private fun makeRoom(editor: EditorEx, item: DocRenderItemImpl): Boolean {
    val document = editor.document
    val start = document.getLineStartOffset(document.getLineNumber(item.highlighter.startOffset))
    val end = document.getLineEndOffset(document.getLineNumber(item.highlighter.endOffset))
    return ReStudioDiffFolding.removeExpandedFolds(editor, start, end)
  }

  private fun comment(pane: Pane, changes: List<LineRange>, item: DocRenderPassFactory.Item): Comment? {
    val source = pane.content.document
    val start = source.getLineNumber(item.textRange.startOffset)
    val end = source.getLineNumber(item.textRange.endOffset) + 1
    val isChanged = changes.any { it.start < end && it.end > start }
    val target = pane.editor.document
    val range = if (target === source) item.textRange else transfer(pane, source, target, item.textRange, start, end) ?: return null
    return Comment(DocRenderPassFactory.Item(range, item.textToRender), isChanged)
  }

  /** The range of the comment in the unified text, or null when the lines of the comment are not together there. */
  private fun transfer(pane: Pane, source: Document, target: Document, range: TextRange, start: Int, end: Int): TextRange? {
    val first = pane.toEditorLine(start)
    if (first < 0 || (start until end).any { pane.toEditorLine(it) != first + it - start }) return null
    val offset = target.getLineStartOffset(first) + range.startOffset - source.getLineStartOffset(start)
    val result = TextRange.from(offset, range.length)
    val isSame = result.endOffset <= target.textLength && result.subSequence(target.immutableCharSequence).contentEquals(range.subSequence(source.immutableCharSequence))
    return if (isSame) result else null
  }
}
