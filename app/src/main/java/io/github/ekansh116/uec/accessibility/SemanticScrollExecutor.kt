package io.github.ekansh116.uec.accessibility

import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.os.Build
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import io.github.ekansh116.uec.action.ActionExecutionResult
import io.github.ekansh116.uec.action.Direction
import io.github.ekansh116.uec.action.ExecutionMethod
import io.github.ekansh116.uec.action.ScrollActionMatch
import io.github.ekansh116.uec.action.ScrollActionMatcher

/**
 * Performs semantic [AccessibilityNodeInfo] scrolling when the active foreground window
 * exposes a visible scrollable container supporting the requested direction.
 */
class SemanticScrollExecutor(
    private val service: AccessibilityService,
) {

    fun scroll(direction: Direction): ActionExecutionResult {
        val root = resolveActiveApplicationRoot()
            ?: return ActionExecutionResult.Failed(
                method = ExecutionMethod.SEMANTIC_NODE,
                reason = "No active AccessibilityNodeInfo root window available",
            )

        val candidate = findBestScrollableCandidate(root, direction)
            ?: return ActionExecutionResult.Failed(
                method = ExecutionMethod.SEMANTIC_NODE,
                reason = "No visible scrollable node supporting ${direction.name}",
            )

        val performed = try {
            candidate.node.performAction(candidate.match.actionId)
        } catch (e: Exception) {
            return ActionExecutionResult.Failed(
                method = ExecutionMethod.SEMANTIC_NODE,
                reason = "${e.javaClass.simpleName}: ${e.message}",
            )
        }

        val nodeSummary = "${candidate.match.actionLabel} on ${candidate.nodeClassName} bounds=${candidate.boundsSummary}"
        return if (performed) {
            ActionExecutionResult.Completed(
                method = ExecutionMethod.SEMANTIC_NODE,
                detail = nodeSummary,
            )
        } else {
            ActionExecutionResult.Failed(
                method = ExecutionMethod.SEMANTIC_NODE,
                reason = "performAction returned false ($nodeSummary)",
            )
        }
    }

    private fun resolveActiveApplicationRoot(): AccessibilityNodeInfo? {
        val windows = try {
            service.windows
        } catch (_: Exception) {
            emptyList()
        }
        val activeAppWindow = windows
            .filter { it.type == AccessibilityWindowInfo.TYPE_APPLICATION }
            .firstOrNull { it.isActive || it.isFocused }
            ?: windows.firstOrNull { it.type == AccessibilityWindowInfo.TYPE_APPLICATION }

        return activeAppWindow?.root ?: service.rootInActiveWindow
    }

    private data class ScrollCandidate(
        val node: AccessibilityNodeInfo,
        val match: ScrollActionMatch,
        val areaPx: Long,
        val nodeClassName: String,
        val boundsSummary: String,
    )

    private fun findBestScrollableCandidate(
        root: AccessibilityNodeInfo,
        direction: Direction,
    ): ScrollCandidate? {
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        var visited = 0
        var best: ScrollCandidate? = null
        val rect = Rect()

        while (queue.isNotEmpty() && visited < MAX_NODES_VISITED) {
            val node = queue.removeFirst()
            visited++

            if (node.isVisibleToUser && node.isScrollable) {
                val actionIds = node.actionList.map { it.id }.toSet()
                val collection = node.collectionInfo
                val isSingleRowHorizontal = collection != null && collection.rowCount == 1 && collection.columnCount > 1
                val isSingleColVertical = collection != null && collection.columnCount == 1 && collection.rowCount > 1

                val match = ScrollActionMatcher.match(
                    actionIds = actionIds,
                    direction = direction,
                    isSingleRowHorizontalCollection = isSingleRowHorizontal,
                    isSingleColumnVerticalCollection = isSingleColVertical,
                    includePageActions = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q,
                )

                if (match != null) {
                    node.getBoundsInScreen(rect)
                    val area = rect.width().coerceAtLeast(0).toLong() * rect.height().coerceAtLeast(0).toLong()
                    if (ScrollActionMatcher.isBetterCandidate(
                            candidateSpecificity = match.specificity,
                            candidateAreaPx = area,
                            currentBestSpecificity = best?.match?.specificity,
                            currentBestAreaPx = best?.areaPx ?: 0L,
                        )
                    ) {
                        best = ScrollCandidate(
                            node = node,
                            match = match,
                            areaPx = area,
                            nodeClassName = node.className?.toString() ?: "UnknownNode",
                            boundsSummary = "[${rect.left},${rect.top}..${rect.right},${rect.bottom}]",
                        )
                    }
                }
            }

            val childCount = node.childCount
            for (i in 0 until childCount) {
                val child = node.getChild(i)
                if (child != null) {
                    queue.addLast(child)
                }
            }
        }
        return best
    }

    companion object {
        private const val MAX_NODES_VISITED = 250
    }
}
