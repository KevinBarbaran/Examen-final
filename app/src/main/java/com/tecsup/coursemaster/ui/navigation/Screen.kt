package com.tecsup.coursemaster.ui.navigation


sealed class Screen(val route: String) {
    data object Login : Screen("login")
    data object Register : Screen("register")
    data object CourseList : Screen("course_list")
    data object CourseForm : Screen("course_form")
    data object CourseEdit : Screen("course_edit/{courseId}") {
        fun createRoute(courseId: String) = "course_edit/$courseId"
    }
}