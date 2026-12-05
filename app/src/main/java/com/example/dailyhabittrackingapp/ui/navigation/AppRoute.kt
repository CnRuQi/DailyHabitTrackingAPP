package com.example.dailyhabittrackingapp.ui.navigation

object AppRoute {
    const val Login = "login"
    const val Register = "register"
    const val Home = "home"
    const val Profile = "profile"
    const val AddHabit = "habit/add"
    const val EditHabit = "habit/edit/{habitId}"

    fun editHabit(habitId: Long): String = "habit/edit/$habitId"
}
