package com.csvviewer

import com.intellij.openapi.fileEditor.FileEditor
import com.intellij.openapi.fileEditor.FileEditorPolicy
import com.intellij.openapi.fileEditor.FileEditorProvider
import com.intellij.openapi.fileEditor.FileEditorState
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile

/**
 * Registers a "Data" tab at the bottom of the editor for .csv files.
 * Uses PLACE_AFTER_DEFAULT_EDITOR so the text editor remains as the first tab.
 */
class CsvFileEditorProvider : FileEditorProvider, DumbAware {

    override fun accept(project: Project, file: VirtualFile): Boolean {
        return file.extension?.lowercase() == "csv"
    }

    override fun createEditor(project: Project, file: VirtualFile): FileEditor {
        return CsvDataEditor(project, file)
    }

    override fun getEditorTypeId(): String = "csv-data-viewer"

    override fun getPolicy(): FileEditorPolicy = FileEditorPolicy.PLACE_AFTER_DEFAULT_EDITOR
}
