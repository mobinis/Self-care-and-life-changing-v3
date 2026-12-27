package com.selfcarehero.nativeapp.ui

import com.selfcarehero.nativeapp.plugins.studio.StudioBlueprintEngine
import com.selfcarehero.nativeapp.plugins.studio.StudioEditorState
import com.selfcarehero.nativeapp.plugins.studio.StudioProject

fun SanctuaryViewModel.updateStudioEditorState(next: StudioEditorState) {
    _studioEditorState.value = next
}

fun SanctuaryViewModel.openProjectInStudio(project: StudioProject) {
    _studioEditorState.value = StudioBlueprintEngine.createInitialState(project)
}

