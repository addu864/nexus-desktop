package com.nexus.desktop.data.files

import android.net.Uri
import com.nexus.desktop.domain.FileNode
import java.io.InputStream
import java.io.OutputStream

/** A place files can be browsed and changed. All calls block: run them off the main thread. */
interface FileSource {
    /** Stable key used by the clipboard to know where items came from. */
    val key: String

    fun list(dirId: String): List<FileNode>
    fun createFolder(dirId: String, name: String): String
    fun createFile(dirId: String, name: String, mime: String): String
    /** @return the new id (it can change after a rename). */
    fun rename(node: FileNode, newName: String): String
    /** Deletes a file, or a folder with everything in it. */
    fun delete(node: FileNode)
    fun openInput(id: String): InputStream
    fun openOutput(id: String): OutputStream
    /** Moves within this source without copying, if the provider supports it. */
    fun moveFast(node: FileNode, fromDirId: String, toDirId: String): Boolean
    /** True if [childId] is the folder [parentId] or inside it. */
    fun isInsideOrSame(childId: String, parentId: String): Boolean
    /** A content:// URI another app can open with ACTION_VIEW. */
    fun viewUri(node: FileNode): Uri
}
