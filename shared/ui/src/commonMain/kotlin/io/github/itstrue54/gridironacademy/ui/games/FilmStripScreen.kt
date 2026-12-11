package io.github.itstrue54.gridironacademy.ui.games

import androidx.compose.runtime.Composable
import io.github.itstrue54.gridironacademy.ui.app.LearnerAppState

/** Film Strip (recall design 5.2). Built in the next commit; routed here so the app compiles. */
@Composable
fun FilmStripScreen(state: LearnerAppState, levelId: String, stepId: String) {
    state.filmStripControllerOrNull(levelId, stepId)
}
