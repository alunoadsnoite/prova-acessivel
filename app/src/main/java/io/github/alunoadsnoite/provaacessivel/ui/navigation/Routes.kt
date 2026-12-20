package io.github.alunoadsnoite.provaacessivel.ui.navigation

import io.github.alunoadsnoite.provaacessivel.data.repository.ExamDraft

sealed interface Screen {
    data object Home : Screen
    data object Exams : Screen
    data object Documents : Screen
    data object CardTab : Screen
    data object Profile : Screen
    data class ExamForm(val examId: Long?) : Screen
    data class TemplatePicker(val draft: ExamDraft) : Screen
    data class ExamDetail(val examId: Long) : Screen
    data class DeadlineForm(val examId: Long, val deadlineId: Long?) : Screen
    data class AccommodationCard(val examId: Long) : Screen
    data class DayPlan(val examId: Long) : Screen
    data class DocumentDetail(val documentId: String) : Screen
}

val Screen.isTopLevel: Boolean
    get() = this is Screen.Home || this is Screen.Exams ||
        this is Screen.Documents || this is Screen.CardTab || this is Screen.Profile
