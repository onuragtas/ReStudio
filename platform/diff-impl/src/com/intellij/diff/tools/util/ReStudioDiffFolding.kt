// Copyright 2026 ReStudio contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.diff.tools.util

import com.intellij.openapi.Disposable
import com.intellij.openapi.editor.CustomFoldRegion
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.FoldRegion
import com.intellij.openapi.editor.ex.EditorEx
import com.intellij.openapi.editor.ex.FoldingListener
import com.intellij.openapi.util.Key
import org.jetbrains.annotations.ApiStatus

/**
 * Lets the folds of a diff and the rendered doc comments live in one editor.
 *
 * A rendered comment is a [CustomFoldRegion]: one visual line with its own height. It cannot cross the border of another fold region.
 */
@ApiStatus.Internal
object ReStudioDiffFolding {
  /** A comment has this key when an expanded diff fold was removed for it. */
  private val TOOK_PLACE = Key.create<Boolean>("restudio.diff.comment.took.place")
  private val REDIFF = Key.create<() -> Unit>("restudio.diff.rediff")

  /** The height of the visible custom regions between the lines that the number of visual lines does not count. */
  @JvmStatic
  fun extraHeight(editor: Editor, startLine: Int, endLine: Int): Int {
    if (startLine >= endLine || editor !is EditorEx) return 0
    val document = editor.document
    val start = document.getLineStartOffset(startLine)
    val end = document.getLineEndOffset(endLine - 1)
    return editor.foldingModel.getRegionsOverlappingWith(start, end).sumOf { region ->
      if (region is CustomFoldRegion && region.startOffset in start..end && editor.foldingModel.getCollapsedRegionAtOffset(region.startOffset) === region) {
        region.heightInPixels - editor.lineHeight
      }
      else 0
    }
  }

  /**
   * Makes room for a diff fold of the lines from [startLine] to [endLine] (exclusive). Call it in a batch folding operation.
   *
   * A collapsed fold removes the rendered comments that cross its border: the user sees a part of the comment, as text.
   * An expanded fold is less important than a comment. Then the result is true, and the caller must not add the fold.
   * A fold that was expanded before a comment took its place counts as expanded: a new diff must not collapse it again.
   */
  @JvmStatic
  fun yieldsToComment(editor: EditorEx, startLine: Int, endLine: Int, isExpanded: Boolean): Boolean {
    val start = editor.document.getLineStartOffset(startLine)
    val end = editor.document.getLineEndOffset(endLine - 1)
    val comments = editor.foldingModel.getRegionsOverlappingWith(start, end).filter {
      it is CustomFoldRegion && it.renderer !is EmptyUnifiedLineFoldingRenderer && !(it.startOffset > start && it.endOffset < end)
    }
    if (comments.isNotEmpty() && isExpanded || comments.any { it.getUserData(TOOK_PLACE) == true }) return true
    comments.forEach(editor.foldingModel::removeFoldRegion)
    return false
  }

  /**
   * Removes the expanded diff folds that a comment between the offsets would cross. Call it in a batch folding operation.
   * When the result is true, call [markTookPlace] with the region of the comment.
   */
  fun removeExpandedFolds(editor: EditorEx, commentStart: Int, commentEnd: Int): Boolean {
    var isRemoved = false
    for (region in editor.foldingModel.getRegionsOverlappingWith(commentStart, commentEnd)) {
      val isOutside = region.startOffset < commentStart && region.endOffset > commentEnd
      if (region !is CustomFoldRegion && region.isExpanded && !isOutside) {
        editor.foldingModel.removeFoldRegion(region)
        isRemoved = true
      }
    }
    return isRemoved
  }

  fun markTookPlace(comment: CustomFoldRegion) = comment.putUserData(TOOK_PLACE, true)

  /** Sets the action that computes the diff of [editor] again. */
  fun setRediff(editor: EditorEx, action: () -> Unit) = editor.putUserData(REDIFF, action)

  /** "Collapse all" needs the folds that the comments removed. Only a new diff can add them. */
  @JvmStatic
  fun restoreFolds(editors: Array<EditorEx>) {
    val marked = editors.flatMap { editor -> editor.foldingModel.allFoldRegions.filter { it.getUserData(TOOK_PLACE) == true } }
    if (marked.isEmpty()) return
    marked.forEach { it.putUserData(TOOK_PLACE, null) }
    editors.first().getUserData(REDIFF)?.invoke()
  }

  /** Calls [action] after a custom region of one of the [editors] appeared, disappeared or changed its height. */
  fun onRenderedCommentsChange(editors: List<EditorEx>, parent: Disposable, action: () -> Unit) {
    for (editor in editors) {
      editor.foldingModel.addListener(object : FoldingListener {
        private var isChanged = false

        override fun onFoldRegionStateChange(region: FoldRegion) {
          if (region is CustomFoldRegion) isChanged = true
        }

        override fun onCustomFoldRegionPropertiesChange(region: CustomFoldRegion, flags: Int) = action()

        override fun onFoldProcessingEnd() {
          if (!isChanged) return
          isChanged = false
          action()
        }
      }, parent)
    }
  }

  /** Calls [action] after the user expanded a diff fold in [editor]. */
  fun onExpand(editor: EditorEx, parent: Disposable, action: () -> Unit) {
    editor.foldingModel.addListener(object : FoldingListener {
      private var isExpanded = false

      override fun onFoldRegionStateChange(region: FoldRegion) {
        if (region !is CustomFoldRegion && region.isValid && region.isExpanded) isExpanded = true
      }

      override fun onFoldProcessingEnd() {
        if (!isExpanded) return
        isExpanded = false
        action()
      }
    }, parent)
  }
}
